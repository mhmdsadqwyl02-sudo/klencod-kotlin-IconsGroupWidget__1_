package com.iconsgroup.widget

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView

/**
 * شاشة «إضافة تطبيق»: بحث + اختيار متعدد، ثم إضافة التطبيقات أو إنشاء مجلد منها.
 */
class PickAppsActivity : Activity() {

    private data class App(val label: String, val pkg: String)

    private var id = AppWidgetManager.INVALID_APPWIDGET_ID
    private val all = ArrayList<App>()
    private val shown = ArrayList<App>()
    private val selected = LinkedHashSet<String>()
    private lateinit var adapter: Adapter
    private lateinit var addBtn: Button
    private lateinit var folderBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        id = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(dp(16), dp(16), dp(16), dp(8))
        }
        root.addView(TextView(this).apply {
            text = getString(R.string.pick_title)
            setTextColor(Color.WHITE)
            textSize = 24f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 0, 0, dp(10))
        })

        val search = EditText(this).apply {
            hint = getString(R.string.search)
            setHintTextColor(0xFF8A8A8A.toInt())
            setTextColor(Color.WHITE)
            background = roundRect(0xFF1E1E1E.toInt(), dp(14))
            setPadding(dp(14), dp(10), dp(14), dp(10))
            isSingleLine = true
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun afterTextChanged(s: Editable?) = filter(s?.toString().orEmpty())
            })
        }
        root.addView(search, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))

        adapter = Adapter()
        val list = ListView(this).apply {
            this.adapter = this@PickAppsActivity.adapter
            divider = null
            setPadding(0, dp(8), 0, 0)
            clipToPadding = false
        }
        root.addView(list, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(4))
        }
        addBtn = Button(this).apply { setOnClickListener { addSelected() } }
        folderBtn = Button(this).apply {
            text = getString(R.string.make_folder)
            setOnClickListener { askFolderName() }
        }
        bar.addView(addBtn, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        // عند الإضافة إلى مجلد موجود لا حاجة لإنشاء مجلد جديد
        if (intent.getIntExtra(EXTRA_FOLDER_INDEX, -1) < 0) {
            bar.addView(folderBtn, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
        }
        root.addView(bar, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        setContentView(root)
        updateButtons()

        // تحميل قائمة التطبيقات في خيط خلفي
        Thread {
            val pm = packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = pm.queryIntentActivities(intent, 0)
                .map { App(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
                .distinctBy { it.pkg }
                .filter { it.pkg != packageName }
                .sortedBy { it.label.lowercase() }
            runOnUiThread {
                all.clear(); all.addAll(apps)
                filter(search.text?.toString().orEmpty())
            }
        }.start()
    }

    private fun filter(q: String) {
        shown.clear()
        val s = q.trim().lowercase()
        shown.addAll(if (s.isEmpty()) all else all.filter { it.label.lowercase().contains(s) })
        adapter.notifyDataSetChanged()
    }

    private fun updateButtons() {
        addBtn.text = getString(R.string.add_n, selected.size)
        addBtn.isEnabled = selected.isNotEmpty()
        folderBtn.isEnabled = selected.isNotEmpty()
    }

    private fun addSelected() {
        val d = Store.load(this, id)
        val fi = intent.getIntExtra(EXTRA_FOLDER_INDEX, -1)
        val folder = d.items.getOrNull(fi)
        if (folder != null && folder.isFolder) {
            // الإضافة إلى مجلد موجود
            d.items[fi] = folder.copy(children = (folder.children + selected).distinct())
        } else {
            selected.forEach { p ->
                if (d.items.none { !it.isFolder && !it.isShortcut && it.pkg == p }) d.items.add(Item(pkg = p))
            }
        }
        commit(d)
    }

    private fun askFolderName() {
        val input = EditText(this).apply {
            hint = getString(R.string.folder_name)
            setText(getString(R.string.folder_default))
            setSelectAllOnFocus(true)
        }
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.make_folder))
            .setView(input)
            .setPositiveButton(getString(R.string.ok)) { _, _ ->
                val name = input.text.toString().trim().ifEmpty { getString(R.string.folder_default) }
                val d = Store.load(this, id)
                d.items.add(Item(folderName = name, children = selected.toList()))
                commit(d)
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun commit(d: WidgetData) {
        Store.save(this, id, d)
        Renderer.refresh(this, id)
        finish()
    }

    companion object {
        const val EXTRA_FOLDER_INDEX = "folder_index"
    }

    private inner class Adapter : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int) = shown[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val app = shown[position]
            val row: LinearLayout
            val box: CheckBox
            val img: ImageView
            val name: TextView
            if (convertView == null) {
                row = LinearLayout(this@PickAppsActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(4), dp(8), dp(4), dp(8))
                }
                box = CheckBox(this@PickAppsActivity).apply { isClickable = false; isFocusable = false }
                name = TextView(this@PickAppsActivity).apply {
                    setTextColor(Color.WHITE); textSize = 16f; maxLines = 2
                    setPadding(dp(12), 0, dp(12), 0)
                }
                img = ImageView(this@PickAppsActivity)
                row.addView(box, LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT))
                row.addView(name, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
                row.addView(img, LinearLayout.LayoutParams(dp(40), dp(40)))
                row.tag = Triple(box, name, img)
            } else {
                row = convertView as LinearLayout
            }
            @Suppress("UNCHECKED_CAST")
            val t = row.tag as Triple<CheckBox, TextView, ImageView>
            t.second.text = app.label
            t.first.isChecked = selected.contains(app.pkg)
            t.third.setImageBitmap(Renderer.appBitmap(this@PickAppsActivity, app.pkg, dp(40)))
            row.setOnClickListener {
                if (!selected.add(app.pkg)) selected.remove(app.pkg)
                t.first.isChecked = selected.contains(app.pkg)
                updateButtons()
            }
            return row
        }
    }
}
