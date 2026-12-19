package com.iconsgroup.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle

/**
 * وسيط شفاف: يستلم الضغطة من الويدجت ثم
 *  - يشغّل التطبيق / الاختصار، أو
 *  - يفتح نافذة المجلد المنبثقة، أو
 *  - يفتح شاشة «إضافة تطبيق» (مربع +).
 */
class ClickActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val pkg = intent.getStringExtra(EXTRA_PKG)
        val action = intent.getStringExtra(EXTRA_ACTION)
        val folder = intent.getIntExtra(EXTRA_FOLDER, -1)

        when {
            intent.getBooleanExtra(EXTRA_ADD, false) -> startActivity(
                Intent(this, PickAppsActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            )
            !pkg.isNullOrEmpty() -> launchPkg(pkg)
            !action.isNullOrEmpty() -> launchAction(action)
            folder >= 0 -> startActivity(
                Intent(this, FolderPopupActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(FolderPopupActivity.EXTRA_INDEX, folder)
            )
        }
        finish()
    }

    companion object {
        const val EXTRA_PKG = "pkg"
        const val EXTRA_ACTION = "action"
        const val EXTRA_FOLDER = "folder_index"
        const val EXTRA_ADD = "add_tile"
    }
}
