package com.nasser.x5

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var database: ProfileDatabase
    private lateinit var status: TextView
    private lateinit var providerSpinner: Spinner
    private val providers = DnsProviders.all

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        database = ProfileDatabase(this)
        buildUi()
    }

    private fun buildUi() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFFF4F6FA.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(TextView(this).apply {
            text = "NASSER X5\nدرع DNS المشفّر"
            textSize = 25f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF14213D.toInt())
            gravity = Gravity.CENTER
            setPadding(8, 24, 8, 24)
        })
        content.addView(label("اختر مزود DNS مشفّر"))
        providerSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item,
                providers.map { "${it.title} — ${it.description}" })
        }
        content.addView(providerSpinner, matchWrap())
        content.addView(button("حفظ ملف DNS محليًا") { saveSelected() })
        content.addView(button("اختبار DNS المشفّر (DoH / DoT)") { testSelected() })
        content.addView(button("فحص حالة الشبكة") { showNetwork() })
        content.addView(button("فتح إعدادات الشبكة في Android") {
            try { startActivity(android.content.Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)) }
            catch (_: Exception) { startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS)) }
        })
        content.addView(label("النتيجة"))
        status = TextView(this).apply {
            text = "جاهز. اختر مزودًا مشفّرًا ثم نفّذ الاختبار."
            textSize = 15f
            setTextColor(0xFF263238.toInt())
            setPadding(16, 18, 16, 18)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        content.addView(status, matchWrap())
        content.addView(label("الملفات المحفوظة محليًا (SQLite)"))
        content.addView(button("عرض الملفات المحفوظة") { showSaved() })
        content.addView(label("حماية الاتصال"))
        content.addView(TextView(this).apply {
            text = "• الاختبار يستخدم DoH عبر HTTPS بصيغة DNS الثنائية القياسية أو DoT عبر TLS مع التحقق من اسم الخادم.\n• لا يوجد رجوع تلقائي إلى DNS التقليدي غير المشفّر.\n• حفظ ملف DNS لا يغيّر إعداد النظام تلقائيًا.\n• تغيير Private DNS يتم يدويًا من إعدادات Android.\n• هذا الإصدار لا ينشئ نفق VPN ولا يفرض DNS على بقية التطبيقات."
            textSize = 14f
            setTextColor(0xFF455A64.toInt())
            setPadding(4, 8, 4, 24)
        })
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)
    }

    private fun label(text: String) = TextView(this).apply {
        this.text = text; textSize = 17f; setTypeface(null, Typeface.BOLD)
        setTextColor(0xFF263238.toInt()); setPadding(4, 22, 4, 10)
    }
    private fun button(text: String, action: () -> Unit) = Button(this).apply {
        this.text = text; setOnClickListener { action() }; isAllCaps = false
    }
    private fun matchWrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
    private fun selected() = providers[providerSpinner.selectedItemPosition]

    private fun saveSelected() {
        val p = selected()
        database.save(DnsProvider(p.id, p.title, p.host + if (p.transport == DnsTransport.DOT) ":853" else p.path,
            p.description + " · " + p.transport.name))
        status.text = "تم حفظ ${p.title} في قاعدة البيانات المحلية SQLite."
    }

    private fun testSelected() {
        val p = selected()
        status.text = "جارٍ اختبار ${p.title}…"
        executor.execute {
            val result = runCatching { DnsProbe.test(p) }
            val message = result.fold(
                { "نجاح الاتصال المشفّر ✓\nالمزود: ${it.provider}\nالبروتوكول: ${it.transport}\nالزمن: ${it.elapsedMs} ms\nعدد الإجابات: ${it.answerCount}\nDNS RCODE: ${it.rcode}" },
                { "فشل الاختبار المشفّر\n${it.javaClass.simpleName}: ${it.message ?: "خطأ اتصال"}\nلم يتم استخدام DNS غير مشفّر كبديل." }
            )
            runOnUiThread { if (!isFinishing && !isDestroyed) status.text = message }
        }
    }

    private fun showNetwork() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val connected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val transport = when {
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "بيانات الهاتف"
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
            else -> "غير معروف"
        }
        status.text = "الاتصال بالإنترنت: ${if (connected) "متاح مبدئيًا" else "غير متاح"}\nنوع الشبكة: ${transport}\nملاحظة: هذا لا يضمن الوصول إلى كل خادم DNS."
    }

    private fun showSaved() {
        val saved = database.all()
        status.text = if (saved.isEmpty()) "لا توجد ملفات محفوظة بعد."
        else saved.joinToString("\n\n") { "${it.title}\n${it.endpoint}\n${it.description}" }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        database.close()
        super.onDestroy()
    }
}
