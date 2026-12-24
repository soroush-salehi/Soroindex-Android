package ir.soroindex.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.view.WindowInsets
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.webkit.*
import android.widget.*

class MainActivity : Activity() {
    companion object {
        const val HOME = "https://web.soroindex.ir/"
        const val ORIGIN = "https://web.soroindex.ir"
    }

    private val notices by lazy { NoticeCenter(this) }
    private val connectivity by lazy { getSystemService(ConnectivityManager::class.java) }
    private val handler = Handler(Looper.getMainLooper())
    private val bg = Color.rgb(15, 23, 31)
    private val accent = Color.rgb(86, 225, 190)
    private lateinit var web: WebView
    private lateinit var overlay: LinearLayout
    private lateinit var message: TextView
    private lateinit var hint: TextView
    private lateinit var retry: Button
    private lateinit var progress: ProgressBar
    private var failed = false
    private var loading = false
    private val loadTimeout = Runnable {
        if (loading && !isDestroyed && !isFinishing) {
            web.stopLoading()
            error("ارتباط طولانی شد", "اتصال اینترنت را بررسی کنید و دوباره تلاش کنید.")
        }
    }
    private var active = false
    private var callbackRegistered = false
    private var wasOnline = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = onNetworkChanged()
        override fun onLost(network: Network) = onNetworkChanged()
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = onNetworkChanged()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density + 0.5f).toInt()
    private fun trusted(uri: Uri) = uri.scheme == "https" && uri.host == "web.soroindex.ir" &&
        (uri.port == -1 || uri.port == 443) && uri.userInfo == null
    private fun online(): Boolean {
        val caps = connectivity?.getNetworkCapabilities(connectivity?.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    private fun onNetworkChanged() {
        handler.post {
            if (!active || isDestroyed) return@post
            val connected = online()
            val reconnected = connected && !wasOnline
            updateNetworkState()
            if (reconnected && failed) load()
        }
    }
    private fun updateNetworkState() {
        wasOnline = online()
    }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun load() {
        handler.removeCallbacks(loadTimeout)
        failed = false
        loading = true
        overlay.visibility = View.VISIBLE
        retry.visibility = View.GONE
        message.text = "در حال اتصال به سوروایندکس…"
        hint.text = "لطفاً کمی صبر کنید"
        progress.visibility = View.VISIBLE
        if (connectivity?.activeNetwork == null) { error("اتصال اینترنت در دسترس نیست", "اینترنت را بررسی کنید؛ پس از اتصال دوباره تلاش می‌کنیم."); return }
        handler.postDelayed(loadTimeout, 30000L)
        web.loadUrl(HOME)
    }
    private fun error(title: String, detail: String) {
        handler.removeCallbacks(loadTimeout)
        loading = false
        failed = true
        progress.visibility = View.INVISIBLE
        message.text = title
        hint.text = detail
        retry.visibility = View.VISIBLE
        overlay.visibility = View.VISIBLE
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        val content = FrameLayout(this).apply { setBackgroundColor(bg) }
        web = WebView(this).apply {
            setBackgroundColor(bg)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                mediaPlaybackRequiresUserGesture = true
                safeBrowsingEnabled = true
            }
        }
        WebView.setWebContentsDebuggingEnabled(false)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, false)
        notices.attach(web, ORIGIN)
        content.addView(web, FrameLayout.LayoutParams(-1, -1))
        overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setBackgroundColor(bg); setPadding(dp(24),dp(24),dp(24),dp(24))
        }
        overlay.addView(ImageView(this).apply {
            setImageResource(R.drawable.logo); scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(96), dp(96)))
        message = TextView(this).apply {
            textSize = 19f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD); setPadding(0,dp(20),0,dp(8))
        }
        overlay.addView(message)
        hint = TextView(this).apply {
            textSize = 14f; gravity = Gravity.CENTER; setTextColor(Color.rgb(173,190,204))
            setPadding(0,0,0,dp(20))
        }
        overlay.addView(hint)
        progress = ProgressBar(this).apply {
            isIndeterminate = true
            indeterminateTintList = android.content.res.ColorStateList.valueOf(accent)
        }
        overlay.addView(progress, LinearLayout.LayoutParams(dp(28),dp(28)).apply {
            bottomMargin = dp(12)
        })
        retry = Button(this).apply {
            text = "تلاش دوباره"; setOnClickListener { load() }
            setTextColor(bg); background = rounded(accent,12)
        }
        overlay.addView(retry, LinearLayout.LayoutParams(dp(180),dp(48)))
        content.addView(overlay, FrameLayout.LayoutParams(-1,-1))
        setContentView(content)
        if (Build.VERSION.SDK_INT >= 35) {
            content.setOnApplyWindowInsetsListener { view, insets ->
                val safe = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime())
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom)
                insets
            }
            content.requestApplyInsets()
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) { request.deny() }
            override fun onGeolocationPermissionsShowPrompt(origin: String, cb: GeolocationPermissions.Callback) {
                cb.invoke(origin, false, false)
            }
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (trusted(request.url)) return false
                if (request.isForMainFrame && request.hasGesture() && request.url.scheme == "https") {
                    openExternal(request.url)
                }
                return true
            }
            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                if (trusted(Uri.parse(url)) && !failed) {
                    loading = true
                    handler.removeCallbacks(loadTimeout)
                    handler.postDelayed(loadTimeout, 30000L)
                }
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, err: WebResourceError) {
                if (request.isForMainFrame) error("ارتباط برقرار نشد", "اتصال اینترنت و دسترسی به سایت را بررسی کنید.")
            }
            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (request.isForMainFrame && response.statusCode >= 400)
                    error("بارگذاری صفحه ناموفق بود", "کد خطا: ${response.statusCode}؛ دوباره تلاش کنید.")
            }
            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
                handler.cancel()
                if (error.url == view.url || error.url == HOME) {
                    this@MainActivity.error("اتصال امن برقرار نشد", "گواهی امنیتی سایت یا تاریخ و ساعت گوشی را بررسی کنید.")
                }
            }
            override fun onPageFinished(view: WebView, url: String) {
                if (!failed && trusted(Uri.parse(url))) {
                    handler.removeCallbacks(loadTimeout)
                    loading = false
                    overlay.visibility = View.GONE
                    notices.ask()
                }
                CookieManager.getInstance().flush()
            }
        }
        web.setDownloadListener { url, _, _, _, _ ->
            val uri = Uri.parse(url)
            if (trusted(uri)) AlertDialog.Builder(this).setTitle("باز کردن فایل")
                .setMessage("فایل در مرورگر گوشی باز خواهد شد.").setNegativeButton("لغو", null)
                .setPositiveButton("باز کردن") { _, _ -> openExternal(uri) }.show()
        }
        updateNetworkState()
        if (savedInstanceState == null || web.restoreState(savedInstanceState) == null) load()
        else { overlay.visibility = View.GONE }
    }

    private fun openExternal(uri: Uri) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            .onFailure { toast("مرورگر مناسب پیدا نشد") }
    }
    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (code == 501) notices.onPermissionResult()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        web.saveState(outState); super.onSaveInstanceState(outState)
    }
    override fun onResume() {
        super.onResume(); active = true; web.onResume(); val reconnected = !wasOnline && online(); updateNetworkState()
        if (!callbackRegistered) {
            runCatching { connectivity?.registerDefaultNetworkCallback(networkCallback); callbackRegistered = connectivity != null }
        }
        notices.refreshPage()
        if (failed && reconnected) load()
    }
    override fun onPause() {
        active = false
        if (callbackRegistered) { runCatching { connectivity?.unregisterNetworkCallback(networkCallback) }; callbackRegistered = false }
        web.onPause(); CookieManager.getInstance().flush(); super.onPause()
    }
    @Deprecated("Legacy back handling")
    override fun onBackPressed() {
        if (!failed && web.canGoBack()) web.goBack() else super.onBackPressed()
    }
    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        notices.destroy()
        web.stopLoading(); web.destroy(); super.onDestroy()
    }
}
