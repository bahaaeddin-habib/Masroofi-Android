@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.masroofy.presentation.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.masroofy.presentation.viewmodels.MainViewModel

private val PolicyBg = Color(0xFF0C1526)
private val PolicyHeader = Color(0xFF101D35)
private val PolicyCard = Color(0xFF172745)
private val PolicyEmerald = Color(0xFF16B98A)
private val PolicyMuted = Color(0xFFB8C4D9)

private data class PolicySection(
    val title: String,
    val body: String
)

@Composable
fun PrivacyPolicyScreen(
    navController: NavHostController,
    viewModel: MainViewModel = hiltViewModel()
) {
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isEnglish = appLanguage.equals("en", ignoreCase = true)

    val sections = if (isEnglish) englishPolicySections else arabicPolicySections

    Scaffold(
        containerColor = PolicyBg,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEnglish) "Privacy Policy" else "سياسة الخصوصية",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Filled.ArrowBack,
                            contentDescription = if (isEnglish) "Back" else "رجوع",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PolicyHeader)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PolicyHeader, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = if (isEnglish) "Masroofi App • com.masroofy" else "تطبيق مصروفي • com.masroofy",
                    color = PolicyEmerald,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isEnglish) {
                        "Last updated: December 29, 2026\nDeveloper: Bahaeldeen Hani Habib"
                    } else {
                        "آخر تحديث: 29 ديسمبر 2026\nالمطوّر: بهاء الدين هاني حبيب"
                    },
                    color = PolicyMuted,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }

            sections.forEach { section ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = PolicyCard)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = section.title,
                            color = PolicyEmerald,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = section.body,
                            color = Color(0xFFF3F6FB),
                            fontSize = 14.sp,
                            lineHeight = 22.sp
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = PolicyCard)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (isEnglish) "10. Contact Us" else "10. التواصل معنا",
                        color = PolicyEmerald,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isEnglish) {
                            "For any privacy question or to request deletion of your account and cloud data:"
                        } else {
                            "لأي استفسار حول الخصوصية أو لطلب حذف حسابك وبياناتك السحابية:"
                        },
                        color = Color(0xFFF3F6FB),
                        fontSize = 14.sp,
                        lineHeight = 22.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "masroofii.app.ps@gmail.com",
                        color = PolicyEmerald,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable {
                            runCatching {
                                val intent = Intent(
                                    Intent.ACTION_SENDTO,
                                    Uri.parse("mailto:masroofii.app.ps@gmail.com")
                                )
                                context.startActivity(intent)
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

private val arabicPolicySections = listOf(
    PolicySection(
        title = "1. نظرة عامة",
        body = "توضّح سياسة الخصوصية هذه كيف يتعامل تطبيق مصروفي (Masroofi) مع بياناتك على نظام Android. لا نبيع بياناتك، ولا نعرض إعلانات، ولا نستخدم أدوات تتبع إعلانية من جهات خارجية."
    ),
    PolicySection(
        title = "2. البيانات المحفوظة محلياً على جهازك",
        body = "يُصمَّم مصروفي للعمل دون إنترنت أولاً. تُحفظ الحسابات، المصروفات، الإيرادات، التحويلات، التصنيفات، الميزانيات، الأهداف، والدفعات المتكررة محلياً داخل جهازك فقط. يُحفظ رمز PIN مُشفّراً بخوارزمية PBKDF2-HMAC-SHA256 مع ملح عشوائي ولا يُحفظ كنص مكشوف. كما يمنع التطبيق تصوير الأرصدة في شاشة التطبيقات الأخيرة عند تفعيل القفل أو عين إخفاء الرصيد."
    ),
    PolicySection(
        title = "3. تسجيل الدخول بـ Google والمزامنة السحابية (اختيارية)",
        body = "إذا اخترت تسجيل الدخول عبر Google للمزامنة باستخدام Firebase Authentication وCloud Firestore، نستلم فقط المعرّف الفريد (UID) والاسم الظاهر والبريد الإلكتروني (للقراءة فقط). تُعزل بياناتك تحت مسار خاص بحسابك فقط (users/{uid}) مع قواعد أمان تمنع أي مستخدم آخر من الوصول إليها."
    ),
    PolicySection(
        title = "4. قراءة إشعارات البنوك والمحافظ (اختيارية ومحلية 100%)",
        body = "يوفر التطبيق ميزة اختيارية لاكتشاف إشعارات المعاملات من بنك فلسطين (com.pcnc.bop) وبال باي - محفظتي (com.pcnc.wallet) لتعبئة نموذج الإضافة بسرعة. تعمل الميزة فقط بعد موافقتك الصريحة وتفعيلك اليدوي من إعدادات النظام. تتم المعالجة محلياً 100% على جهازك، ولا يُحفظ أو يُرفع أي نص إشعار خام إلى أي خادم أو Firebase، ويُتجاهل أي رمز تحقق (OTP) أو كلمة مرور تلقائياً."
    ),
    PolicySection(
        title = "5. التسجيل الصوتي السريع (اختياري)",
        body = "عند استخدام المايكروفون لإضافة عملية بالصوت، يعتمد التطبيق على خدمة التعرّف على الصوت في نظام Android. يُحلَّل النص محلياً لتعبئة الحقول فقط دون حفظ تلقائي، ولا يخزّن مصروفي أي تسجيلات صوتية."
    ),
    PolicySection(
        title = "6. بوابة الملاحظات والاقتراحات (اختيارية)",
        body = "عند إرسال ملاحظة من داخل التطبيق، يُحفظ فقط نص الملاحظة والتصنيف والتقييم الاختياري ومعلومات تقنية عامة (إصدار التطبيق، إصدار Android، نوع الجهاز). لا يُرفَق أي رصيد أو معاملة أو اسم حساب، ولا يُرفَق بريدك الإلكتروني إلا إذا اخترت ذلك بنفسك."
    ),
    PolicySection(
        title = "7. حذف البيانات والتحكم بها",
        body = "يمكنك مسح البيانات المحلية فوراً من الإعدادات ← إعادة تعيين البيانات المحلية، أو تعطيل قارئ الإشعارات وتسجيل الخروج في أي وقت. لطلب حذف حسابك وجميع بياناتك السحابية بالكامل، راسلنا عبر البريد أدناه وسنقوم بحذفها خلال 7 أيام عمل كحد أقصى."
    ),
    PolicySection(
        title = "8. خصوصية الأطفال",
        body = "التطبيق غير موجّه للأطفال دون سن 13 عاماً، ولا نجمع عن قصد أي بيانات شخصية من الأطفال."
    ),
    PolicySection(
        title = "9. تحديثات السياسة",
        body = "قد نقوم بتحديث هذه السياسة عند إضافة ميزات جديدة، وسيتم تحديث تاريخ «آخر تحديث» في أعلى هذه الصفحة عند أي تعديل."
    )
)

private val englishPolicySections = listOf(
    PolicySection(
        title = "1. Overview",
        body = "This Privacy Policy explains how Masroofi handles your information on Android. We do not sell your data, display ads, or use third-party advertising trackers."
    ),
    PolicySection(
        title = "2. Data Stored Locally on Your Device",
        body = "Masroofi is built offline-first. Your accounts, expenses, income, transfers, categories, budgets, savings goals, and recurring payments are stored locally on your device. Your PIN is hashed using PBKDF2-HMAC-SHA256 with a random salt and is never stored in plain text. Screen protection (FLAG_SECURE) protects balances in Recent Apps when Privacy Eye or app lock is active."
    ),
    PolicySection(
        title = "3. Optional Google Sign-In & Cloud Sync",
        body = "If you choose to sign in with Google for cloud backup and sync via Firebase Authentication and Cloud Firestore, we receive only your UID, display name, and email address (read-only). Your synced records are strictly isolated under your own path (users/{uid}) protected by Firestore security rules."
    ),
    PolicySection(
        title = "4. Optional Bank & Wallet Notification Reader (100% Local)",
        body = "Masroofi offers an optional feature to detect transaction alerts from Bank of Palestine (com.pcnc.bop) and PalPay Mahfazati (com.pcnc.wallet) to pre-fill Quick Add. It runs only after your explicit consent and manual activation in Android Settings. Processing is 100% local on your device, no raw notification text is ever stored or uploaded, and OTP codes and passwords are ignored automatically."
    ),
    PolicySection(
        title = "5. Optional Voice Quick Add",
        body = "When using the microphone button, Masroofi uses Android's speech recognition service. The recognized text is parsed locally to pre-fill form fields without auto-saving. Masroofi does not record or store audio files."
    ),
    PolicySection(
        title = "6. Optional Feedback Portal",
        body = "When you submit feedback, only your message, category, optional rating, and basic technical info (app version, Android API level, device model) are stored. No balances, transactions, or account names are attached. Your email is included only if you explicitly opt in."
    ),
    PolicySection(
        title = "7. Data Control & Deletion",
        body = "You can clear local data anytime from Settings -> Reset Local Data, or disable Notification Access and sign out anytime. To request complete deletion of your account and all cloud-synced data, email us below and we will delete it within 7 business days."
    ),
    PolicySection(
        title = "8. Children's Privacy",
        body = "Masroofi is not intended for children under the age of 13, and we do not knowingly collect personal information from children."
    ),
    PolicySection(
        title = "9. Changes to This Policy",
        body = "We may update this Privacy Policy as new features are added. Updates will be reflected by changing the 'Last updated' date at the top of this screen."
    )
)