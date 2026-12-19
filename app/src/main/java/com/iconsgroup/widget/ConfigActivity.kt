package com.iconsgroup.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

/**
 * شاشة إعدادات الويدجت — تُفتح عند إضافة الويدجت، وعند الضغط المطول ثم «إعدادات الويدجت».
 * الشاشات: القائمة الرئيسية ← خيارات / تحريك متقدم / ترتيب وحذف / إضافة تطبيق.
 */
class ConfigActivity : Activity() {

    private enum class Screen { MENU, OPTIONS, MOVE, ORDER, POPUP }

    private var id = AppWidgetManager.INVALID_APPWIDGET_ID
    private var data = WidgetData()
    private lateinit var card: LinearLayout
    private var screen = Screen.MENU
    private val handler = Handler(Looper.getMainLooper())

    private val white = Color.WHITE
    private val grey = 0xFFA8A8A8.toInt()
    private val red = 0xFFFF5A52.toInt()
    private val panel = 0xFF1E1E1E.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        id = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        // مهم: النتيجة OK حتى لا يُلغى الويدجت إذا خرج المستخدم بزر الرجوع
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))

        card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundRect(0xE6111111.toInt(), dp(24))
            setPadding(dp(18), dp(14), dp(18), dp(14))
        }
        // نافذة سفلية بلا تعتيم وبارتفاع محدود: يبقى الويدجت ظاهراً فوقها أثناء التعديل
        val maxH = (resources.displayMetrics.heightPixels * 0.5f).toInt()
        setContentView(MaxHeightScrollView(this, maxH).apply { addView(card, MATCH_PARENT, WRAP_CONTENT) })
        window.setLayout((resources.displayMetrics.widthPixels * 0.94f).toInt(), WRAP_CONTENT)
        window.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
        window.setDimAmount(0f)
        if (intent?.getStringExtra(EXTRA_SCREEN) == "popup") screen = Screen.POPUP

        // أول تحديث للويدجت (لا يُرسل النظام onUpdate قبل انتهاء شاشة الإعداد)
        Renderer.refresh(this, id)
    }

    override fun onResume() {
        super.onResume()
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        data = Store.load(this, id) // قد تكون تغيّرت بعد العودة من شاشة اختيار التطبيقات
        render()
    }

    override fun onBackPressed() {
        if (screen != Screen.MENU) { screen = Screen.MENU; render() } else super.onBackPressed()
    }

    private fun save() {
        Store.save(this, id, data)
        Renderer.refresh(this, id)
    }

    private fun render() {
        card.removeAllViews()
        when (screen) {
            Screen.MENU -> showMenu()
            Screen.OPTIONS -> showOptions()
            Screen.MOVE -> showMove()
            Screen.ORDER -> showOrder()
            Screen.POPUP -> showPopupSettings()
        }
    }

    /** إعدادات النافذة المنبثقة (نفس محرّر نمط المجلد المستخدم في صفحة Island). */
    private fun showPopupSettings() {
        header(getString(R.string.popup_settings))
        val g = Rows.group(this)
        Rows.popupEditor(this, data.settings.popup, id == ISLAND_ID) { save() }.forEach { g.addView(it) }
        card.addView(g)
    }

    companion object {
        const val EXTRA_SCREEN = "screen"
    }

    // ================= القائمة الرئيسية =================

    private fun showMenu() {
        card.addView(text(getString(R.string.menu_title), 14f, grey).apply { setPadding(0, 0, 0, dp(6)) })
        card.addView(menuRow("＋", getString(R.string.add_app)) {
            startActivity(
                Intent(this, PickAppsActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            )
        })
        // خيارات الحجم والتحريك خاصة بالويدجت على الشاشة الرئيسية (ليست لـ Island)
        if (id != ISLAND_ID) {
            card.addView(menuRow("☰", getString(R.string.options)) { go(Screen.OPTIONS) })
            card.addView(menuRow("✥", getString(R.string.adv_move)) { go(Screen.MOVE) })
        }
        card.addView(menuRow("▦", getString(R.string.popup_settings)) { go(Screen.POPUP) })
        card.addView(menuRow("⇅", getString(R.string.order)) { go(Screen.ORDER) })
        card.addView(menuRow("⌫", getString(R.string.clear_all), red) {
            data.items.clear(); save(); render()
        })
        card.addView(menuRow("✓", getString(R.string.done)) { finish() })
    }

    private fun go(s: Screen) { screen = s; render() }

    private fun menuRow(sym: String, label: String, color: Int = white, onClick: () -> Unit): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            setOnClickListener { onClick() }
        }
        row.addView(text(label, 16f, color), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(text(sym, 20f, color))
        return row
    }

    // ================= خيارات =================

    private fun showOptions() {
        header(getString(R.string.options))
        val s = data.settings
        card.addView(slider(getString(R.string.size), 50, 200, s.scale, { "$it%" }) { s.scale = it; save() })
        card.addView(slider(getString(R.string.columns), 1, 8, s.columns, { "$it" }) { s.columns = it; save() })
        card.addView(slider(getString(R.string.spacing), 0, 24, s.spacing, { "$it" }) { s.spacing = it; save() })
        card.addView(slider(getString(R.string.bg_opacity), 0, 100, s.bgAlpha, { "$it%" }) { s.bgAlpha = it; save() })

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(4))
        }
        row.addView(text(getString(R.string.show_labels), 15f, white), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(Switch(this).apply {
            isChecked = s.labels
            setOnCheckedChangeListener { _, checked -> s.labels = checked; save() }
        })
        card.addView(row)

        // مربع «+» في آخر الشبكة للتحكم بالمجلد (إضافة تطبيقات بسرعة)
        val addRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(4))
        }
        addRow.addView(text(getString(R.string.show_add_button), 15f, white), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        addRow.addView(Switch(this).apply {
            isChecked = s.showAdd
            setOnCheckedChangeListener { _, checked -> s.showAdd = checked; save() }
        })
        card.addView(addRow)
    }

    private fun slider(
        title: String, min: Int, max: Int, value: Int,
        fmt: (Int) -> String, onChange: (Int) -> Unit
    ): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(2))
        }
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val valueView = text(fmt(value), 14f, grey)
        top.addView(text(title, 15f, white), LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        top.addView(valueView)
        box.addView(top)
        box.addView(SeekBar(this).apply {
            this.max = max - min
            progress = value.coerceIn(min, max) - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar, p: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    valueView.text = fmt(p + min)
                    onChange(p + min)
                }
                override fun onStartTrackingTouch(sb: SeekBar) {}
                override fun onStopTrackingTouch(sb: SeekBar) {}
            })
        })
        return box
    }

    // ================= تحريك متقدم (X / Y) =================

    private fun showMove() {
        header(getString(R.string.adv_move))
        val s = data.settings

        // المحور X
        card.addView(axisPanel(
            axis = "X", value = { s.offX },
            decIcon = "←", incIcon = "→",
            dec = { s.offX = (s.offX - 1).coerceAtLeast(0) },
            inc = { s.offX = (s.offX + 1).coerceAtMost(300) },
            sideText = { getString(if (s.rightSide) R.string.right else R.string.left) },
            toggleSide = { s.rightSide = !s.rightSide }
        ))
        // المحور Y
        card.addView(axisPanel(
            axis = "Y", value = { s.offY },
            decIcon = "↑", incIcon = "↓",
            dec = { s.offY = (s.offY - 1).coerceAtLeast(0) },
            inc = { s.offY = (s.offY + 1).coerceAtMost(300) },
            sideText = { getString(if (s.bottomSide) R.string.bottom else R.string.top) },
            toggleSide = { s.bottomSide = !s.bottomSide }
        ))
    }

    private fun axisPanel(
        axis: String, value: () -> Int, decIcon: String, incIcon: String,
        dec: () -> Unit, inc: () -> Unit,
        sideText: () -> String, toggleSide: () -> Unit
    ): View {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(6))
        }
        val valueView = text("$axis ${value()}", 14f, grey).apply { gravity = Gravity.CENTER }
        box.addView(valueView, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        val arrows = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(8), 0, dp(8))
        }
        fun arrow(icon: String, step: () -> Unit): View = text(icon, 22f, white).apply {
            gravity = Gravity.CENTER
            background = roundRect(panel, dp(12))
            setPadding(0, dp(12), 0, dp(12))
            repeatOnHold(this) {
                step(); save(); valueView.text = "$axis ${value()}"
            }
        }
        val lp = { LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { setMargins(dp(4), 0, dp(4), 0) } }
        arrows.addView(arrow(decIcon, dec), lp())
        arrows.addView(arrow(incIcon, inc), lp())
        box.addView(arrows)

        box.addView(text(getString(R.string.side_direction), 13f, grey).apply { setPadding(0, dp(4), 0, dp(4)) })
        val sideBtn = text(sideText(), 15f, white).apply {
            gravity = Gravity.CENTER
            background = roundRect(panel, dp(12))
            setPadding(0, dp(12), 0, dp(12))
        }
        sideBtn.setOnClickListener {
            toggleSide(); save(); sideBtn.text = sideText()
        }
        box.addView(sideBtn, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        return box
    }

    /** ضغطة واحدة تنفّذ مرة، والضغط المستمر يكرّر بسرعة (للتحريك الدقيق). */
    private fun repeatOnHold(v: View, action: () -> Unit) {
        var running = false
        val tick = object : Runnable {
            override fun run() {
                if (!running) return
                action()
                handler.postDelayed(this, 60)
            }
        }
        v.setOnTouchListener { view, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    running = true
                    action()
                    handler.postDelayed(tick, 350)
                    view.isPressed = true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    running = false
                    handler.removeCallbacks(tick)
                    view.isPressed = false
                }
            }
            true
        }
    }

    // ================= ترتيب وحذف =================

    private fun showOrder() {
        header(getString(R.string.order))
        if (data.items.isEmpty()) {
            card.addView(text(getString(R.string.empty_hint), 14f, grey).apply { setPadding(0, dp(16), 0, dp(16)) })
            return
        }
        data.items.forEachIndexed { i, item ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(6), 0, dp(6))
            }
            row.addView(ImageView(this).apply {
                setImageBitmap(Renderer.itemBitmap(this@ConfigActivity, item, dp(36)))
            }, LinearLayout.LayoutParams(dp(36), dp(36)))
            val label = if (item.isFolder) "📁 ${item.folderName}" else itemLabel(item)
            row.addView(text(label, 15f, white).apply { setPadding(dp(10), 0, dp(10), 0); maxLines = 1 },
                LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            // ضغطة مطولة على الصف (أو ✎) = قائمة التعديل: إعادة تسمية / إزالة، كما في الفيديو
            if (!item.isFolder) {
                row.setOnLongClickListener { startActivity(EditItemActivity.intent(this, id, item)); true }
                row.addView(smallBtn("✎", white) { startActivity(EditItemActivity.intent(this, id, item)) })
            }
            row.addView(smallBtn("▲", white) { move(i, -1) })
            row.addView(smallBtn("▼", white) { move(i, +1) })
            row.addView(smallBtn("✕", red) { data.items.removeAt(i); save(); render() })
            card.addView(row)
        }
    }

    private fun move(i: Int, d: Int) {
        val j = i + d
        if (j !in data.items.indices) return
        val it = data.items.removeAt(i)
        data.items.add(j, it)
        save(); render()
    }

    private fun smallBtn(sym: String, color: Int, onClick: () -> Unit): View =
        text(sym, 18f, color).apply {
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { onClick() }
        }

    // ================= أدوات مشتركة =================

    private fun header(title: String) {
        val rtl = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(6))
        }
        row.addView(text(title, 18f, white).apply { setTypeface(typeface, Typeface.BOLD) },
            LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        row.addView(text(if (rtl) "→" else "←", 22f, white).apply {
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener { go(Screen.MENU) }
        })
        card.addView(row)
    }

    private fun text(s: String, size: Float, color: Int) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(color)
    }
}
