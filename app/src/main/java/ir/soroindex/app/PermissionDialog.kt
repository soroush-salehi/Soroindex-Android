package ir.soroindex.app

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** The branded consent screen. The actual OS permission prompt remains controlled by Android. */
internal class PermissionDialog(private val activity: Activity) {
    private val bg = Color.rgb(15, 23, 31)
    private val surface = Color.rgb(25, 38, 48)
    private val accent = Color.rgb(86, 225, 190)
    private val muted = Color.rgb(173, 190, 204)
    private val border = Color.rgb(49, 65, 75)
    private fun dp(value: Int) = (value * activity.resources.displayMetrics.density + 0.5f).toInt()

    private fun shape(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun text(label: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(activity).apply {
            text = label
            textSize = size
            gravity = Gravity.CENTER
            textDirection = View.TEXT_DIRECTION_RTL
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            setLineSpacing(dp(3).toFloat(), 1f)
        }

    private fun button(label: String, primary: Boolean, action: () -> Unit) =
        text(label, 15f, if (primary) bg else Color.WHITE, primary).apply {
            minHeight = dp(52)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            isClickable = true
            isFocusable = true
            background = RippleDrawable(
                ColorStateList.valueOf(if (primary) 0x22000000 else 0x22FFFFFF),
                shape(if (primary) accent else surface, 14, if (primary) null else border),
                null
            )
            setOnClickListener { action() }
        }

    fun show(openSettings: Boolean, onAccept: () -> Unit, onDismiss: () -> Unit): Dialog {
        val dialog = Dialog(activity)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            gravity = Gravity.CENTER_HORIZONTAL
            background = shape(surface, 26, border)
            setPadding(dp(24), dp(28), dp(24), dp(22))
        }
        fun add(view: View, top: Int = 0) {
            panel.addView(view, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })
        }

        val bell = ImageView(activity).apply {
            setImageResource(R.drawable.ic_notice)
            setColorFilter(accent)
            background = shape(Color.rgb(25, 62, 60), 21)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(17), dp(17), dp(17), dp(17))
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        panel.addView(bell, LinearLayout.LayoutParams(dp(70), dp(70)))
        add(text("اعلان‌های سوروایندکس", 23f, Color.WHITE, true), 18)
        add(text(
            if (openSettings) "دسترسی اعلان‌ها در تنظیمات گوشی غیرفعال است. برای دریافت اطلاعیه‌ها، آن را فعال کنید."
            else "با فعال‌کردن اعلان‌ها، اطلاعیه‌های سوروایندکس را هنگام استفاده از برنامه روی گوشی دریافت کنید.",
            14f, muted
        ), 10)
        add(button(if (openSettings) "باز کردن تنظیمات گوشی" else "فعال‌سازی اعلان‌ها", true) { onAccept() }, 24)
        add(button("فعلاً نه", false) { dialog.dismiss() }, 10)
        val scroll = ScrollView(activity).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = false
            addView(panel)
        }
        dialog.setContentView(scroll)
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(true)
        dialog.setOnDismissListener { onDismiss() }
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0.65f)
        }
        dialog.show()
        val width = minOf(activity.resources.displayMetrics.widthPixels - dp(36), dp(420))
        dialog.window?.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT)
        return dialog
    }
}
