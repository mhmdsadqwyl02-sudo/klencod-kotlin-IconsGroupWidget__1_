package com.iconsgroup.widget

import android.accessibilityservice.AccessibilityService
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout

/**
 * Island: كبسولة صغيرة قرب الكاميرا تفتح مجلد التطبيقات عند الضغط.
 * تعمل كخدمة وصولية (TYPE_ACCESSIBILITY_OVERLAY) فلا تحتاج إذن «الظهور فوق التطبيقات».
 * لا تقرأ أي محتوى من الشاشة (canRetrieveWindowContent = false).
 */
class IslandService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: IslandService? = null

        fun isEnabled(ctx: Context): Boolean {
            val s = android.provider.Settings.Secure.getString(
                ctx.contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val cn = ComponentName(ctx, IslandService::class.java)
            return s.split(':').any {
                it.equals(cn.flattenToString(), true) || it.equals(cn.flattenToShortString(), true)
            }
        }
    }

    private var wm: WindowManager? = null
    private var capsule: View? = null
    private var panel: View? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        refresh()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // عند تغيّر النافذة الأمامية (فتح تطبيق...) نغلق لوحة المجلد
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && panel != null) hidePanel()
    }

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        removeAll()
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        removeAll()
        instance = null
        super.onDestroy()
    }

    // ---------- الكبسولة ----------

    /** يعيد رسم الكبسولة حسب الإعدادات الحالية (يُستدعى بعد أي تعديل). */
    fun refresh() {
        val w = wm ?: return
        hidePanel()
        capsule?.let { try { w.removeView(it) } catch (e: Exception) { } }
        capsule = null

        val cfg = Store.loadIsland(this)
        if (!cfg.enabled) return
        val st = cfg.style

        val v = View(this)
        v.background = roundRect(st.color, dp(st.radius))
        // نقر = فتح/إغلاق اللوحة. سحب لأعلى/لأسفل ونقر مزدوج حسب ما تحدده في صفحة Island.
        fun spec(s: String): (() -> Unit)? =
            if (s.isEmpty()) null else ({ vibrate(cfg.vibrate); Gestures.run(this, s, ISLAND_ID) })
        Gestures.attach(
            v,
            Handlers(
                onTap = { vibrate(cfg.vibrate); if (panel != null) hidePanel() else showPanel() },
                onDouble = spec(cfg.gDouble),
                onUp = spec(cfg.gUp) ?: { hidePanel() }, // افتراضياً: السحب لأعلى يغلق اللوحة
                onDown = spec(cfg.gDown)
            )
        )
        val lp = params(dp(st.width), dp(st.height), 0)
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        lp.x = dp(st.offX)
        lp.y = dp(st.offY)
        try {
            w.addView(v, lp)
            capsule = v
        } catch (e: Exception) {
        }
    }

    private fun params(w: Int, h: Int, extraFlags: Int): WindowManager.LayoutParams {
        val lp = WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or extraFlags,
            PixelFormat.TRANSLUCENT
        )
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        return lp
    }

    // ---------- لوحة المجلد ----------

    /** تظهر اللوحة (تُستخدم أيضاً لزر «معاينة» في التطبيق). */
    fun showPanel() {
        val w = wm ?: return
        if (panel != null) return
        val cfg = Store.loadIsland(this)
        val data = Store.load(this, ISLAND_ID)
        val style = data.settings.popup

        val content = FolderPanel.build(
            this, data.flat(), style,
            resources.displayMetrics.widthPixels - dp(16),
            onLaunch = { hidePanel(); launchItem(it) },
            onAdd = {
                hidePanel()
                startActivity(
                    Intent(this, PickAppsActivity::class.java)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, ISLAND_ID)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
            onLong = { item ->
                hidePanel()
                startActivity(EditItemActivity.intent(this, ISLAND_ID, item).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            },
            onGesture = { spec ->
                if (!Gestures.isPopup(spec)) hidePanel()
                Gestures.run(this, spec, ISLAND_ID)
            },
            onPanelLong = {
                hidePanel()
                startActivity(
                    Intent(this, ConfigActivity::class.java)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, ISLAND_ID)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )

        val root = FrameLayout(this)
        root.addView(content)
        root.setOnTouchListener { _, e ->
            if (e.action == MotionEvent.ACTION_OUTSIDE) { hidePanel(); true } else false
        }

        val lp = params(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        )
        lp.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        lp.y = dp(cfg.style.offY + cfg.style.height + style.offsetY)
        try {
            w.addView(root, lp)
            panel = root
            root.alpha = 0f
            root.scaleX = 0.6f
            root.scaleY = 0.6f
            root.pivotY = 0f
            root.post {
                root.pivotX = root.width / 2f
                root.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180).start()
            }
        } catch (e: Exception) {
        }
    }

    fun hidePanel() {
        panel?.let { try { wm?.removeView(it) } catch (e: Exception) { } }
        panel = null
    }

    private fun removeAll() {
        hidePanel()
        capsule?.let { try { wm?.removeView(it) } catch (e: Exception) { } }
        capsule = null
    }

    private fun vibrate(on: Boolean) {
        if (!on) return
        try {
            val vib: Vibrator = if (Build.VERSION.SDK_INT >= 31) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vib.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (e: Exception) {
        }
    }
}
