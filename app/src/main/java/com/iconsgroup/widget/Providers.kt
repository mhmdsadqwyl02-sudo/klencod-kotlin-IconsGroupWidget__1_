package com.iconsgroup.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle

open class BaseWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { Renderer.refresh(context, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, mgr: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        Renderer.refresh(context, id)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { Store.delete(context, it) }
    }
}

/** ويدجت «مجموعة الأيقونات» (شبكة 4x4). */
class GridWidgetProvider : BaseWidgetProvider()

/** ويدجت «مجلد تطبيقات» (2x2) يفتح نافذة منبثقة. */
class FolderWidgetProvider : BaseWidgetProvider()
