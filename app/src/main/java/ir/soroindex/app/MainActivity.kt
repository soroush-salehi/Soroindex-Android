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
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.*

class MainActivity : Activity() {
    companion object {
        const val HOME = "https://web.soroindex.ir/"
        const val ORIGIN = "https://web.soroindex.ir"
    }

    private val notices by lazy { NoticeCenter(this) }
    private val prefs by lazy { getSharedPreferences("app_settings", MODE_PRIVATE) }
    private val connectivity by lazy { getSystemService(ConnectivityManager::class.java) }
    private val handler = Handler(Looper.getMainLooper())
    private val bg = Color.rgb(15, 23, 31)
    private val surface = Color.rgb(25, 38, 48)
    private val accent = Color.rgb(86, 225, 190)
    private lateinit var web: WebView
    private lateinit var overlay: LinearLayout
    private lateinit var message: TextView
    private lateinit var hint: TextView
    private lateinit var retry: Button
    private lateinit var progress: ProgressBar
    private lateinit var connection: TextView
    private var failed = false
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
            updateStatus()
            if (reconnected && failed) load()
        }
    }
    private fun updateStatus() {
        wasOnline = online()
        connection.text = if (wasOnline) "● آنلاین" else "● آفلاین"
        connection.setTextColor(if (wasOnline) accent else Color.rgb(250, 181, 111))
    }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }
    private fun load() {
        failed = false
        overlay.visibility = View.VISIBLE
        retry.visibility = View.GONE
        message.text = "در حال اتصال به سوروایندکس…"
        hint.text = "لطفاً کمی صبر کنید"
        progress.visibility = View.VISIBLE
        if (connectivity?.activeNetwork == null) { error("اتصال اینترنت در دسترس نیست", "اینترنت را بررسی کنید؛ پس از اتصال دوباره تلاش می‌کنیم."); return }
        web.loadUrl(HOME)
    }
    private fun error(title: String, detail: String) {
        failed = true
        progress.visibility = View.INVISIBLE
        message.text = title
        hint.text = detail
        retry.visibility = View.VISIBLE
        overlay.visibility = View.VISIBLE
    }

    private fun action(text: String, description: String, callback: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text; contentDescription = description
            gravity = Gravity.CENTER; textSize = 14f; setTextColor(Color.WHITE)
            minHeight = dp(48); setPadding(dp(13), 0, dp(13), 0)
            background = rounded(surface, 12)
            isClickable = true; isFocusable = true
            setOnClickListener {
                if (prefs.getBoolean("haptics", true)) performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                callback()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        applyPrivacy()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setPadding(dp(12), dp(6), dp(12), dp(6))
        }
        val brand = ImageView(this).apply { setImageResource(R.drawable.logo); contentDescription = "سوروایندکس" }
        header.addView(brand, LinearLayout.LayoutParams(dp(36), dp(36)))
        val brandInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8),0,dp(8),0)
        }
        brandInfo.addView(TextView(this).apply {
            text = "سوروایندکس"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
        })
        connection = TextView(this).apply { textSize = 11f }
        brandInfo.addView(connection)
        header.addView(brandInfo, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(action("↻", "تازه‌سازی") { if (failed) load() else web.reload() })
        header.addView(action("تنظیمات", "تنظیمات برنامه") { showSettings() },
            LinearLayout.LayoutParams(-2,-2).apply { marginStart = dp(6) })
        root.addView(header, LinearLayout.LayoutParams(-1,-2))
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progressTintList = android.content.res.ColorStateList.valueOf(accent)
        }
        root.addView(progress, LinearLayout.LayoutParams(-1, dp(3)))
        val content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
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
        retry = Button(this).apply {
            text = "تلاش دوباره"; setOnClickListener { load() }
            setTextColor(bg); background = rounded(accent,12)
        }
        overlay.addView(retry, LinearLayout.LayoutParams(dp(180),dp(48)))
        content.addView(overlay, FrameLayout.LayoutParams(-1,-1))
        setContentView(root)
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress < 100 && !failed) View.VISIBLE else View.INVISIBLE
            }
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
                if (trusted(Uri.parse(url))) failed = false
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, err: WebResourceError) {
                if (request.isForMainFrame) error("ارتباط برقرار نشد", "اتصال اینترنت و دسترسی به سایت را بررسی کنید.")
            }
            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (request.isForMainFrame && response.statusCode >= 500)
                    error("سرور موقتاً در دسترس نیست", "کد خطا: ${response.statusCode}؛ کمی بعد دوباره تلاش کنید.")
            }
            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
                handler.cancel()
            }
            override fun onPageFinished(view: WebView, url: String) {
                if (!failed && trusted(Uri.parse(url))) overlay.visibility = View.GONE
                CookieManager.getInstance().flush()
            }
        }
        web.setDownloadListener { url, _, _, _, _ ->
            val uri = Uri.parse(url)
            if (trusted(uri)) AlertDialog.Builder(this).setTitle("باز کردن فایل")
                .setMessage("فایل در مرورگر گوشی باز خواهد شد.").setNegativeButton("لغو", null)
                .setPositiveButton("باز کردن") { _, _ -> openExternal(uri) }.show()
        }
        updateStatus()
        if (savedInstanceState == null || web.restoreState(savedInstanceState) == null) load()
        else overlay.visibility = View.GONE
        notices.ask()
    }

    private fun openExternal(uri: Uri) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
            .onFailure { toast("مرورگر مناسب پیدا نشد") }
    }
    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    private fun applyPrivacy() {
        if (prefs.getBoolean("privacy", false)) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
    private fun sharePage() {
        val url = HOME
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, "سوروایندکس\n$url")
        }
        startActivity(Intent.createChooser(intent, "اشتراک‌گذاری"))
    }
    private fun showSettings() {
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(20),dp(12),dp(20),dp(12))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        fun item(label: String, callback: () -> Unit) {
            panel.addView(Button(this).apply { text = label; setOnClickListener { callback() } },
                LinearLayout.LayoutParams(-1,-2))
        }
        val status = TextView(this).apply {
            text = if (notices.isEnabled()) "اعلان‌های گوشی فعال هستند" else "اعلان‌های گوشی غیرفعال هستند"
            textSize = 14f; setPadding(0,dp(4),0,dp(10))
        }
        panel.addView(status)
        val scroll = ScrollView(this).apply { addView(panel) }
        val dialog = AlertDialog.Builder(this).setTitle("تنظیمات سوروایندکس").setView(scroll).setPositiveButton("بستن",null).create()
        item("مدیریت مجوز اعلان") { dialog.dismiss(); notices.requestFromUser() }
        item("ارسال اعلان آزمایشی") { dialog.dismiss(); if (!notices.test()) toast("ابتدا مجوز اعلان را فعال کنید") }
        panel.addView(Switch(this).apply {
            text = "لرزش هنگام لمس"; isChecked = prefs.getBoolean("haptics", true)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("haptics",checked).apply() }
        })
        panel.addView(Switch(this).apply {
            text = "جلوگیری از ثبت تصویر صفحه"; isChecked = prefs.getBoolean("privacy", false)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("privacy",checked).apply(); applyPrivacy() }
        })
        item("اشتراک‌گذاری برنامه") { dialog.dismiss(); sharePage() }
        item("باز کردن در مرورگر") { dialog.dismiss(); openExternal(Uri.parse(HOME)) }
        item("پاک‌سازی کش (بدون خروج از حساب)") { web.clearCache(true); toast("کش پاک شد") }
        panel.addView(TextView(this).apply {
            text = "نسخه ۲.۰ • Android\nاعلان آزمایشی فقط عملکرد اعلان بومی را بررسی می‌کند."
            textSize = 12f; setPadding(0,dp(8),0,0)
        })
        dialog.show()
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (code == 501) notices.onPermissionResult()
    }
    override fun onSaveInstanceState(outState: Bundle) {
        web.saveState(outState); super.onSaveInstanceState(outState)
    }
    override fun onResume() {
        super.onResume(); active = true; web.onResume(); updateStatus()
        if (!callbackRegistered) {
            runCatching { connectivity?.registerDefaultNetworkCallback(networkCallback); callbackRegistered = connectivity != null }
        }
        notices.refreshPage()
        if (failed && online()) load()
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
        web.stopLoading(); web.destroy(); super.onDestroy()
    }
}
