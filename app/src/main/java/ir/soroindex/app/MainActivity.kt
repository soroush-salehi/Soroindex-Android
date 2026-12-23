package ir.soroindex.app

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.graphics.Color
import android.net.Uri
import android.content.Intent
import android.view.Gravity
import android.view.View
import android.webkit.*
import android.widget.*

class MainActivity : Activity() {
    private val notices by lazy { NoticeCenter(this) }
    private val home = "https://app.sorodev.ir/"
    private lateinit var web: WebView
    private lateinit var overlay: LinearLayout
    private lateinit var message: TextView
    private lateinit var retry: Button
    private val handler = Handler(Looper.getMainLooper())
    private var failed = false
    private var active = false
    private val reconnect = object : Runnable {
        override fun run() { if (active && failed) load(); if (active) handler.postDelayed(this, 8000) }
    }
    private fun trusted(uri: Uri) = uri.scheme == "https" && uri.host == "app.sorodev.ir" && (uri.port == -1 || uri.port == 443)
    private fun load() { failed = false; message.text = "در حال اتصال…"; retry.visibility = View.GONE; overlay.visibility = View.VISIBLE; web.loadUrl(home) }
    private fun error() { failed = true; message.text = "ارتباط با سوروایندکس برقرار نشد"; retry.visibility = View.VISIBLE; overlay.visibility = View.VISIBLE }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
        web = WebView(this)
        notices.attach(web,home.trimEnd('/'))
        web.setBackgroundColor(Color.parseColor("#171C1F"))
        root.addView(web, FrameLayout.LayoutParams(-1,-1))
        overlay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setBackgroundColor(Color.parseColor("#171C1F")); setPadding(32,32,32,32) }
        val logo = ImageView(this).apply { setImageResource(R.drawable.logo); scaleType = ImageView.ScaleType.FIT_CENTER }
        val size = (88 * resources.displayMetrics.density).toInt()
        overlay.addView(logo, LinearLayout.LayoutParams(size,size))
        message = TextView(this).apply { textSize = 17f; gravity = Gravity.CENTER; setTextColor(Color.WHITE); setPadding(0,24,0,24) }
        overlay.addView(message)
        retry = Button(this).apply { text = "تلاش مجدد"; setOnClickListener { load() } }
        overlay.addView(retry)
        root.addView(overlay, FrameLayout.LayoutParams(-1,-1))
        setContentView(root)
        web.settings.apply { javaScriptEnabled = true; domStorageEnabled = true; allowFileAccess = false; allowContentAccess = false; mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW; javaScriptCanOpenWindowsAutomatically = false; setSupportMultipleWindows(false) }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (trusted(request.url)) return false
                if (request.isForMainFrame && request.url.scheme in listOf("https", "http")) { try { startActivity(Intent(Intent.ACTION_VIEW, request.url)) } catch (_: Exception) {} }
                return true
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, err: WebResourceError) { if (request.isForMainFrame) error() }
            override fun onPageFinished(view: WebView, url: String) { if (!failed && trusted(Uri.parse(url))) overlay.visibility = View.GONE }
        }
        load()
        notices.ask()
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 501) web.evaluateJavascript("window.dispatchEvent(new Event('soro-refresh'))", null)
    }
    override fun onResume() { super.onResume(); active = true; web.onResume(); web.evaluateJavascript("window.dispatchEvent(new Event('soro-refresh'))",null); handler.postDelayed(reconnect, 8000) }
    override fun onPause() { active = false; handler.removeCallbacks(reconnect); web.onPause(); super.onPause() }
    @Deprecated("Legacy back handling") override fun onBackPressed() { if (overlay.visibility != View.VISIBLE && web.canGoBack()) web.goBack() else super.onBackPressed() }
    override fun onDestroy() { handler.removeCallbacksAndMessages(null); web.destroy(); super.onDestroy() }
}
