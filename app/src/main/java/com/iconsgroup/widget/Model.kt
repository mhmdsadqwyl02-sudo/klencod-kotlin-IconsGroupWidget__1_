package com.iconsgroup.widget

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** معرّف خاص: «مجلد Island» يُخزَّن كأنه ويدجت عادي لإعادة استخدام كل الشاشات. */
const val ISLAND_ID = -1

/**
 * عنصر: تطبيق (pkg) أو مجلد (folderName + children) أو اختصار نظام (action + label).
 */
data class Item(
    val pkg: String = "",
    val folderName: String = "",
    val children: List<String> = emptyList(),
    val action: String = "",
    val label: String = "",
    // إيماءات الأيقونة داخل المنبثق/Island: "" بلا إجراء، "popup:ID"، "app:PKG"، "act:ACTION"
    val gUp: String = "",
    val gDown: String = "",
    val gDouble: String = ""
) {
    val isFolder: Boolean get() = folderName.isNotEmpty()
    val isShortcut: Boolean get() = action.isNotEmpty()
    val hasGestures: Boolean get() = gUp.isNotEmpty() || gDown.isNotEmpty() || gDouble.isNotEmpty()

    fun toJson(): JSONObject = JSONObject().apply {
        put("pkg", pkg)
        put("folder", folderName)
        put("children", JSONArray(children))
        put("action", action)
        put("label", label)
        put("gUp", gUp); put("gDown", gDown); put("gDouble", gDouble)
    }

    companion object {
        fun fromJson(o: JSONObject): Item {
            val arr = o.optJSONArray("children") ?: JSONArray()
            return Item(
                pkg = o.optString("pkg"),
                folderName = o.optString("folder"),
                children = List(arr.length()) { arr.getString(it) },
                action = o.optString("action"),
                label = o.optString("label"),
                gUp = o.optString("gUp"),
                gDown = o.optString("gDown"),
                gDouble = o.optString("gDouble")
            )
        }
    }
}

/**
 * نمط النافذة المنبثقة (لوحة المجلد). يُستخدم في Island وفي نافذة ويدجت المجلد.
 */
data class PopupStyle(
    var bgColor: Int = 0xFF0D0D0D.toInt(),
    var radius: Int = 36,        // نصف قطر الزوايا dp
    var width: Int = 300,        // عرض المجلد dp
    var height: Int = 100,       // ارتفاع المجلد dp
    var offsetY: Int = 8,        // إزاحة رأسية dp (لـ Island: تحت الكبسولة)
    var pad: String = "10,10,16,16", // تباعد: يسار,أعلى,يمين,أسفل (dp)
    var vertical: Boolean = true, // true = صفحات رأسية، false = أفقية
    var rows: Int = 1,
    var cols: Int = 5,
    var iconPct: Int = 80,       // حجم الأيقونة % من الخلية
    var showNames: Boolean = false,
    var showAdd: Boolean = true, // زر «+» لإضافة تطبيقات داخل المجلد
    var stacked: Boolean = false // عرض مكدّس: كل صفحة بطاقة فوق الأخرى
) {
    /** [left, top, right, bottom] بالـ dp. */
    fun padding(): IntArray {
        val p = pad.split(",").mapNotNull { it.trim().toIntOrNull() }
        return if (p.size == 4) p.map { it.coerceIn(0, 100) }.toIntArray() else intArrayOf(10, 10, 16, 16)
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("bg", bgColor); put("radius", radius); put("width", width); put("height", height)
        put("offsetY", offsetY); put("pad", pad); put("vertical", vertical)
        put("rows", rows); put("cols", cols); put("iconPct", iconPct); put("showNames", showNames)
        put("showAdd", showAdd); put("stacked", stacked)
    }

    companion object {
        fun island() = PopupStyle()
        fun widget() = PopupStyle(width = 300, height = 260, offsetY = 0, rows = 3, cols = 4, showNames = true)

        fun fromJson(o: JSONObject, b: PopupStyle) = PopupStyle(
            bgColor = o.optInt("bg", b.bgColor),
            radius = o.optInt("radius", b.radius),
            width = o.optInt("width", b.width),
            height = o.optInt("height", b.height),
            offsetY = o.optInt("offsetY", b.offsetY),
            pad = o.optString("pad", b.pad),
            vertical = o.optBoolean("vertical", b.vertical),
            rows = o.optInt("rows", b.rows),
            cols = o.optInt("cols", b.cols),
            iconPct = o.optInt("iconPct", b.iconPct),
            showNames = o.optBoolean("showNames", b.showNames),
            showAdd = o.optBoolean("showAdd", b.showAdd),
            stacked = o.optBoolean("stacked", b.stacked)
        )
    }
}

/** إعدادات الويدجت (الشبكة/المجلد على الشاشة الرئيسية). */
data class Settings(
    var scale: Int = 100,
    var columns: Int = 4,
    var spacing: Int = 4,
    var offX: Int = 0,
    var offY: Int = 0,
    var rightSide: Boolean = false,
    var bottomSide: Boolean = false,
    var labels: Boolean = false,
    var bgAlpha: Int = 0,
    var showAdd: Boolean = true, // مربع «+» في آخر الشبكة
    var popup: PopupStyle = PopupStyle.widget()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("scale", scale); put("columns", columns); put("spacing", spacing)
        put("offX", offX); put("offY", offY)
        put("rightSide", rightSide); put("bottomSide", bottomSide)
        put("labels", labels); put("bgAlpha", bgAlpha); put("showAdd", showAdd)
        put("popup", popup.toJson())
    }

    companion object {
        fun fromJson(o: JSONObject, popupBase: PopupStyle) = Settings(
            scale = o.optInt("scale", 100),
            columns = o.optInt("columns", 4),
            spacing = o.optInt("spacing", 4),
            offX = o.optInt("offX", 0),
            offY = o.optInt("offY", 0),
            rightSide = o.optBoolean("rightSide", false),
            bottomSide = o.optBoolean("bottomSide", false),
            labels = o.optBoolean("labels", false),
            bgAlpha = o.optInt("bgAlpha", 0),
            showAdd = o.optBoolean("showAdd", true),
            popup =o.optJSONObject("popup")?.let { PopupStyle.fromJson(it, popupBase) } ?: popupBase
        )
    }
}

data class WidgetData(
    val settings: Settings = Settings(),
    val items: MutableList<Item> = mutableListOf()
) {
    /** كل العناصر القابلة للتشغيل بشكل مسطّح (محتوى المجلدات يُفرد). */
    fun flat(): List<Item> = items
        .flatMap { if (it.isFolder) it.children.map { p -> Item(pkg = p) } else listOf(it) }
        .distinctBy { if (it.isShortcut) "a:" + it.action else "p:" + it.pkg }
}

/** نمط كبسولة Island. */
data class IslandStyle(
    var color: Int = 0xFF000000.toInt(),
    var width: Int = 80,
    var height: Int = 30,
    var radius: Int = 30,
    var offX: Int = 0,
    var offY: Int = 2
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("color", color); put("width", width); put("height", height)
        put("radius", radius); put("offX", offX); put("offY", offY)
    }

    companion object {
        fun fromJson(o: JSONObject) = IslandStyle(
            color = o.optInt("color", 0xFF000000.toInt()),
            width = o.optInt("width", 80),
            height = o.optInt("height", 30),
            radius = o.optInt("radius", 30),
            offX = o.optInt("offX", 0),
            offY = o.optInt("offY", 2)
        )
    }
}

data class IslandConfig(
    var enabled: Boolean = false,
    var vibrate: Boolean = true,
    var style: IslandStyle = IslandStyle(),
    // إيماءات الكبسولة نفسها (النقر العادي يفتح/يغلق اللوحة)
    var gUp: String = "",
    var gDown: String = "popup:$ISLAND_ID",
    var gDouble: String = ""
)

/** تخزين كل شيء في SharedPreferences بصيغة JSON. */
object Store {
    private const val PREFS = "iconsgroup"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(ctx: Context, id: Int): WidgetData {
        val base = if (id == ISLAND_ID) PopupStyle.island() else PopupStyle.widget()
        val raw = prefs(ctx).getString("w$id", null)
            ?: return WidgetData(settings = Settings(popup = base))
        return try {
            val o = JSONObject(raw)
            val arr = o.optJSONArray("items") ?: JSONArray()
            WidgetData(
                settings = Settings.fromJson(o.optJSONObject("settings") ?: JSONObject(), base),
                items = MutableList(arr.length()) { Item.fromJson(arr.getJSONObject(it)) }
            )
        } catch (e: Exception) {
            WidgetData(settings = Settings(popup = base))
        }
    }

    fun save(ctx: Context, id: Int, data: WidgetData) {
        val o = JSONObject().apply {
            put("settings", data.settings.toJson())
            put("items", JSONArray().also { a -> data.items.forEach { a.put(it.toJson()) } })
        }
        prefs(ctx).edit().putString("w$id", o.toString()).apply()
    }

    fun delete(ctx: Context, id: Int) {
        prefs(ctx).edit().remove("w$id").apply()
    }

    fun loadIsland(ctx: Context): IslandConfig {
        val raw = prefs(ctx).getString("island", null) ?: return IslandConfig()
        return try {
            val o = JSONObject(raw)
            IslandConfig(
                enabled = o.optBoolean("enabled", false),
                vibrate = o.optBoolean("vibrate", true),
                style = o.optJSONObject("style")?.let { IslandStyle.fromJson(it) } ?: IslandStyle(),
                gUp = o.optString("gUp", ""),
                gDown = o.optString("gDown", "popup:$ISLAND_ID"),
                gDouble = o.optString("gDouble", "")
            )
        } catch (e: Exception) {
            IslandConfig()
        }
    }

    fun saveIsland(ctx: Context, c: IslandConfig) {
        val o = JSONObject().apply {
            put("enabled", c.enabled); put("vibrate", c.vibrate); put("style", c.style.toJson())
            put("gUp", c.gUp); put("gDown", c.gDown); put("gDouble", c.gDouble)
        }
        prefs(ctx).edit().putString("island", o.toString()).apply()
    }
}
