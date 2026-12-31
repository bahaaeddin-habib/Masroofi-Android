package com.masroofy.presentation.widget

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.masroofy.R
import com.masroofy.data.preferences.UserPreferences
import com.masroofy.domain.notifications.BankNotificationParser
import com.masroofy.presentation.MainActivity
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.currencySymbol
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Strictly opt-in NotificationListenerService for Bank of Palestine (`com.pcnc.bop`),
 * PalPay (`com.pcnc.wallet`), AIB (`com.pcnc.aib`), and PIB (`com.icsfs.pibank`).
 *
 * Security & privacy guarantees:
 * - 100% local processing — ZERO raw notification text logged via Log.* or uploaded to Firestore.
 * - Returns immediately if user has not opted in via Settings.
 * - Identifies provider primarily from `sbn.packageName` because BoP & PalPay share identical text.
 * - Ignores Masroofi's own notifications to prevent loops.
 * - Strictly ignores OTP / verification / password / promo messages via [BankNotificationParser].
 * - 60-second deduplication window with real timestamp expiry.
 * - Never auto-saves: posts a confirmation notification with action «إضافة لمصروفي»
 *   that opens and pre-fills QuickAddBottomSheet.
 */
class BankNotificationListenerService : NotificationListenerService() {

    private lateinit var userPreferences: UserPreferences
    private val processedTimestamps = ConcurrentHashMap<String, Long>()

    override fun onCreate() {
        super.onCreate()
        userPreferences = UserPreferences(applicationContext)
        ensureNotificationChannel()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        try {
            // Strictly opt-in: return immediately before inspecting any notification extras
            if (!::userPreferences.isInitialized) {
                userPreferences = UserPreferences(applicationContext)
            }
            if (!userPreferences.bankAutoDetectEnabled.value) return

            val pkg = sbn.packageName ?: return
            // Ignore our own notifications to prevent feedback loops
            if (pkg == packageName) return

            // Strict allowlist of verified Palestinian bank & wallet packages
            if (!shouldProcessPackage(pkg)) return

            val extras = sbn.notification?.extras ?: return
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val body = bigText.ifBlank { text }

            if (title.isBlank() && body.isBlank()) return

            // 60-second deduplication window
            val dedupSignature = "$pkg:${sbn.id}:${title.hashCode()}:${body.hashCode()}"
            val now = System.currentTimeMillis()
            cleanupExpiredKeys(now)
            val prev = processedTimestamps.putIfAbsent(dedupSignature, now)
            if (prev != null && (now - prev) < DEDUP_WINDOW_MS) return

            // Parse strictly locally using packageName as the primary source identifier
            val parsed = BankNotificationParser.parse(
                title = title,
                body = body,
                packageName = pkg,
            ) ?: return

            postConfirmationNotification(parsed, sbn.id)
        } catch (_: Exception) {
            // Never log raw notification text or crash the listener service
        }
    }

    private fun cleanupExpiredKeys(now: Long) {
        val iterator = processedTimestamps.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (now - entry.value >= DEDUP_WINDOW_MS) {
                iterator.remove()
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val lang = if (::userPreferences.isInitialized) userPreferences.appLanguage.value else "ar"
                val localizedCtx = LocalizedLabels.localizedContext(this, lang)
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    localizedCtx.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = localizedCtx.getString(R.string.notif_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun postConfirmationNotification(
        parsed: BankNotificationParser.ParsedTransaction,
        sourceNotificationId: Int
    ) {
        // Android 13+ (API 33+) runtime permission guard
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureNotificationChannel()

        val lang = userPreferences.appLanguage.value
        val localizedCtx = LocalizedLabels.localizedContext(this, lang)
        val sourceLabel = when (parsed.source) {
            "pal_pay" -> localizedCtx.getString(R.string.wallet_palpay)
            "aib" -> localizedCtx.getString(R.string.bank_aib)
            "pib" -> localizedCtx.getString(R.string.bank_pib)
            else -> localizedCtx.getString(R.string.bank_bop)
        }
        val typeLabel = localizedCtx.getString(
            if (parsed.type == "income") R.string.income else R.string.expense
        )
        val symbol = currencySymbol(parsed.currency)
        val amountDisplay = "\u200E${parsed.amount} $symbol\u200E"

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_OPEN_QUICK_ADD_FROM_NOTIF
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIF_TYPE, parsed.type)
            putExtra(EXTRA_NOTIF_AMOUNT, parsed.amount)
            putExtra(EXTRA_NOTIF_CURRENCY, parsed.currency)
            putExtra(EXTRA_NOTIF_SOURCE, parsed.source)
            putExtra(EXTRA_NOTIF_DESCRIPTION, parsed.description?.ifBlank { null } ?: "$sourceLabel - $typeLabel")
        }

        val notifId = (BASE_NOTIF_ID + (sourceNotificationId and 0x0FFF))
        val pendingIntent = PendingIntent.getActivity(
            this,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentTitle(localizedCtx.getString(R.string.notif_title_format, typeLabel, sourceLabel))
            .setContentText(localizedCtx.getString(R.string.notif_body_format, amountDisplay))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(
                R.mipmap.ic_launcher,
                localizedCtx.getString(R.string.notif_action_add),
                pendingIntent
            )
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(notifId, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "masroofi_bank_detect"
        private const val BASE_NOTIF_ID = 4200
        private const val DEDUP_WINDOW_MS = 60_000L

        const val ACTION_OPEN_QUICK_ADD_FROM_NOTIF = "com.masroofy.action_open_quick_add_from_notif"
        const val EXTRA_NOTIF_TYPE = "com.masroofy.extra_notif_type"
        const val EXTRA_NOTIF_AMOUNT = "com.masroofy.extra_notif_amount"
        const val EXTRA_NOTIF_CURRENCY = "com.masroofy.extra_notif_currency"
        const val EXTRA_NOTIF_SOURCE = "com.masroofy.extra_notif_source"
        const val EXTRA_NOTIF_DESCRIPTION = "com.masroofy.extra_notif_description"

        /** Verified Google Play package names allowlist */
        val ALLOWED_PACKAGES = setOf(
            BankNotificationParser.PKG_PALPAY, // com.pcnc.wallet
            BankNotificationParser.PKG_BOP,    // com.pcnc.bop
            BankNotificationParser.PKG_AIB,    // com.pcnc.aib
            BankNotificationParser.PKG_PIB,    // com.icsfs.pibank
        )

        /** Returns true strictly for verified Palestinian bank/wallet package names. */
        fun shouldProcessPackage(packageName: String): Boolean {
            return packageName.trim().lowercase(Locale.ROOT) in ALLOWED_PACKAGES
        }
    }
}
