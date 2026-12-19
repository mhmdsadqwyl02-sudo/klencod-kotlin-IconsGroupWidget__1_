package com.iconsgroup.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView

/**
 * النافذة المنبثقة للمجلد (ويدجت المجلد، أو مجلد داخل شبكة الأيقونات).
 * EXTRA_INDEX = -1: كل عناصر الويدجت. غير ذلك: محتوى المجلد رقم index.
 *  - ضغطة قصيرة: تشغيل. ضغطة مطولة: تعديل (إعادة تسمية/إزالة). «+»: إضافة تطبيقات للمجلد.
 */
class FolderPopupActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val idx = intent.getIntExtra(EXTRA_INDEX, -1)
        val data = Store.load(this, id)

        val folder = data.items.getOrNull(idx)?.takeIf { it.isFolder }
        val items = folder?.children?.map { Item(pkg = it) } ?: data.flat()

        val panel = FolderPanel.build(
            this, items, data.settings.popup,
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            onLaunch = { launchItem(it); finish() },
            onAdd = {
                startActivity(
                    Intent(this, PickAppsActivity::class.java)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        .putExtra(PickAppsActivity.EXTRA_FOLDER_INDEX, idx)
                )
                finish()
            },
            onLong = { item ->
                startActivity(EditItemActivity.intent(this, id, item))
                finish()
            },
            // الإيماءات: «popup» تفتح منبثقاً آخر فوق الحالي (تكديس)، وغيرها يشغّل ثم يغلق
            onGesture = { spec ->
                Gestures.run(this, spec, id)
                if (!Gestures.isPopup(spec)) finish()
            },
            // ضغطة مطولة على الويدجت المنبثق = إعدادات الويدجت (كما في الفيديو)
            onPanelLong = {
                startActivity(
                    Intent(this, ConfigActivity::class.java)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                )
                finish()
            }
        )

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER_HORIZONTAL
        box.addView(panel)

        val gear = TextView(this)
        gear.text = "⚙  " + getString(R.string.options)
        gear.setTextColor(Color.WHITE)
        gear.textSize = 13f
        gear.background = roundRect(0xCC111111.toInt(), dp(20))
        gear.setPadding(dp(16), dp(8), dp(16), dp(8))
        gear.setOnClickListener {
            startActivity(
                Intent(this, ConfigActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            )
            finish()
        }
        val glp = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)
        glp.topMargin = dp(10)
        box.addView(gear, glp)

        setContentView(box)
        window.setLayout(WRAP_CONTENT, WRAP_CONTENT)
        window.setGravity(Gravity.CENTER)
        setFinishOnTouchOutside(true)
    }

    companion object {
        const val EXTRA_INDEX = "folder_index"
    }
}
