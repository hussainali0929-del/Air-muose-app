package com.novafloat.youtube

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.FrameLayout
import android.webkit.*
import android.widget.*
import kotlin.math.max
import kotlin.math.min

class FloatingPlayerService : Service() {
    private lateinit var wm: WindowManager
    private var root: LinearLayout? = null
    private var web: WebView? = null
    private var edge: TextView? = null
    private var params: WindowManager.LayoutParams? = null
    private var videoId: String? = null
    private var collapsed = false
    private val d get() = resources.displayMetrics.density
    private fun dp(v: Int) = (v * d).toInt()

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL, "Nova Float", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
        }
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        val n = builder.setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Nova Float").setContentText("مشغّل YouTube العائم نشط").setOngoing(true).build()
        startForeground(NOTIFICATION_ID, n)
    }

    override fun onStartCommand(i: Intent?, flags: Int, startId: Int): Int {
        val id = i?.getStringExtra(EXTRA_VIDEO).orEmpty()
        if (i?.getBooleanExtra(EXTRA_SHOW, false) == true && id.isNotBlank()) showPlayer(id) else showEdge()
        return START_STICKY
    }

    private fun showPlayer(id: String) {
        removeEdge()
        if (root != null) {
            if (videoId != id) {
                videoId = id
                web?.evaluateJavascript("window.loadVideo && window.loadVideo('${safeJs(id)}')", null)
            }
            return
        }
        videoId = id
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(12, 16, 23))
            elevation = dp(18).toFloat()
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), 0, dp(6), 0)
            setBackgroundColor(Color.rgb(27, 35, 48))
        }
        val name = TextView(this).apply {
            text = "NOVA  •  YOUTUBE"; textSize = 10f; letterSpacing = .12f
            setTextColor(0xFFDCE5F2.toInt())
        }
        top.addView(name, LinearLayout.LayoutParams(0, dp(42), 1f))
        top.addView(control("–") { toggleCollapse() })
        top.addView(control("×") { closePlayer() })
        val player = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = true
            settings.loadsImagesAutomatically = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onReceivedError(v: WebView?, r: WebResourceRequest?, e: WebResourceError?) {
                    if (r?.isForMainFrame == true) Toast.makeText(this@FloatingPlayerService,
                        "تعذّر تحميل مشغّل YouTube. تحقق من الإنترنت.", Toast.LENGTH_SHORT).show()
                }
            }
            loadDataWithBaseURL("https://www.youtube.com", html(id), "text/html", "UTF-8", null)
        }
        web = player
        panel.addView(top, LinearLayout.LayoutParams(-1, dp(42)))
        val videoFrame = FrameLayout(this)
        videoFrame.addView(player, FrameLayout.LayoutParams(-1, -1))
        val resizeGrip = TextView(this).apply {
            text = "◢"; textSize = 17f; gravity = Gravity.CENTER
            setTextColor(0xFFE6EDF7.toInt()); setBackgroundColor(0x8833445D.toInt())
            contentDescription = "Resize floating player"
        }
        videoFrame.addView(resizeGrip, FrameLayout.LayoutParams(dp(30), dp(30), Gravity.BOTTOM or Gravity.END))
        val widthGrip = TextView(this).apply {
            text = "↔"; textSize = 14f; gravity = Gravity.CENTER
            setTextColor(0xFFE6EDF7.toInt()); setBackgroundColor(0x8833445D.toInt())
            contentDescription = "Change player width"
        }
        videoFrame.addView(widthGrip, FrameLayout.LayoutParams(dp(26), dp(48), Gravity.END or Gravity.CENTER_VERTICAL))
        val heightGrip = TextView(this).apply {
            text = "↕"; textSize = 14f; gravity = Gravity.CENTER
            setTextColor(0xFFE6EDF7.toInt()); setBackgroundColor(0x8833445D.toInt())
            contentDescription = "Change player height"
        }
        videoFrame.addView(heightGrip, FrameLayout.LayoutParams(dp(48), dp(26), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL))
        panel.addView(videoFrame, LinearLayout.LayoutParams(-1, 0, 1f))
        val lp = WindowManager.LayoutParams(dp(360), dp(250), overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.TOP or Gravity.START; x = dp(20); y = dp(90)
        }
        root = panel; params = lp
        attachDrag(top, lp)
        attachResize(resizeGrip, lp, true, true)
        attachResize(widthGrip, lp, true, false)
        attachResize(heightGrip, lp, false, true)
        try { wm.addView(panel, lp) } catch (_: Exception) {
            root = null; params = null
            Toast.makeText(this, "فشل إنشاء النافذة. تحقق من إذن الظهور فوق التطبيقات.", Toast.LENGTH_LONG).show()
        }
    }

    private fun html(id: String) = """
<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<style>html,body{margin:0;width:100%;height:100%;background:#000;overflow:hidden}#player{position:absolute;inset:0;width:100%;height:100%}</style>
</head><body><div id="player"></div><script>
var s=document.createElement('script');s.src='https://www.youtube.com/iframe_api';document.head.appendChild(s);
var yt;function onYouTubeIframeAPIReady(){yt=new YT.Player('player',{width:'100%',height:'100%',videoId:'${safeJs(id)}',
playerVars:{playsinline:1,rel:0,controls:1,fs:0},events:{onReady:function(e){}}});}
window.loadVideo=function(v){if(yt&&yt.loadVideoById)yt.loadVideoById(v);};
</script></body></html>
"""

    private fun showEdge() {
        if (edge != null) return
        val handle = TextView(this).apply {
            text = "‹"; textSize = 25f; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); setBackgroundColor(0xFF34445D.toInt()); alpha = .94f
            setOnClickListener { showPlayer(videoId ?: DEFAULT_VIDEO) }
        }
        val lp = WindowManager.LayoutParams(dp(28), dp(76), overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.CENTER_VERTICAL or Gravity.START }
        edge = handle
        try { wm.addView(handle, lp) } catch (_: Exception) { edge = null }
    }

    private fun toggleCollapse() {
        val panel = root ?: return
        val lp = params ?: return
        collapsed = !collapsed
        lp.width = dp(if (collapsed) 190 else 360)
        lp.height = dp(if (collapsed) 46 else 250)
        web?.visibility = if (collapsed) View.GONE else View.VISIBLE
        try { wm.updateViewLayout(panel, lp) } catch (_: Exception) {}
    }

    private fun closePlayer() {
        root?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        web?.apply { stopLoading(); loadUrl("about:blank"); destroy() }
        root = null; params = null; web = null; videoId = null; collapsed = false
        showEdge()
    }
    private fun removeEdge() {
        edge?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        edge = null
    }

    private fun attachDrag(handle: View, lp: WindowManager.LayoutParams) {
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0
        handle.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> { downX=ev.rawX; downY=ev.rawY; startX=lp.x; startY=lp.y; true }
                MotionEvent.ACTION_MOVE -> {
                    lp.x = startX + (ev.rawX-downX).toInt()
                    lp.y = startY + (ev.rawY-downY).toInt()
                    val dm = resources.displayMetrics
                    lp.x = min(max(0, lp.x), max(0, dm.widthPixels-lp.width))
                    lp.y = min(max(0, lp.y), max(0, dm.heightPixels-lp.height))
                    try { root?.let { wm.updateViewLayout(it, lp) } } catch (_: Exception) {}
                    true
                }
                else -> false
            }
        }
    }

    private fun attachResize(grip: View, lp: WindowManager.LayoutParams, changeWidth: Boolean, changeHeight: Boolean) {
        var downX = 0f; var downY = 0f; var startW = 0; var startH = 0
        grip.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> { downX=ev.rawX; downY=ev.rawY; startW=lp.width; startH=lp.height; true }
                MotionEvent.ACTION_MOVE -> {
                    val dm = resources.displayMetrics
                    if (changeWidth) lp.width = (startW + (ev.rawX-downX).toInt()).coerceIn(dp(220), dm.widthPixels)
                    if (changeHeight) lp.height = (startH + (ev.rawY-downY).toInt()).coerceIn(dp(150), dm.heightPixels)
                    try { root?.let { wm.updateViewLayout(it, lp) } } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }
    }

    private fun control(s: String, action: () -> Unit) = TextView(this).apply {
        text=s; textSize=23f; gravity=Gravity.CENTER; setTextColor(Color.WHITE)
        setPadding(dp(10), 0, dp(10), 0); setOnClickListener { action() }
    }
    private fun safeJs(s: String) = s.replace("\\", "").replace("'", "")
    private fun overlayType() = if (Build.VERSION.SDK_INT >= 26)
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE

    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { closePlayer(); removeEdge(); super.onDestroy() }

    companion object {
        private const val CHANNEL = "nova_float_channel"
        private const val NOTIFICATION_ID = 719
        private const val EXTRA_VIDEO = "video"
        private const val EXTRA_SHOW = "show"
        private const val DEFAULT_VIDEO = "M7lc1UVf-VE"
        fun start(c: Context, id: String, show: Boolean) {
            val i = Intent(c, FloatingPlayerService::class.java).putExtra(EXTRA_VIDEO, id).putExtra(EXTRA_SHOW, show)
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
        }
    }
}