package com.masroofy.presentation.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.masroofy.R
import com.masroofy.data.preferences.UserPreferences
import com.masroofy.presentation.MainActivity
import com.masroofy.presentation.ui.components.LocalizedLabels
import com.masroofy.presentation.ui.components.currencySymbol

class MasroofiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        refreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE_HIDE_BALANCES -> {
                val prefs = UserPreferences(context.applicationContext)
                prefs.setHideBalances(!prefs.hideBalances.value)
                refreshAll(context)
            }
            AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
                refreshAll(context)
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE_HIDE_BALANCES = "com.masroofy.toggle_hide_balances"
        const val EXTRA_OPEN_QUICK_ADD = "com.masroofy.extra_open_quick_add"
        private const val REQUEST_CODE_OPEN_APP = 1001
        private const val REQUEST_CODE_QUICK_ADD = 1002

        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            val userPreferences = UserPreferences(appContext)
            val hideBalances = userPreferences.hideBalances.value
            val homeCurrency = userPreferences.homeCurrency.value
            val lang = userPreferences.appLanguage.value
            val localizedCtx = LocalizedLabels.localizedContext(appContext, lang)
            val snapshot = userPreferences.getWidgetSnapshot()

            val appWidgetManager = AppWidgetManager.getInstance(appContext)
            val componentName = ComponentName(appContext, MasroofiWidgetProvider::class.java)
            val widgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (widgetIds.isEmpty()) return

            val views = RemoteViews(appContext.packageName, R.layout.widget_masroofi)

            val defaultTotal = "\u200E0.00 ${currencySymbol(homeCurrency)}\u200E"
            val totalLine = if (hideBalances) "•••••" else (snapshot?.first ?: defaultTotal)
            val netFlowLine = if (hideBalances) {
                localizedCtx.getString(R.string.widget_net_flow_masked)
            } else {
                snapshot?.second ?: localizedCtx.getString(R.string.widget_empty)
            }

            views.setTextViewText(R.id.tvWidgetLabel, localizedCtx.getString(R.string.widget_label))
            views.setTextViewText(R.id.tvWidgetTotal, totalLine)
            views.setTextViewText(R.id.tvWidgetNetFlow, netFlowLine)
            views.setTextViewText(R.id.btnWidgetQuickAdd, localizedCtx.getString(R.string.widget_quick_add))

            val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openAppPendingIntent = PendingIntent.getActivity(
                appContext,
                REQUEST_CODE_OPEN_APP,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widgetRoot, openAppPendingIntent)

            val quickAddIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_QUICK_ADD, true)
            }
            val quickAddPendingIntent = PendingIntent.getActivity(
                appContext,
                REQUEST_CODE_QUICK_ADD,
                quickAddIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btnWidgetQuickAdd, quickAddPendingIntent)

            for (widgetId in widgetIds) {
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
