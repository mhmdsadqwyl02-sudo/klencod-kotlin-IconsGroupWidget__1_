package com.iconsgroup.widget

import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

/** صفوف الإعدادات بنمط الصور (بطاقات داكنة، أيقونة في البداية، قيمة/مفتاح في النهاية). */
object Rows {

    fun tv(ctx: Context, s: CharSequence, size: Float, color: Int, bold: Boolean = false): TextView {
        val t = TextView(ctx)
        t.text = s
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
        return t
    }

    fun section(ctx: Context, title: String): TextView =
        tv(ctx, title, 14f, C.text, true).also { it.setPadding(ctx.dp(8), ctx.dp(22), ctx.dp(8), ctx.dp(8)) }

    fun group(ctx: Context): LinearLayout {
        val g = LinearLayout(ctx)
        g.orientation = LinearLayout.VERTICAL
        g.background = roundRect(C.card, ctx.dp(20))
        g.setPadding(0, ctx.dp(4), 0, ctx.dp(4))
        return g
    }

    fun row(
        ctx: Context, title: String, sub: String?, glyph: String?,
        trailing: View?, onClick: (() -> Unit)?, danger: Boolean = false
    ): LinearLayout {
        val r = LinearLayout(ctx)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        r.setPadding(ctx.dp(16), ctx.dp(12), ctx.dp(16), ctx.dp(12))
        if (danger) r.background = roundRect(C.danger, ctx.dp(20))
        if (onClick != null) {
            r.isClickable = true
            r.setOnClickListener { onClick() }
        }
        if (glyph != null) {
            val g = tv(ctx, glyph, 22f, C.sub)
            g.gravity = Gravity.CENTER
            r.addView(g, LinearLayout.LayoutParams(ctx.dp(40), WRAP_CONTENT))
        }
        val col = LinearLayout(ctx)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(ctx.dp(6), 0, ctx.dp(8), 0)
        col.addView(tv(ctx, title, 16f, C.text))
        if (sub != null) col.addView(tv(ctx, sub, 12f, C.sub))
        r.addView(col, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        if (trailing != null) r.addView(trailing)
        return r
    }

    fun info(ctx: Context, title: String, sub: String?, glyph: String?, onClick: () -> Unit): View =
        row(ctx, title, sub, glyph, null, onClick)

    fun toggle(
        ctx: Context, title: String, sub: String?, glyph: String?, checked: Boolean,
        danger: Boolean = false, onChange: (Boolean) -> Unit
    ): View {
        val sw = Switch(ctx)
        sw.isChecked = checked
        sw.setOnCheckedChangeListener { _, c -> onChange(c) }
        return row(ctx, title, sub, glyph, sw, { sw.toggle() }, danger)
    }

    private fun circleBtn(ctx: Context, sym: String, onClick: () -> Unit): View {
        val b = tv(ctx, sym, 16f, C.text)
        b.gravity = Gravity.CENTER
        b.background = roundRect(C.card2, ctx.dp(15))
        b.setOnClickListener { onClick() }
        val lp = LinearLayout.LayoutParams(ctx.dp(30), ctx.dp(30))
        lp.setMargins(ctx.dp(6), 0, 0, 0)
        b.layoutParams = lp
        return b
    }

    /** منزلق مع أزرار + و − (كما في الصور). */
    fun slider(
        ctx: Context, title: String, glyph: String?, min: Int, max: Int, value: Int,
        fmt: (Int) -> String, onChange: (Int) -> Unit
    ): View {
        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.VERTICAL
        val valueTv = tv(ctx, fmt(value.coerceIn(min, max)), 13f, C.sub)
        box.addView(row(ctx, title, null, glyph, valueTv, null))

        val ctl = LinearLayout(ctx)
        ctl.orientation = LinearLayout.HORIZONTAL
        ctl.gravity = Gravity.CENTER_VERTICAL
        ctl.setPadding(ctx.dp(56), 0, ctx.dp(16), ctx.dp(8))
        val sb = SeekBar(ctx)
        sb.max = max - min
        sb.progress = value.coerceIn(min, max) - min

        fun set(v: Int) {
            val nv = v.coerceIn(min, max)
            sb.progress = nv - min
            valueTv.text = fmt(nv)
            onChange(nv)
        }
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) {
                if (!fromUser) return
                valueTv.text = fmt(p + min)
                onChange(p + min)
            }
            override fun onStartTrackingTouch(s: SeekBar) {}
            override fun onStopTrackingTouch(s: SeekBar) {}
        })
        ctl.addView(sb, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        ctl.addView(circleBtn(ctx, "−") { set(sb.progress + min - 1) })
        ctl.addView(circleBtn(ctx, "+") { set(sb.progress + min + 1) })
        box.addView(ctl)
        return box
    }

    /** صف لون: نقطة اللون + الكود، والضغط يفتح نافذة لإدخال الكود أو اختيار لون جاهز. */
    fun color(ctx: Context, title: String, glyph: String?, value: Int, onChange: (Int) -> Unit): View {
        var cur = value
        val dot = View(ctx)
        val dotBg = GradientDrawable()
        dotBg.shape = GradientDrawable.OVAL
        dotBg.setColor(cur)
        dotBg.setStroke(ctx.dp(1), C.sub)
        dot.background = dotBg
        val hexTv = tv(ctx, hex(cur), 13f, C.sub)
        hexTv.setPadding(ctx.dp(8), 0, 0, 0)
        val trailing = LinearLayout(ctx)
        trailing.orientation = LinearLayout.HORIZONTAL
        trailing.gravity = Gravity.CENTER_VERTICAL
        trailing.addView(dot, LinearLayout.LayoutParams(ctx.dp(18), ctx.dp(18)))
        trailing.addView(hexTv)

        return row(ctx, title, null, glyph, trailing, {
            val content = LinearLayout(ctx)
            content.orientation = LinearLayout.VERTICAL
            content.setPadding(ctx.dp(20), ctx.dp(8), ctx.dp(20), 0)
            val et = EditText(ctx)
            et.setText(hex(cur))
            et.setSelectAllOnFocus(true)
            content.addView(et)
            val presets = intArrayOf(
                0xFF000000.toInt(), 0xFF0D0D0D.toInt(), 0xFF1C1B1F.toInt(), 0xFF2B2930.toInt(),
                0xFF5B4B9C.toInt(), 0xFF3D7BFF.toInt(), 0xFF00E5FF.toInt(), 0xFF25D366.toInt(),
                0xFFFFC107.toInt(), 0xFFFF5A52.toInt(), 0xFFD32F2F.toInt(), 0xFFFFFFFF.toInt(),
                0xCC1E1E2E.toInt(), 0x99000000.toInt()
            )
            val sw = LinearLayout(ctx)
            sw.orientation = LinearLayout.HORIZONTAL
            sw.setPadding(0, ctx.dp(12), 0, ctx.dp(4))
            presets.forEach { c ->
                val d = View(ctx)
                val bg = GradientDrawable()
                bg.shape = GradientDrawable.OVAL
                bg.setColor(c)
                bg.setStroke(ctx.dp(1), C.sub)
                d.background = bg
                d.setOnClickListener { et.setText(hex(c)) }
                val lp = LinearLayout.LayoutParams(ctx.dp(32), ctx.dp(32))
                lp.setMargins(0, 0, ctx.dp(8), 0)
                sw.addView(d, lp)
            }
            val hs = HorizontalScrollView(ctx)
            hs.addView(sw)
            content.addView(hs, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(content)
                .setPositiveButton(ctx.getString(R.string.ok)) { _, _ ->
                    parseHex(et.text.toString())?.let {
                        cur = it
                        dotBg.setColor(it)
                        hexTv.text = hex(it)
                        onChange(it)
                    }
                }
                .setNegativeButton(ctx.getString(R.string.cancel), null)
                .show()
        })
    }

    /** صف نصي (مثل التباعد «10,10,16,16»). */
    fun text(
        ctx: Context, title: String, hint: String, glyph: String?, value: String,
        onChange: (String) -> Unit
    ): View {
        val valueTv = tv(ctx, value, 12f, C.sub)
        val r = row(ctx, title, value, glyph, null, null)
        // الصف يعرض القيمة كسطر ثانٍ
        val sub = ((r.getChildAt(r.childCount - 1)) as LinearLayout).getChildAt(1) as TextView
        r.setOnClickListener {
            val et = EditText(ctx)
            et.setText(sub.text)
            et.hint = hint
            AlertDialog.Builder(ctx)
                .setTitle(title)
                .setView(et)
                .setPositiveButton(ctx.getString(R.string.ok)) { _, _ ->
                    val s = et.text.toString().trim()
                    sub.text = s
                    onChange(s)
                }
                .setNegativeButton(ctx.getString(R.string.cancel), null)
                .show()
        }
        valueTv.visibility = View.GONE
        return r
    }

    /** صف اختيار من قائمة. */
    fun choice(
        ctx: Context, title: String, glyph: String?, options: List<String>, selected: Int,
        onChange: (Int) -> Unit
    ): View {
        val r = row(ctx, title, options[selected], glyph, null, null)
        val sub = ((r.getChildAt(r.childCount - 1)) as LinearLayout).getChildAt(1) as TextView
        r.setOnClickListener {
            AlertDialog.Builder(ctx)
                .setTitle(title)
                .setItems(options.toTypedArray()) { _, which ->
                    sub.text = options[which]
                    onChange(which)
                }
                .show()
        }
        return r
    }

    /**
     * محرّر نمط المجلد/النافذة المنبثقة: يُستخدم في صفحة Island وفي إعدادات الويدجت المنبثق.
     * [island] = true يضيف خيار الإزاحة الرأسية عن الكبسولة.
     */
    fun popupEditor(ctx: Context, s: PopupStyle, island: Boolean, onChange: () -> Unit): List<View> {
        val v = ArrayList<View>()
        v += color(ctx, ctx.getString(R.string.folder_bg), "◐", s.bgColor) { s.bgColor = it; onChange() }
        v += toggle(ctx, ctx.getString(R.string.show_item_names), null, "▭", s.showNames) { s.showNames = it; onChange() }
        v += toggle(ctx, ctx.getString(R.string.show_add_button), ctx.getString(R.string.show_add_button_sub), "＋", s.showAdd) { s.showAdd = it; onChange() }
        v += toggle(ctx, ctx.getString(R.string.stacked_view), ctx.getString(R.string.stacked_view_sub), "▤", s.stacked) { s.stacked = it; onChange() }
        v += slider(ctx, ctx.getString(R.string.corner_radius), "◜", 0, 60, s.radius, { "${it}dp" }) { s.radius = it; onChange() }
        v += slider(ctx, ctx.getString(R.string.folder_width), "↔", 120, 400, s.width, { "${it}dp" }) { s.width = it; onChange() }
        v += slider(ctx, ctx.getString(R.string.folder_height), "↕", 60, 500, s.height, { "${it}dp" }) { s.height = it; onChange() }
        if (island) {
            v += slider(ctx, ctx.getString(R.string.vertical_offset), "⇳", 0, 200, s.offsetY, { "${it}dp" }) { s.offsetY = it; onChange() }
        }
        v += text(ctx, ctx.getString(R.string.folder_spacing), "10,10,16,16", "▦", s.pad) { s.pad = it; onChange() }
        v += choice(
            ctx, ctx.getString(R.string.scroll_mode), "⇅",
            listOf(ctx.getString(R.string.pages_vertical), ctx.getString(R.string.pages_horizontal)),
            if (s.vertical) 0 else 1
        ) { s.vertical = (it == 0); onChange() }
        v += slider(ctx, ctx.getString(R.string.folder_rows), "≡", 1, 8, s.rows, { "$it" }) { s.rows = it; onChange() }
        v += slider(ctx, ctx.getString(R.string.folder_cols), "⫼", 1, 8, s.cols, { "$it" }) { s.cols = it; onChange() }
        v += slider(ctx, ctx.getString(R.string.icon_size), "▣", 30, 100, s.iconPct, { "$it%" }) { s.iconPct = it; onChange() }
        return v
    }
}
