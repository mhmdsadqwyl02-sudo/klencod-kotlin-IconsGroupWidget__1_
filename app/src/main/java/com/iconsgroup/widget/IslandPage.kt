package com.iconsgroup.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.Toast

/** صفحة Island: الأذونات، التفعيل، نمط الكبسولة، نمط المجلد (كما في الصورة). */
object IslandPage {

    fun build(a: Activity): View {
        val cfg = Store.loadIsland(a)
        val fd = Store.load(a, ISLAND_ID)

        fun saveIsland() {
            Store.saveIsland(a, cfg)
            IslandService.instance?.refresh()
        }
        fun saveFolder() {
            Store.save(a, ISLAND_ID, fd)
            IslandService.instance?.refresh()
        }

        // زر «معاينة» في الأعلى
        val preview = Rows.tv(a, a.getString(R.string.preview), 14f, C.sub)
        preview.setPadding(a.dp(12), a.dp(8), a.dp(12), a.dp(8))
        preview.setOnClickListener {
            val svc = IslandService.instance
            if (svc == null) {
                Toast.makeText(a, a.getString(R.string.enable_accessibility_first), Toast.LENGTH_LONG).show()
            } else {
                svc.showPanel()
            }
        }
        val (sv, box) = Pages.scaffold(a, "Island Folder", listOf(preview))

        // ---- الأذونات ----
        box.addView(Rows.section(a, a.getString(R.string.permissions)))
        val perms = Rows.group(a)
        val accOn = IslandService.isEnabled(a)
        perms.addView(Rows.toggle(
            a, a.getString(R.string.accessibility_permission),
            a.getString(if (accOn) R.string.accessibility_on else R.string.accessibility_off),
            "♿", accOn, danger = !accOn
        ) {
            a.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        val batOn = Pages.ignoringBattery(a)
        perms.addView(Rows.toggle(
            a, a.getString(R.string.battery_whitelist), a.getString(R.string.battery_whitelist_sub),
            "🔋", batOn
        ) {
            if (!batOn) Pages.requestBattery(a)
        })
        Pages.addGroup(box, perms)

        // ---- التفعيل ----
        val main = Rows.group(a)
        main.addView(Rows.toggle(
            a, a.getString(R.string.enable_island), a.getString(R.string.enable_island_sub),
            "▭", cfg.enabled
        ) { cfg.enabled = it; saveIsland() })
        main.addView(Rows.toggle(
            a, a.getString(R.string.vibrate_on_touch), a.getString(R.string.vibrate_on_touch_sub),
            "◉", cfg.vibrate
        ) { cfg.vibrate = it; saveIsland() })
        val mlp = LinearLayout.LayoutParams(android.view.ViewGroup.LayoutParams.MATCH_PARENT, WRAP_CONTENT)
        mlp.topMargin = a.dp(16)
        box.addView(main, mlp)

        // ---- نمط Island ----
        val st = cfg.style
        box.addView(Rows.section(a, a.getString(R.string.island_style)))
        val g1 = Rows.group(a)
        g1.addView(Rows.color(a, a.getString(R.string.island_color), "◐", st.color) { st.color = it; saveIsland() })
        g1.addView(Rows.slider(a, a.getString(R.string.island_width), "▭", 30, 300, st.width, { "${it}dp" }) { st.width = it; saveIsland() })
        g1.addView(Rows.slider(a, a.getString(R.string.island_height), "↕", 8, 100, st.height, { "${it}dp" }) { st.height = it; saveIsland() })
        g1.addView(Rows.slider(a, a.getString(R.string.corner_radius), "◜", 0, 60, st.radius, { "${it}dp" }) { st.radius = it; saveIsland() })
        g1.addView(Rows.slider(a, a.getString(R.string.horizontal_offset), "⇄", -200, 200, st.offX, { "${it}dp" }) { st.offX = it; saveIsland() })
        g1.addView(Rows.slider(a, a.getString(R.string.vertical_offset), "⇅", -20, 200, st.offY, { "${it}dp" }) { st.offY = it; saveIsland() })
        Pages.addGroup(box, g1)

        // ---- إيماءات Island (الكبسولة نفسها) ----
        box.addView(Rows.section(a, a.getString(R.string.island_gestures)))
        val gg = Rows.group(a)
        gg.addView(Rows.info(a, a.getString(R.string.g_swipe_down), Gestures.label(a, cfg.gDown), "↓") {
            Gestures.pick(a, a.getString(R.string.g_swipe_down)) { cfg.gDown = it; saveIsland(); a.recreate() }
        })
        gg.addView(Rows.info(a, a.getString(R.string.g_swipe_up), Gestures.label(a, cfg.gUp), "↑") {
            Gestures.pick(a, a.getString(R.string.g_swipe_up)) { cfg.gUp = it; saveIsland(); a.recreate() }
        })
        gg.addView(Rows.info(a, a.getString(R.string.g_double), Gestures.label(a, cfg.gDouble), "◎") {
            Gestures.pick(a, a.getString(R.string.g_double)) { cfg.gDouble = it; saveIsland(); a.recreate() }
        })
        gg.addView(Rows.info(a, a.getString(R.string.island_gestures_note), null, "ℹ") { })
        Pages.addGroup(box, gg)

        // ---- نمط المجلد ----
        box.addView(Rows.section(a, a.getString(R.string.folder_style)))
        val g2 = Rows.group(a)
        val count = fd.items.size
        g2.addView(Rows.info(
            a, a.getString(R.string.folder_items),
            a.getString(R.string.folder_items_sub, count), "▦"
        ) {
            a.startActivity(
                Intent(a, ConfigActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, ISLAND_ID)
            )
        })
        Rows.popupEditor(a, fd.settings.popup, true) { saveFolder() }.forEach { g2.addView(it) }
        Pages.addGroup(box, g2)

        return sv
    }
}
