package com.iconsgroup.widget

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

/** ما يحدث عند كل إيماءة على عنصر. null = الإيماءة غير مستخدمة. */
class Handlers(
    val onTap: () -> Unit,
    val onDouble: (() -> Unit)? = null,
    val onUp: (() -> Unit)? = null,
    val onDown: (() -> Unit)? = null,
    val onLong: (() -> Unit)? = null
)

/**
 * الإيماءات: سحب لأعلى، سحب لأسفل، نقر مزدوج (+ ضغط مطول).
 * الإجراء يُخزَّن كنص (spec):
 *   ""            بلا إجراء
 *   "popup:ID"    فتح النافذة المنبثقة لويدجت/Island رقم ID (تتكدّس فوق الحالية)
 *   "app:PKG"     تشغيل تطبيق
 *   "act:ACTION"  تشغيل اختصار نظام
 */
object Gestures {

    // ---------- تنفيذ الإجراء ----------

    fun openPopup(ctx: Context, id: Int) {
        if (id == ISLAND_ID) {
            IslandService.instance?.showPanel()
            return
        }
        ctx.startActivity(
            Intent(ctx, FolderPopupActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                .putExtra(FolderPopupActivity.EXTRA_INDEX, -1)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** ينفّذ الإجراء. [selfId] هو الويدجت الحالي (لقيمة "popup" القديمة بدون رقم). */
    fun run(ctx: Context, spec: String, selfId: Int) {
        when {
            spec == "popup" -> openPopup(ctx, selfId)
            spec.startsWith("popup:") -> openPopup(ctx, spec.removePrefix("popup:").toIntOrNull() ?: selfId)
            spec.startsWith("app:") -> ctx.launchPkg(spec.removePrefix("app:"))
            spec.startsWith("act:") -> ctx.launchAction(spec.removePrefix("act:"))
        }
    }

    /** true إذا كان الإجراء يفتح نافذة منبثقة (فلا نغلق النافذة الحالية، لتتكدّس). */
    fun isPopup(spec: String): Boolean = spec == "popup" || spec.startsWith("popup:")

    fun label(ctx: Context, spec: String): String = when {
        spec.isEmpty() -> ctx.getString(R.string.g_none)
        spec == "popup" -> ctx.getString(R.string.g_popup)
        spec.startsWith("popup:") -> {
            val id = spec.removePrefix("popup:").toIntOrNull()
            ctx.getString(R.string.g_popup_of, if (id == ISLAND_ID) ctx.getString(R.string.island_folder) else "#$id")
        }
        spec.startsWith("app:") -> ctx.appLabel(spec.removePrefix("app:"))
        spec.startsWith("act:") -> Shortcuts.byAction(spec.removePrefix("act:"))?.label ?: spec.removePrefix("act:")
        else -> spec
    }

    // ---------- اختيار الإجراء ----------

    fun pick(a: Activity, title: String, onResult: (String) -> Unit) {
        val opts = arrayOf(
            a.getString(R.string.g_none),
            a.getString(R.string.g_popup_choose),
            a.getString(R.string.g_app),
            a.getString(R.string.g_shortcut)
        )
        AlertDialog.Builder(a)
            .setTitle(title)
            .setItems(opts) { _, which ->
                when (which) {
                    0 -> onResult("")
                    1 -> Pages.chooseTarget(a, a.getString(R.string.g_popup_choose)) { onResult("popup:$it") }
                    2 -> pickApp(a, onResult)
                    3 -> {
                        val l = Shortcuts.all
                        AlertDialog.Builder(a)
                            .setTitle(a.getString(R.string.g_shortcut))
                            .setItems(l.map { it.label }.toTypedArray()) { _, i -> onResult("act:" + l[i].action) }
                            .show()
                    }
                }
            }
            .show()
    }

    private fun pickApp(a: Activity, onResult: (String) -> Unit) {
        val pm = a.packageManager
        val apps = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        ).map { Pair(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
        AlertDialog.Builder(a)
            .setTitle(a.getString(R.string.g_app))
            .setItems(apps.map { it.first }.toTypedArray()) { _, i -> onResult("app:" + apps[i].second) }
            .show()
    }

    // ---------- التقاط الإيماءات على View ----------

    /**
     * يربط الإيماءات بالـ View. السحب العمودي يُحسب عند رفع الإصبع إذا تجاوز ~36dp
     * وكان أكبر من الأفقي. النقر المزدوج لا يؤخّر النقر العادي إلا إذا عُيّن له إجراء.
     */
    fun attach(v: View, h: Handlers) {
        val ctx = v.context
        val slop = ctx.dp(36)
        val det = GestureDetector(ctx, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onSingleTapUp(e: MotionEvent): Boolean {
                if (h.onDouble == null) { h.onTap(); return true }
                return false
            }
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (h.onDouble != null) { h.onTap(); return true }
                return false
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                h.onDouble?.invoke()
                return h.onDouble != null
            }
            override fun onLongPress(e: MotionEvent) {
                h.onLong?.invoke()
            }
        })
        if (h.onDouble == null) det.setOnDoubleTapListener(null)

        var x0 = 0f
        var y0 = 0f
        v.setOnTouchListener { view, e ->
            if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                x0 = e.x
                y0 = e.y
                // لا تدع ScrollView يسرق السحب العمودي إذا كان لهذه الأيقونة إيماءة عمودية
                if (h.onUp != null || h.onDown != null) view.parent?.requestDisallowInterceptTouchEvent(true)
            }
            var handled = false
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                val dy = e.y - y0
                val dx = e.x - x0
                if (abs(dy) > slop && abs(dy) > abs(dx) * 1.2f) {
                    val action = if (dy < 0) h.onUp else h.onDown
                    if (action != null) {
                        // نلغي النقر الذي كان سيُحسب
                        val c = MotionEvent.obtain(e)
                        c.action = MotionEvent.ACTION_CANCEL
                        det.onTouchEvent(c)
                        c.recycle()
                        action()
                        handled = true
                    }
                }
            }
            if (!handled) det.onTouchEvent(e)
            true
        }
    }
}
