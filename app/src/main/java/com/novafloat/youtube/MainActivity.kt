package com.novafloat.youtube

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*

class MainActivity : Activity() {
    private lateinit var input: EditText
    private lateinit var status: TextView
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(10, 12, 18)
        window.navigationBarColor = Color.rgb(10, 12, 18)
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(28), dp(24), dp(24))
            setBackgroundColor(Color.rgb(10, 12, 18))
        }
        page.addView(label("N O V A   /   F L O A T", 12, 0xFF9CA8BC.toInt()))
        page.addView(label("YouTube،\nبحجمك ومكانك.", 31, Color.WHITE, true).apply {
            setPadding(0, dp(18), 0, dp(8))
        })
        page.addView(label("مشغّل عائم مستقل. أدخل رابط الفيديو ثم افتحه فوق تطبيقاتك.", 14, 0xFF9AA4B2.toInt()))
        page.addView(View(this), LinearLayout.LayoutParams(1, dp(24)))
        input = EditText(this).apply {
            hint = "الصق رابط YouTube أو معرّف الفيديو"
            singleLine = true
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(0xFF707B8B.toInt())
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(0xFF1A202B.toInt())
        }
        page.addView(input, LinearLayout.LayoutParams(-1, dp(54)))
        page.addView(View(this), LinearLayout.LayoutParams(1, dp(12)))
        page.addView(button("تشغيل في نافذة عائمة") { launchPlayer() }, LinearLayout.LayoutParams(-1, dp(54)))
        page.addView(View(this), LinearLayout.LayoutParams(1, dp(10)))
        page.addView(button("إظهار مقبض الحافة الجانبية") { launchEdge() }, LinearLayout.LayoutParams(-1, dp(54)))
        page.addView(View(this), LinearLayout.LayoutParams(1, dp(10)))
        page.addView(button("إذن الظهور فوق التطبيقات") {
            if (!Settings.canDrawOverlays(this)) startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            else status.text = "الإذن مفعّل."
        }, LinearLayout.LayoutParams(-1, dp(54)))
        status = label("يلزم إذن الظهور فوق التطبيقات.", 12, 0xFF7F8A9B.toInt())
        page.addView(status)
        setContentView(page)
    }

    private fun launchPlayer() {
        if (!Settings.canDrawOverlays(this)) {
            status.text = "امنح إذن الظهور فوق التطبيقات أولاً."
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        val id = YouTubeIds.extract(input.text.toString().trim())
        if (id == null) { status.text = "الرابط غير صالح أو لا يحتوي على معرّف فيديو واضح."; return }
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(input.windowToken, 0)
        FloatingPlayerService.start(this, id, true)
        status.text = "تم إرسال طلب تشغيل المشغّل."
    }

    private fun launchEdge() {
        if (!Settings.canDrawOverlays(this)) {
            status.text = "امنح إذن الظهور فوق التطبيقات أولاً."
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        FloatingPlayerService.start(this, "", false)
        status.text = "مقبض الحافة نشط."
    }

    private fun label(s: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size.toFloat(); setTextColor(color)
        if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    private fun button(s: String, action: () -> Unit) = TextView(this).apply {
        text = s; gravity = Gravity.CENTER; textSize = 14f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE); setBackgroundColor(0xFF263449.toInt())
        setOnClickListener { action() }
    }
}