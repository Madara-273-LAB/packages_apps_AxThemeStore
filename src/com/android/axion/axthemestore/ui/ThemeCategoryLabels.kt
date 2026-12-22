/*
 * SPDX-FileCopyrightText: 2026 Project Matrixx
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.axion.axthemestore.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.android.axion.axthemestore.R

private fun String.categoryKey(): String = removePrefix("android.theme.customization.")

@StringRes
internal fun themeCategoryTitle(categoryId: String): Int? = when (categoryId.categoryKey()) {
    "signal", "signal_icon", "signal_icons", "statusbar_signal" -> R.string.section_signal_icons
    "wifi", "wifi_icon", "wifi_icons", "statusbar_wifi" -> R.string.section_wifi_icons
    "icon_pack", "icon_packs" -> R.string.app_icon_packs
    "icon_pack.android", "android" -> R.string.theme_category_android
    "icon_pack.systemui", "systemui", "systemui_icons" -> R.string.theme_category_system_ui
    "icon_pack.settings", "settings" -> R.string.theme_category_settings
    "ui_qs", "qs_panel" -> R.string.theme_category_quick_settings
    "ui_volume" -> R.string.theme_category_volume
    "ui_style" -> R.string.ui_style
    "back_gesture" -> R.string.theme_category_back_gesture
    "charging_animation" -> R.string.theme_category_charging
    "battery_style" -> R.string.theme_category_battery
    "udfps_icon" -> R.string.theme_udfps_icons
    "udfps_animation" -> R.string.theme_udfps_animations
    "navbar" -> R.string.theme_category_navigation
    "local" -> R.string.installed
    else -> null
}

internal fun themeCategoryIcon(categoryId: String): ImageVector = when (categoryId.categoryKey()) {
    "signal", "signal_icon", "signal_icons", "statusbar_signal" -> Icons.Default.SignalCellularAlt
    "wifi", "wifi_icon", "wifi_icons", "statusbar_wifi" -> Icons.Default.Wifi
    "icon_pack", "icon_packs", "local" -> Icons.Default.Layers
    "icon_pack.android", "android" -> Icons.Default.Android
    "icon_pack.systemui", "systemui", "systemui_icons", "icon_pack.settings", "settings" ->
        Icons.Default.SettingsApplications
    "back_gesture" -> Icons.Default.SwipeLeft
    "charging_animation" -> Icons.Default.Bolt
    "battery_style" -> Icons.Default.BatteryFull
    "udfps_icon", "udfps_animation" -> Icons.Default.Fingerprint
    else -> Icons.Default.Palette
}
