package com.iconsgroup.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

/** يبني RemoteViews للويدجتين (الشبكة والمجلد) ويحدّثهما، ويرسم الأيقونات. */
object Renderer {

    private val cache = HashMap<String, Bitmap>()

    // ---------- أيقونات ----------

    private fun toBitmap(d: Drawable, px: Int): Bitmap {
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        d.setBounds(0, 0, px, px)
        d.draw(c)
        return b
    }

    @Synchronized
    fun appBitmap(ctx: Context, pkg: String, px: Int): Bitmap? {
        val key = "$pkg@$px"
        cache[key]?.let { return it }
        return try {
            val bmp = toBitmap(ctx.packageManager.getApplicationIcon(pkg), px)
            if (cache.size > 150) cache.clear()
            cache[key] = bmp
            bmp
        } catch (e: Exception) {
            null
        }
    }

    /** أيقونة اختصار نظام: مربع ملوّن مدور + رمز. */
    fun shortcutBitmap(item: Item, px: Int): Bitmap {
        val def = Shortcuts.byAction(item.action)
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = def?.color ?: 0xFF546E7A.toInt() }
        c.drawRoundRect(RectF(0f, 0f, px.toFloat(), px.toFloat()), px * 0.3f, px * 0.3f, p)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = px * 0.5f
            textAlign = Paint.Align.CENTER
        }
        val fm = tp.fontMetrics
        c.drawText(def?.emoji ?: "★", px / 2f, px / 2f - (fm.ascent + fm.descent) / 2f, tp)
        return b
    }

    /** مربع «+» (زر إضافة تطبيقات). */
    fun addBitmap(px: Int, color: Int): Bitmap {
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = (color and 0x00FFFFFF) or 0x33000000 }
        c.drawRoundRect(RectF(0f, 0f, px.toFloat(), px.toFloat()), px * 0.3f, px * 0.3f, bg)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = px * 0.08f
            strokeCap = Paint.Cap.ROUND
        }
        val m = px * 0.3f
        c.drawLine(px / 2f, m, px / 2f, px - m, line)
        c.drawLine(m, px / 2f, px - m, px / 2f, line)
        return b
    }

    private fun leafBitmap(ctx: Context, item: Item, px: Int): Bitmap? =
        if (item.isShortcut) shortcutBitmap(item, px) else appBitmap(ctx, item.pkg, px)

    /** أيقونة مجلد: خلفية شفافة مدورة + حتى 4 أيقونات مصغّرة. */
    fun folderBitmap(ctx: Context, items: List<Item>, px: Int): Bitmap {
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55FFFFFF }
        c.drawRoundRect(RectF(0f, 0f, px.toFloat(), px.toFloat()), px * 0.26f, px * 0.26f, p)
        val pad = px * 0.12f
        val cell = (px - pad * 2) / 2f
        val ic = cell * 0.86f
        items.take(4).forEachIndexed { i, item ->
            val bm = leafBitmap(ctx, item, ic.toInt().coerceAtLeast(8)) ?: return@forEachIndexed
            val x = pad + (i % 2) * cell + (cell - ic) / 2f
            val y = pad + (i / 2) * cell + (cell - ic) / 2f
            c.drawBitmap(bm, x, y, null)
        }
        return b
    }

    fun itemBitmap(ctx: Context, item: Item, px: Int): Bitmap? =
        if (item.isFolder) folderBitmap(ctx, item.children.map { Item(pkg = it) }, px)
        else leafBitmap(ctx, item, px)

    // ---------- التحديث ----------

    fun refresh(ctx: Context, id: Int) {
        if (id == ISLAND_ID) {
            IslandService.instance?.refresh()
            return
        }
        val mgr = AppWidgetManager.getInstance(ctx)
        val isFolder = mgr.getAppWidgetInfo(id)?.provider?.className
            ?.endsWith("FolderWidgetProvider") == true
        val data = Store.load(ctx, id)
        val rv = if (isFolder) buildFolder(ctx, id, data) else buildGrid(ctx, id, data)
        mgr.updateAppWidget(id, rv)
        if (!isFolder) mgr.notifyAppWidgetViewDataChanged(id, R.id.grid)
    }

    /** الخلفية + إزاحة الحاوية (X/Y واتجاه الجانب). */
    private fun applyBox(ctx: Context, rv: RemoteViews, s: Settings) {
        val base = ctx.dp(4)
        val x = ctx.dp(s.offX)
        val y = ctx.dp(s.offY)
        val left = base + if (!s.rightSide) x else 0
        val right = base + if (s.rightSide) x else 0
        val top = base + if (!s.bottomSide) y else 0
        val bottom = base + if (s.bottomSide) y else 0
        rv.setViewPadding(R.id.holder, left, top, right, bottom)
        rv.setInt(R.id.bg, "setImageAlpha", (s.bgAlpha.coerceIn(0, 100) * 255) / 100)
    }

    private fun buildGrid(ctx: Context, id: Int, data: WidgetData): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_grid)
        applyBox(ctx, rv, data.settings)
        rv.setInt(R.id.grid, "setNumColumns", data.settings.columns.coerceIn(1, 8))

        val svc = Intent(ctx, GridService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            this.data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
        }
        @Suppress("DEPRECATION")
        rv.setRemoteAdapter(R.id.grid, svc)
        rv.setEmptyView(R.id.grid, R.id.empty)

        val tpl = Intent(ctx, ClickActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            this.data = Uri.parse("iconsgroup://click/$id")
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
        rv.setPendingIntentTemplate(R.id.grid, PendingIntent.getActivity(ctx, id, tpl, flags))
        rv.setOnClickPendingIntent(R.id.empty, configIntent(ctx, id))
        return rv
    }

    private fun buildFolder(ctx: Context, id: Int, data: WidgetData): RemoteViews {
        val rv = RemoteViews(ctx.packageName, R.layout.widget_folder)
        val s = data.settings
        applyBox(ctx, rv, s)

        val flat = data.flat()
        rv.setImageViewBitmap(R.id.folderIcon, folderBitmap(ctx, flat, 192))
        if (Build.VERSION.SDK_INT >= 31) {
            val sizeDp = (72f * s.scale / 100f)
            rv.setViewLayoutWidth(R.id.folderIcon, sizeDp, TypedValue.COMPLEX_UNIT_DIP)
            rv.setViewLayoutHeight(R.id.folderIcon, sizeDp, TypedValue.COMPLEX_UNIT_DIP)
        }
        rv.setViewVisibility(R.id.folderLabel, if (s.labels) View.VISIBLE else View.GONE)

        // المجلد يفتح النافذة المنبثقة دائماً (وفيها زر «+» للإضافة والتحكم)
        val i = Intent(ctx, FolderPopupActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            putExtra(FolderPopupActivity.EXTRA_INDEX, -1)
            this.data = Uri.parse("iconsgroup://folder/$id")
        }
        rv.setOnClickPendingIntent(
            R.id.root,
            PendingIntent.getActivity(
                ctx, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        return rv
    }

    fun configIntent(ctx: Context, id: Int): PendingIntent {
        val i = Intent(ctx, ConfigActivity::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            data = Uri.parse("iconsgroup://config/$id")
        }
        return PendingIntent.getActivity(
            ctx, id + 100000, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
