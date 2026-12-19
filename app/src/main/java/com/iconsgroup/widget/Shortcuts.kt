package com.iconsgroup.widget

import android.content.Intent
import android.provider.MediaStore

data class ShortcutDef(
    val id: String,
    val label: String,
    val emoji: String,
    val action: String,
    val color: Int
)

/** اختصارات النظام الجاهزة (صفحة «الاختصارات»). */
object Shortcuts {
    val all: List<ShortcutDef> = listOf(
        ShortcutDef("wifi", "Wi-Fi", "📶", android.provider.Settings.ACTION_WIFI_SETTINGS, 0xFF1E88E5.toInt()),
        ShortcutDef("bt", "Bluetooth", "🔷", android.provider.Settings.ACTION_BLUETOOTH_SETTINGS, 0xFF3949AB.toInt()),
        ShortcutDef("air", "Airplane", "✈", android.provider.Settings.ACTION_AIRPLANE_MODE_SETTINGS, 0xFF00897B.toInt()),
        ShortcutDef("display", "Display", "🔆", android.provider.Settings.ACTION_DISPLAY_SETTINGS, 0xFFF9A825.toInt()),
        ShortcutDef("sound", "Sound", "🔊", android.provider.Settings.ACTION_SOUND_SETTINGS, 0xFF8E24AA.toInt()),
        ShortcutDef("battery", "Battery", "🔋", android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS, 0xFF43A047.toInt()),
        ShortcutDef("location", "Location", "📍", android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS, 0xFFE53935.toInt()),
        ShortcutDef("nfc", "NFC", "📡", android.provider.Settings.ACTION_NFC_SETTINGS, 0xFF546E7A.toInt()),
        ShortcutDef("settings", "Settings", "⚙", android.provider.Settings.ACTION_SETTINGS, 0xFF607D8B.toInt()),
        ShortcutDef("camera", "Camera", "📷", MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA, 0xFF424242.toInt()),
        ShortcutDef("dial", "Phone", "📞", Intent.ACTION_DIAL, 0xFF2E7D32.toInt())
    )

    fun byAction(action: String): ShortcutDef? = all.firstOrNull { it.action == action }
}
