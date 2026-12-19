package com.iconsgroup.widget

import android.content.Context
import android.graphics.Color
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * لوحة المجلد (Island + النافذة المنبثقة لويدجت المجلد).
 * صفحات رأسية أو أفقية (أو مكدّسة)، صفوف/أعمدة/حجم أيقونة/تباعد من [PopupStyle].
 *  - onLaunch: ضغطة قصيرة على عنصر.
 *  - onLong: ضغطة مطولة على أيقونة (إعادة تسمية/إزالة/إيماءات).
 *  - onGesture: إيماءات الأيقونة (سحب لأعلى/لأسفل/نقر مزدوج) — يستلم نص الإجراء.
 *  - onPanelLong: ضغطة مطولة على خلفية اللوحة = فتح إعدادات الويدجت (كما في الفيديو).
 *  - onAdd: مربع «+» لإضافة تطبيقات.
 */
object FolderPanel {

    private fun tint(c: Int): Int {
        val target = if (luminance(c) < 0.5) 255 else 0
        fun mix(a: Int) = (a + (target - a) * 0.10f).toInt()
        return Color.argb(Color.alpha(c), mix(Color.red(c)), mix(Color.green(c)), mix(Color.blue(c)))
    }

    fun build(
        ctx: Context,
        items: List<Item>,
        style: PopupStyle,
        maxWidthPx: Int,
        onLaunch: (Item) -> Unit,
        onAdd: (() -> Unit)?,
        onLong: ((Item) -> Unit)?,
        onGesture: ((String) -> Unit)? = null,
        onPanelLong: (() -> Unit)? = null
    ): View {
        val width = minOf(ctx.dp(style.width), maxWidthPx)
        val height = ctx.dp(style.height)
        val pad = style.padding().map { ctx.dp(it) }
        val contentW = (width - pad[0] - pad[2]).coerceAtLeast(ctx.dp(40))
        val contentH = (height - pad[1] - pad[3]).coerceAtLeast(ctx.dp(40))
        val cols = style.cols.coerceIn(1, 8)
        val rows = style.rows.coerceIn(1, 8)
        val cellW = contentW / cols
        val cellH = contentH / rows
        val nameH = if (style.showNames) ctx.dp(16) else 0
        val icon = ((minOf(cellW, cellH - nameH) * style.iconPct.coerceIn(10, 100)) / 100)
            .coerceAtLeast(ctx.dp(16))
        val textColor = if (luminance(style.bgColor) > 0.6) 0xFF111111.toInt() else Color.WHITE

        val cells = ArrayList<Item?>(items)
        if (style.showAdd && onAdd != null) cells.add(null) // null = زر «+»

        /** يحوّل نص الإجراء إلى دالة، أو null إذا لا يوجد إجراء. */
        fun act(spec: String): (() -> Unit)? =
            if (spec.isEmpty() || onGesture == null) null else ({ onGesture(spec) })

        fun cell(item: Item?): View {
            val v = LinearLayout(ctx)
            v.orientation = LinearLayout.VERTICAL
            v.gravity = Gravity.CENTER
            v.layoutParams = LinearLayout.LayoutParams(cellW, cellH)
            val bmp = if (item == null) Renderer.addBitmap(icon, textColor)
            else Renderer.itemBitmap(ctx, item, icon)
            val img = ImageView(ctx)
            img.setImageBitmap(bmp)
            v.addView(img, LinearLayout.LayoutParams(icon, icon))
            if (style.showNames) {
                val t = TextView(ctx)
                t.text = if (item == null) ctx.getString(R.string.add_app) else ctx.itemLabel(item)
                t.setTextColor(textColor)
                t.textSize = 10f
                t.maxLines = 1
                t.ellipsize = TextUtils.TruncateAt.END
                t.gravity = Gravity.CENTER
                v.addView(t, LinearLayout.LayoutParams(cellW, WRAP_CONTENT))
            }
            if (item == null) {
                v.setOnClickListener { onAdd?.invoke() }
            } else {
                Gestures.attach(
                    v,
                    Handlers(
                        onTap = { onLaunch(item) },
                        onDouble = act(item.gDouble),
                        onUp = act(item.gUp),
                        onDown = act(item.gDown),
                        onLong = onLong?.let { f -> { f(item) } }
                    )
                )
            }
            return v
        }

        fun page(chunk: List<Item?>): View {
            val p = LinearLayout(ctx)
            p.orientation = LinearLayout.VERTICAL
            if (onPanelLong != null) p.setOnLongClickListener { onPanelLong(); true }
            chunk.chunked(cols).forEach { rowItems ->
                val r = LinearLayout(ctx)
                r.orientation = LinearLayout.HORIZONTAL
                if (onPanelLong != null) r.setOnLongClickListener { onPanelLong(); true }
                rowItems.forEach { r.addView(cell(it)) }
                p.addView(r, LinearLayout.LayoutParams(contentW, cellH))
            }
            if (!style.stacked) return p
            // عرض مكدّس: كل صفحة بطاقة بلون أفتح قليلاً فوق الخلفية
            val card = FrameLayout(ctx)
            val inner = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            inner.setMargins(ctx.dp(2), ctx.dp(2), ctx.dp(2), ctx.dp(2))
            p.background = roundRect(tint(style.bgColor), ctx.dp((style.radius * 0.6f).toInt()))
            card.addView(p, inner)
            return card
        }

        val pages = cells.chunked(rows * cols).ifEmpty { listOf(emptyList<Item?>()) }

        val root = FrameLayout(ctx)
        root.layoutDirection = View.LAYOUT_DIRECTION_LTR // يثبّت اتجاه التمرير بين الصفحات
        root.background = roundRect(style.bgColor, ctx.dp(style.radius))
        root.clipToOutline = true
        root.layoutParams = ViewGroup.LayoutParams(width, height)
        if (onPanelLong != null) root.setOnLongClickListener { onPanelLong(); true }

        val lp = FrameLayout.LayoutParams(contentW, contentH)
        lp.setMargins(pad[0], pad[1], pad[2], pad[3])

        if (style.vertical) {
            val col = LinearLayout(ctx)
            col.orientation = LinearLayout.VERTICAL
            pages.forEach { col.addView(page(it), LinearLayout.LayoutParams(contentW, contentH)) }
            val sv = ScrollView(ctx)
            sv.isVerticalScrollBarEnabled = false
            sv.overScrollMode = View.OVER_SCROLL_NEVER
            sv.addView(col)
            sv.setOnTouchListener { v, e ->
                if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) {
                    v.postDelayed({
                        val p = ((sv.scrollY + contentH / 2) / contentH).coerceIn(0, pages.size - 1)
                        sv.smoothScrollTo(0, p * contentH)
                    }, 120)
                }
                false
            }
            root.addView(sv, lp)
        } else {
            val row = LinearLayout(ctx)
            row.orientation = LinearLayout.HORIZONTAL
            pages.forEach { row.addView(page(it), LinearLayout.LayoutParams(contentW, contentH)) }
            val hv = HorizontalScrollView(ctx)
            hv.isHorizontalScrollBarEnabled = false
            hv.overScrollMode = View.OVER_SCROLL_NEVER
            hv.addView(row)
            hv.setOnTouchListener { v, e ->
                if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) {
                    v.postDelayed({
                        val p = ((hv.scrollX + contentW / 2) / contentW).coerceIn(0, pages.size - 1)
                        hv.smoothScrollTo(p * contentW, 0)
                    }, 120)
                }
                false
            }
            root.addView(hv, lp)
        }
        return root
    }
}
