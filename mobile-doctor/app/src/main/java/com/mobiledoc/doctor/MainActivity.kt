package com.mobiledoc.doctor

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telephony.TelephonyManager
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var report: TextView
    private val requestCode = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        if (Build.VERSION.SDK_INT >= 23 &&
            checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.READ_PHONE_STATE), requestCode)
        }
        refreshReport()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode) refreshReport()
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 28)
            setBackgroundColor(0xFFF3F7F9.toInt())
        }
        scroll.addView(root)
        root.addView(TextView(this).apply {
            text = "🩺  Mobile Doctor"
            textSize = 27f
            setTextColor(0xFF123B50.toInt())
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "عیب‌یاب اینترنت، سیم‌کارت، تماس و پیامک"
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 8, 0, 22)
            setTextColor(0xFF405663.toInt())
        })
        report = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFF172B35.toInt())
            setPadding(18, 18, 18, 18)
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        root.addView(report)
        addButton(root, "بررسی دوباره وضعیت", ::refreshReport)
        addButton(root, "تنظیمات سیم‌کارت و اینترنت") { openSettings(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
        addButton(root, "تنظیمات APN") { openSettings(Intent(Settings.ACTION_APN_SETTINGS)) }
        addButton(root, "تنظیمات شبکه موبایل") { openSettings(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS)) }
        addButton(root, "راهنمای رفع مشکل پیامک", ::showSmsHelp)
        addButton(root, "راهنمای رفع مشکل اینترنت", ::showInternetHelp)
        root.addView(TextView(this).apply {
            text = "\nاین برنامه وضعیت‌های قابل‌دسترسی اندروید را بررسی می‌کند. برای حفظ امنیت، خودش پیامک ارسال نمی‌کند و تنظیمات اپراتور یا سیم‌کارت را بدون اجازه تغییر نمی‌دهد."
            textSize = 12f
            setTextColor(0xFF5C6870.toInt())
            setPadding(4, 18, 4, 8)
        })
        setContentView(scroll)
    }

    private fun addButton(root: LinearLayout, label: String, action: () -> Unit) {
        root.addView(Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 15f
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 8 })
    }

    private fun refreshReport() {
        val lines = mutableListOf<String>()
        lines += "گزارش عیب‌یابی"
        lines += "مدل گوشی: ${Build.MANUFACTURER} ${Build.MODEL}"
        lines += "نسخه اندروید: ${Build.VERSION.RELEASE}"
        lines += ""
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val active = cm.activeNetwork
        val caps = if (Build.VERSION.SDK_INT >= 23) cm.getNetworkCapabilities(active) else null
        val cellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        lines += "اتصال اینترنت:"
        lines += if (cellular) "• اتصال شبکه موبایل شناسایی شد." else "• اتصال فعال موبایل شناسایی نشد."
        lines += if (validated) "• دسترسی تأییدشده به اینترنت وجود دارد." else "• دسترسی تأییدشده به اینترنت گزارش نشده است."
        lines += ""
        if (checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            try {
                val tm = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                lines += "شبکه تلفن همراه:"
                lines += "• نوع شبکه ثبت‌شده: ${networkName(tm.networkType)}"
                lines += "• وضعیت سیم‌کارت: ${serviceName(tm.simState)}"
                lines += "• اپراتور سیم‌کارت: ${tm.simOperatorName.ifBlank { "قابل‌خواندن نیست" }}"
                lines += ""
            } catch (_: Exception) {
                lines += "اطلاعات سیم‌کارت به‌دلیل محدودیت اندروید قابل‌خواندن نیست."
            }
        } else {
            lines += "برای نمایش جزئیات شبکه، مجوز وضعیت تلفن لازم است."
            lines += ""
        }
        lines += "پیشنهاد عیب‌یابی:"
        if (!cellular) {
            lines += "۱) حالت هواپیما را ۱۵ ثانیه روشن و سپس خاموش کنید."
            lines += "۲) داده همراه را برای سیم‌کارت درست فعال کنید."
            lines += "۳) نوع شبکه را روی 4G/3G/2G خودکار بگذارید."
            lines += "۴) APN اپراتور را بررسی کنید؛ برای همراه اول معمولاً mcinet است."
        } else if (!validated) {
            lines += "شبکه موبایل دیده می‌شود اما اینترنت تأیید نشده است."
            lines += "APN، بسته اینترنت، اعتبار سیم‌کارت و محدودیت داده را بررسی کنید."
        } else {
            lines += "اتصال اینترنت از دید اندروید برقرار است."
        }
        lines += ""
        lines += "پیامک:"
        lines += "این نسخه نمی‌تواند متن خطای ارسال SMS یا شماره مرکز پیامک را مستقیم بخواند."
        lines += "اگر پیامک دریافت می‌شود ولی ارسال نمی‌شود، از اپراتور بخواهید وضعیت خط و مرکز پیامک (SMSC) را بررسی کند."
        report.text = lines.joinToString("\n")
    }

    private fun networkName(type: Int): String = when (type) {
        TelephonyManager.NETWORK_TYPE_LTE -> "4G / LTE"
        TelephonyManager.NETWORK_TYPE_HSPA, TelephonyManager.NETWORK_TYPE_HSPAP,
        TelephonyManager.NETWORK_TYPE_HSDPA, TelephonyManager.NETWORK_TYPE_HSUPA -> "3G / HSPA"
        TelephonyManager.NETWORK_TYPE_UMTS, TelephonyManager.NETWORK_TYPE_CDMA,
        TelephonyManager.NETWORK_TYPE_EVDO_0, TelephonyManager.NETWORK_TYPE_EVDO_A -> "3G"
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

    private fun showSmsHelp() {
        report.text = """راهنمای مشکل ارسال پیامک

۱) شماره مقصد را با فرمت درست وارد کنید.
۲) یک پیامک کوتاه و بدون فایل به شماره دیگری بفرستید.
۳) برنامه پیامک پیش‌فرض را بررسی کنید.
۴) اگر مشکل ادامه داشت، از همراه اول بخواهید وضعیت خط و شماره مرکز پیامک (SMSC) را بررسی کند.

این برنامه SMSC را تغییر نمی‌دهد؛ مقدار اشتباه می‌تواند ارسال پیامک را مختل کند."""
    }

    private fun showInternetHelp() {
        report.text = """راهنمای مشکل اینترنت همراه اول

۱) حالت هواپیما را ۱۵ ثانیه روشن و خاموش کنید.
۲) داده همراه را برای سیم‌کارت همراه اول فعال کنید.
۳) نوع شبکه را روی 4G/3G/2G خودکار قرار دهید.
۴) در APN مقدار APN را بررسی کنید: mcinet
۵) گوشی را یک‌بار راه‌اندازی مجدد کنید.
۶) اگر داده همراه روشن نمی‌ماند، تنظیمات شبکه را بازنشانی کنید.

هشدار: بازنشانی شبکه ممکن است شبکه‌های Wi‑Fi و دستگاه‌های بلوتوث ذخیره‌شده را پاک کند."""
    }

    private fun openSettings(intent: Intent) {
        try { startActivity(intent) }
        catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
    }
}
