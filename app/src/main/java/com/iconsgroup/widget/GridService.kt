package com.iconsgroup.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService

class GridService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val id = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        )
        return Factory(applicationContext, id)
    }

    private class Factory(private val ctx: Context, private val id: Int) : RemoteViewsFactory {
        private var data = WidgetData()

        override fun onCreate() { data = Store.load(ctx, id) }
        override fun onDataSetChanged() { data = Store.load(ctx, id) }
        override fun onDestroy() {}

        /** العناصر + مربع «+» الاختياري في النهاية. */
        override fun getCount(): Int = data.items.size + if (data.settings.showAdd) 1 else 0
        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount(): Int = 1
        override fun getItemId(position: Int): Long = position.toLong()
        override fun hasStableIds(): Boolean = true

        private fun scaled(bmp: Bitmap?, box: Int, scale: Int): Bitmap? {
            // أقدم من Android 12: التصغير فقط عبر رسم الأيقونة داخل صندوق ثابت
            if (bmp == null || scale >= 100 || Build.VERSION.SDK_INT >= 31) return bmp
            val out = Bitmap.createBitmap(box, box, Bitmap.Config.ARGB_8888)
            val w = (box * scale / 100f).toInt().coerceAtLeast(8)
            val off = (box - w) / 2f
            Canvas(out).drawBitmap(Bitmap.createScaledBitmap(bmp, w, w, true), off, off, null)
            return out
        }

        override fun getViewAt(position: Int): RemoteViews {
            val s = data.settings
            val rv = RemoteViews(ctx.packageName, R.layout.widget_item)
            val isAddTile = position >= data.items.size
            val item = data.items.getOrNull(position)

            val sizeDp = 56f * s.scale / 100f
            val box = minOf(ctx.dp(56), 160)
            val raw = if (isAddTile) Renderer.addBitmap(box, 0xFFFFFFFF.toInt())
            else Renderer.itemBitmap(ctx, item!!, box)

            if (Build.VERSION.SDK_INT >= 31) {
                rv.setViewLayoutWidth(R.id.icon, sizeDp, TypedValue.COMPLEX_UNIT_DIP)
                rv.setViewLayoutHeight(R.id.icon, sizeDp, TypedValue.COMPLEX_UNIT_DIP)
            }
            scaled(raw, box, s.scale)?.let { rv.setImageViewBitmap(R.id.icon, it) }

            val sp = ctx.dp(s.spacing.coerceIn(0, 24)) / 2
            rv.setViewPadding(R.id.item, sp, sp, sp, sp)

            if (s.labels) {
                rv.setViewVisibility(R.id.label, View.VISIBLE)
                rv.setTextViewText(
                    R.id.label,
                    if (isAddTile) ctx.getString(R.string.add_app) else ctx.itemLabel(item!!)
                )
            } else {
                rv.setViewVisibility(R.id.label, View.GONE)
            }

            val fill = Intent().apply {
                when {
                    isAddTile -> putExtra(ClickActivity.EXTRA_ADD, true)
                    item!!.isFolder -> putExtra(ClickActivity.EXTRA_FOLDER, position)
                    item.isShortcut -> putExtra(ClickActivity.EXTRA_ACTION, item.action)
                    else -> putExtra(ClickActivity.EXTRA_PKG, item.pkg)
                }
            }
            rv.setOnClickFillInIntent(R.id.item, fill)
            return rv
        }
    }
}
