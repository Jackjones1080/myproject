package com.mobiledoc.doctor

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telephony.TelephonyManager
import android.telephony.SubscriptionManager
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var root: LinearLayout
    private lateinit var summary: TextView
    private lateinit var details: LinearLayout
    private lateinit var runButton: Button
    private val worker = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var lastProbe = "در حال بررسی اتصال اینترنت…"
    private val autoRefresh = object : Runnable {
        override fun run() {
            refreshReport()
            handler.postDelayed(this, 30_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(9, 36, 57)
        window.navigationBarColor = Color.rgb(9, 36, 57)
        buildUi()
        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.READ_PHONE_STATE), 41)
        }
        refreshReport()
    }

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) {
            handler.removeCallbacks(autoRefresh)
            handler.postDelayed(autoRefresh, 30_000)
            refreshReport()
        }
    }

    override fun onPause() {
        handler.removeCallbacks(autoRefresh)
        super.onPause()
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (code == 41) refreshReport()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun panel(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(16), dp(18), dp(16))
        background = rounded(Color.WHITE, 20)
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }

    private fun label(text: String, size: Float = 14f, color: Int = 0xFF263746.toInt(), bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = text
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.RIGHT
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(0xFFF1F5F9.toInt()) }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        scroll.addView(root)
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(22))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF092439.toInt(), 0xFF146B83.toInt())).apply { cornerRadius = dp(24).toFloat() }
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        hero.addView(label("🩺  دکتر شبکه", 26f, Color.WHITE, true))
        hero.addView(label("عیب‌یاب هوشمند سیم‌کارت، اینترنت و پیامک", 14f, 0xFFE0F2F7.toInt()).apply {
            setPadding(0, dp(8), 0, 0)
        })
        hero.addView(label("گوشی: ${Build.MANUFACTURER} ${Build.MODEL}  •  اندروید ${Build.VERSION.RELEASE}", 11f, 0xFFB9D7E2.toInt()).apply {
            setPadding(0, dp(12), 0, 0)
        })
        root.addView(hero, margin(0, 0, 0, 14))

        val status = panel()
        status.addView(label("وضعیت کلی دستگاه", 17f, 0xFF123B50.toInt(), true))
        summary = label("در حال بررسی وضعیت شبکه…", 14f)
        summary.setPadding(0, dp(10), 0, 0)
        status.addView(summary)
        root.addView(status, margin(0, 0, 0, 12))

        val checks = panel()
        checks.addView(label("نتیجه بررسی‌ها", 17f, 0xFF123B50.toInt(), true))
        details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        checks.addView(details)
        root.addView(checks, margin(0, 0, 0, 12))

        runButton = Button(this).apply {
            text = "⟳  بررسی دوباره"
            isAllCaps = false
            textSize = 16f
            setTextColor(Color.WHITE)
            background = rounded(0xFF087E8B.toInt(), 16)
            setOnClickListener { refreshReport() }
        }
        root.addView(runButton, LinearLayout.LayoutParams(-1, dp(54)).apply { bottomMargin = dp(12) })

        val actions = panel()
        actions.addView(label("ابزارهای سریع", 17f, 0xFF123B50.toInt(), true))
        actionButton(actions, "تنظیمات اینترنت و سیم‌کارت", Settings.ACTION_WIRELESS_SETTINGS)
        actionButton(actions, "تنظیمات APN اپراتور", Settings.ACTION_APN_SETTINGS)
        actionButton(actions, "تنظیمات شبکه موبایل", Settings.ACTION_DATA_ROAMING_SETTINGS)
        actionButton(actions, "تنظیمات اصلی گوشی", Settings.ACTION_SETTINGS)
        root.addView(actions, margin(0, 0, 0, 12))

        val sms = panel()
        sms.addView(label("اگر پیامک ارسال نمی‌شود", 17f, 0xFF123B50.toInt(), true))
        sms.addView(label("دریافت پیامک و تماس خروجی به‌تنهایی سلامت سرویس ارسال SMS را ثابت نمی‌کند. یک پیامک ساده به شماره دیگری آزمایش کنید؛ اگر ارسال نشد، از همراه اول بخواهید وضعیت خط و مرکز پیامک (SMSC) را بررسی کند.", 13f).apply {
            setPadding(0, dp(8), 0, dp(8))
        })
        val smsBtn = Button(this).apply {
            text = "باز کردن برنامه پیامک"
            isAllCaps = false
            setOnClickListener {
                try { startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING)) }
                catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
        }
        sms.addView(smsBtn)
        root.addView(sms, margin(0, 0, 0, 12))

        root.addView(label("شناسایی خودکار هر دو سیم‌کارت و پیشنهاد APN انجام می‌شود. اندروید به برنامه عادی اجازه تغییر مستقیم APN را نمی‌دهد؛ برای اصلاح، تنظیمات APN را باز کنید. بررسی خودکار هر ۳۰ ثانیه انجام می‌شود.", 11f, 0xFF667784.toInt()))
        setContentView(scroll)
    }

    private fun margin(l: Int, t: Int, r: Int, b: Int) = LinearLayout.LayoutParams(-1, -2).apply {
        setMargins(dp(l), dp(t), dp(r), dp(b))
    }

    private fun actionButton(parent: LinearLayout, title: String, action: String) {
        val b = Button(this).apply {
            text = title
            isAllCaps = false
            textSize = 13f
            setOnClickListener { openSettings(action) }
        }
        parent.addView(b, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(5) })
    }

    private fun addCheck(title: String, value: String, good: Boolean?) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(10))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val color = when (good) { true -> 0xFF16834A.toInt(); false -> 0xFFC04444.toInt(); null -> 0xFF9A6A16.toInt() }
        row.addView(label((when (good) { true -> "●  "; false -> "●  "; null -> "●  " }) + title, 14f, color, true))
        row.addView(label(value, 12f, 0xFF566875.toInt()).apply { setPadding(0, dp(3), 0, 0) })
        details.addView(row)
        val line = View(this).apply { setBackgroundColor(0xFFE7EDF1.toInt()) }
        details.addView(line, LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun refreshReport() {
        if (!::details.isInitialized) return
        runButton.isEnabled = false
        runButton.text = "در حال بررسی…"
        details.removeAllViews()
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = network?.let { cm.getNetworkCapabilities(it) }
        val cellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val wifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val internetCap = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        addCheck("اتصال شبکه", when {
            cellular -> "شبکه موبایل متصل است."
            wifi -> "گوشی از Wi‑Fi استفاده می‌کند."
            else -> "اتصال فعال موبایل یا Wi‑Fi پیدا نشد."
        }, cellular || wifi)
        addCheck("دسترسی اینترنت", when {
            validated -> "اندروید دسترسی به اینترنت را تأیید کرده است."
            internetCap -> "شبکه وجود دارد، اما اینترنت هنوز تأیید نشده است."
            else -> "شبکه فعال، قابلیت اینترنت گزارش نمی‌کند."
        }, validated)
        val phoneGranted = Build.VERSION.SDK_INT < 23 ||
            checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        if (phoneGranted) {
            try {
                val baseTm = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                val subscriptions = getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as SubscriptionManager
                val activeSims = subscriptions.activeSubscriptionInfoList.orEmpty()
                if (activeSims.isEmpty()) {
                    addCheck("سیم‌کارت", serviceName(baseTm.simState), baseTm.simState == TelephonyManager.SIM_STATE_READY)
                    addCheck("تشخیص اپراتور", "سیم‌کارت فعال پیدا نشد؛ وضعیت قرارگیری سیم‌کارت را بررسی کنید.", false)
                } else {
                    addCheck("تعداد سیم‌کارت فعال", "${activeSims.size} سیم‌کارت شناسایی شد.", true)
                    activeSims.forEachIndexed { index, info ->
                        val tm = baseTm.createForSubscriptionId(info.subscriptionId)
                        val operatorName = tm.simOperatorName.ifBlank { info.carrierName?.toString().orEmpty() }
                        val operatorCode = try { tm.simOperator } catch (_: Exception) { "" }
                        val operator = identifyOperator(operatorName, operatorCode)
                        val slot = if (info.simSlotIndex >= 0) "درگاه ${info.simSlotIndex + 1}" else "سیم‌کارت ${index + 1}"
                        addCheck("$slot — اپراتور", operator.first, null)
                        addCheck("$slot — APN پیشنهادی", operator.second, null)
                        addCheck("$slot — نوع شبکه", networkName(tm.dataNetworkType), tm.dataNetworkType != TelephonyManager.NETWORK_TYPE_UNKNOWN)
                    }
                }
            } catch (_: SecurityException) {
                addCheck("اطلاعات سیم‌کارت", "مجوز دسترسی به اطلاعات سیم‌کارت لازم است.", null)
            } catch (_: Exception) {
                addCheck("اطلاعات سیم‌کارت", "اندروید اجازه خواندن بعضی جزئیات را نداد.", null)
            }
        } else {
            addCheck("مجوز اطلاعات تلفن", "برای شناسایی هر دو سیم‌کارت، مجوز را از پنجره اندروید تأیید کنید.", null)
        }
        addCheck("آزمایش اینترنت", lastProbe, null)
        val issues = mutableListOf<String>()
        if (!cellular && !wifi) issues += "اتصال شبکه پیدا نشد؛ حالت هواپیما و داده همراه را بررسی کنید."
        if (!validated) issues += "اینترنت تأیید نشده؛ بسته، آنتن‌دهی و APN را بررسی کنید."
        if (!phoneGranted) issues += "مجوز وضعیت تلفن هنوز داده نشده است."
        summary.text = if (issues.isEmpty()) "فعلاً مشکل واضحی در اتصال دیده نمی‌شود. اگر پیامک ارسال نمی‌شود، سرویس SMS را جداگانه بررسی کنید."
            else issues.joinToString("\n") { "• $it" }
        runButton.isEnabled = true
        runButton.text = "⟳  بررسی دوباره"
        probeInternet()
    }

    private fun probeInternet() {
        worker.execute {
            val result = try {
                val c = URL("https://connectivitycheck.gstatic.com/generate_204").openConnection() as HttpURLConnection
                c.connectTimeout = 4500
                c.readTimeout = 4500
                c.instanceFollowRedirects = false
                c.requestMethod = "GET"
                val code = c.responseCode
                c.disconnect()
                if (code == 204) "آزمایش مستقیم اینترنت موفق بود."
                else "پاسخ سرور آزمایش: کد $code"
            } catch (_: Exception) {
                "آزمایش مستقیم اینترنت ناموفق بود؛ ممکن است اینترنت قطع، محدود یا فیلتر باشد."
            }
            lastProbe = result
            runOnUiThread {
                if (!isFinishing && ::details.isInitialized) {
                    addCheck("آزمایش اینترنت", result, result.contains("موفق"))
                }
            }
        }
    }

    private fun identifyOperator(name: String, numeric: String): Pair<String, String> {
        val n = name.lowercase()
        return when {
            n.contains("همراه") || n.contains("mci") || numeric.startsWith("43211") ||
                numeric.startsWith("43213") || numeric.startsWith("43219") ->
                "همراه اول (MCI)" to "APN معمول همراه اول: mcinet — مقدار واقعی APN از داخل اندروید قابل خواندن نیست؛ از تنظیمات APN بررسی کنید."
            n.contains("ایرانسل") || n.contains("irancell") || numeric.startsWith("43235") ->
                "ایرانسل" to "APN معمول ایرانسل: mtnirancell — مقدار واقعی APN از داخل اندروید قابل خواندن نیست؛ از تنظیمات APN بررسی کنید."
            n.contains("رایتل") || n.contains("rightel") || numeric.startsWith("43220") ->
                "رایتل" to "APN معمول رایتل: RighTel — مقدار واقعی APN از داخل اندروید قابل خواندن نیست؛ از تنظیمات APN بررسی کنید."
            else -> "اپراتور نامشخص: $name" to "اپراتور به‌طور قطعی شناسایی نشد؛ APN را از پشتیبانی اپراتور دریافت کنید."
        }
    }

    private fun networkName(type: Int): String = when (type) {
        TelephonyManager.NETWORK_TYPE_LTE -> "4G / LTE"
        TelephonyManager.NETWORK_TYPE_HSPA, TelephonyManager.NETWORK_TYPE_HSPAP,
        TelephonyManager.NETWORK_TYPE_HSDPA, TelephonyManager.NETWORK_TYPE_HSUPA,
        TelephonyManager.NETWORK_TYPE_UMTS -> "3G"
        TelephonyManager.NETWORK_TYPE_EDGE, TelephonyManager.NETWORK_TYPE_GPRS -> "2G"
        TelephonyManager.NETWORK_TYPE_NR -> "5G"
        else -> "نامشخص یا ثبت‌نشده"
    }

    private fun serviceName(state: Int): String = when (state) {
        TelephonyManager.SIM_STATE_READY -> "سیم‌کارت آماده است"
        TelephonyManager.SIM_STATE_ABSENT -> "سیم‌کارت شناسایی نشد"
        TelephonyManager.SIM_STATE_PIN_REQUIRED -> "نیازمند PIN"
        TelephonyManager.SIM_STATE_PUK_REQUIRED -> "نیازمند PUK"
        TelephonyManager.SIM_STATE_NETWORK_LOCKED -> "قفل شبکه"
        else -> "وضعیت نامشخص"
    }

    private fun openSettings(action: String) {
        try { startActivity(Intent(action)) }
        catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }
}
