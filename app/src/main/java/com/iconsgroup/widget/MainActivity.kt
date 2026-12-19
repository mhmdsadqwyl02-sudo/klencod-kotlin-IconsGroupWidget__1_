package com.iconsgroup.widget

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/**
 * واجهة التطبيق: شريط سفلي بخمس صفحات (الأدوات، قالب، الاختصارات، Island، الإعدادات).
 */
class MainActivity : Activity() {

    private var tab = 0
    private lateinit var content: FrameLayout
    private val tabViews = ArrayList<Pair<TextView, TextView>>() // (pill, label)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tab = savedInstanceState?.getInt("tab") ?: 0
        window.statusBarColor = C.bg
        window.navigationBarColor = C.bg

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(C.bg)

        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        root.addView(buildNav(), LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        setContentView(root)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", tab)
    }

    /** نعيد بناء الصفحة عند كل عودة (حالة الأذونات وقائمة الويدجتات تتغير). */
    override fun onResume() {
        super.onResume()
        show(tab)
    }

    private fun buildNav(): View {
        val nav = LinearLayout(this)
        nav.orientation = LinearLayout.HORIZONTAL
        nav.setBackgroundColor(0xFF211F26.toInt())
        nav.setPadding(dp(4), dp(10), dp(4), dp(10))

        val tabs = listOf(
            Pair("⊞", R.string.tab_tools),
            Pair("◎", R.string.tab_templates),
            Pair("⚡", R.string.tab_shortcuts),
            Pair("▭", R.string.tab_island),
            Pair("⚙", R.string.tab_settings)
        )
        tabs.forEachIndexed { i, (glyph, label) ->
            val item = LinearLayout(this)
            item.orientation = LinearLayout.VERTICAL
            item.gravity = Gravity.CENTER_HORIZONTAL

            val pill = TextView(this)
            pill.text = glyph
            pill.textSize = 22f
            pill.gravity = Gravity.CENTER
            pill.setTextColor(Color.WHITE)
            item.addView(pill, LinearLayout.LayoutParams(dp(60), dp(34)))

            val lb = TextView(this)
            lb.text = getString(label)
            lb.textSize = 12f
            lb.gravity = Gravity.CENTER
            lb.setPadding(0, dp(4), 0, 0)
            item.addView(lb)

            item.setOnClickListener { tab = i; show(i) }
            nav.addView(item, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            tabViews.add(Pair(pill, lb))
        }
        return nav
    }

    private fun show(i: Int) {
        tabViews.forEachIndexed { k, (pill, lb) ->
            val sel = k == i
            pill.background = if (sel) roundRect(C.pill, dp(17)) else null
            lb.setTextColor(if (sel) C.accent else C.text)
        }
        val page: View = when (i) {
            0 -> Pages.tools(this)
            1 -> Pages.templates(this)
            2 -> Pages.shortcuts(this)
            3 -> IslandPage.build(this)
            else -> Pages.settings(this)
        }
        content.removeAllViews()
        content.addView(page, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
    }
}