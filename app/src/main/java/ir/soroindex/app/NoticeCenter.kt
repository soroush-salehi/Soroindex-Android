package ir.soroindex.app

import android.Manifest
import android.app.*
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.webkit.WebView
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONObject

class NoticeCenter(private val owner: Activity) {
    private val prefs = owner.getSharedPreferences("alerts", Activity.MODE_PRIVATE)
    private val manager = owner.getSystemService(NotificationManager::class.java)!!
    private val channel = "soroindex.market"
    private lateinit var page: WebView
    private var asking = false
    private var consentDialog: Dialog? = null
    private var supported = false
    private val recent = mutableListOf<Long>()
    private var lastAction = -10000L

    private fun permitted() = Build.VERSION.SDK_INT < 33 ||
        owner.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun isEnabled() = permitted() && manager.areNotificationsEnabled() &&
        (manager.getNotificationChannel(channel)?.importance ?: NotificationManager.IMPORTANCE_NONE) != NotificationManager.IMPORTANCE_NONE &&
        (Build.VERSION.SDK_INT >= 33 || prefs.getBoolean("optIn", false))

    fun attach(web: WebView, origin: String) {
        page = web
        manager.createNotificationChannel(NotificationChannel(channel, "اعلان‌های سوروایندکس", NotificationManager.IMPORTANCE_DEFAULT))
        supported = WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)
        if (!supported) {
            android.widget.Toast.makeText(owner,"لطفاً Android System WebView را به‌روز کنید",android.widget.Toast.LENGTH_LONG).show()
            return
        }
        WebViewCompat.addWebMessageListener(web, "SoroAlerts", setOf(origin)) { _, msg, source, main, reply ->
            if (!main || source.toString().trimEnd('/') != origin || msg.type != androidx.webkit.WebMessageCompat.TYPE_STRING) return@addWebMessageListener
            val raw = msg.data ?: return@addWebMessageListener
            if (raw.length > 6000) return@addWebMessageListener
            val data = runCatching { JSONObject(raw) }.getOrNull() ?: return@addWebMessageListener
            when (data.optString("action")) {
                "status" -> reply.postMessage(if (isEnabled()) "on" else "off")
                "settings" -> if (owner.hasWindowFocus()) {
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (now - lastAction >= 1500) {
                        lastAction = now
                        requestFromUser()
                    }
                }
                "show" -> if (!asking && isEnabled()) post(data.optString("body").trim(),data.optString("tag").take(100))
            }
        }
    }

    private fun settings() {
        runCatching {
            owner.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, owner.packageName))
        }.onFailure {
            android.widget.Toast.makeText(owner,"از تنظیمات گوشی، اعلان‌های سوروایندکس را فعال کنید",android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun ask(manual: Boolean = false) {
        if (!supported || asking || isEnabled() || owner.isFinishing || owner.isDestroyed ||
            (!manual && prefs.getBoolean("asked", false))) return
        prefs.edit().putBoolean("asked", true).apply()
        asking = true
        val hasRuntimePermission = Build.VERSION.SDK_INT >= 33
        val shouldOpenSettings = if (hasRuntimePermission) {
            (permitted() && !isEnabled()) ||
                (!permitted() && prefs.getBoolean("systemAsked", false) &&
                    !owner.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
        } else {
            prefs.getBoolean("optIn", false)
        }
        var launchingRuntimePrompt = false
        consentDialog = PermissionDialog(owner).show(
            openSettings = shouldOpenSettings,
            onAccept = {
                if (hasRuntimePermission && !shouldOpenSettings && !permitted()) {
                    launchingRuntimePrompt = true
                    prefs.edit().putBoolean("systemAsked", true).apply()
                    consentDialog?.dismiss()
                    owner.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 501)
                } else {
                    if (!hasRuntimePermission) prefs.edit().putBoolean("optIn", true).apply()
                    consentDialog?.dismiss()
                    if (!isEnabled()) settings()
                    refreshPage()
                }
            },
            onDismiss = {
                consentDialog = null
                if (!launchingRuntimePrompt) {
                    asking = false
                    refreshPage()
                }
            }
        )
    }

    fun refreshPage() {
        if (::page.isInitialized && !owner.isDestroyed && !owner.isFinishing) {
            page.evaluateJavascript("window.dispatchEvent(new Event('soro-refresh'))", null)
        }
    }

    fun onPermissionResult() {
        asking = false
        refreshPage()
    }

    fun requestFromUser() {
        if (asking) return
        if (isEnabled()) settings() else ask(true)
    }

    fun destroy() {
        consentDialog?.dismiss()
        consentDialog = null
    }

    private fun post(body: String, tag: String): Boolean {
        if (body.isBlank() || body.length > 1500 || tag.isBlank()) return false
        val now = android.os.SystemClock.elapsedRealtime()
        recent.removeAll { now - it > 60000 }
        if (recent.size >= 8) return false
        if (tag.startsWith("admin-") && prefs.getStringSet("seen",emptySet())?.contains(tag) == true) return false
        val tap = PendingIntent.getActivity(owner,0,Intent(owner,MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = Notification.Builder(owner,channel)
            .setSmallIcon(R.drawable.ic_notice).setContentTitle(owner.getString(R.string.app_name))
            .setContentText(body).setStyle(Notification.BigTextStyle().bigText(body))
            .setAutoCancel(true).setContentIntent(tap).setVisibility(Notification.VISIBILITY_PRIVATE)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 33 && owner.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
            manager.notify(tag,1,notification)
            recent.add(now)
            if (tag.startsWith("admin-")) {
                val seen = prefs.getStringSet("seen",emptySet()).orEmpty().take(99).toMutableSet()
                seen.add(tag)
                prefs.edit().putStringSet("seen",seen).apply()
            }
        } catch (_: SecurityException) { return false }
        return true
    }
}
