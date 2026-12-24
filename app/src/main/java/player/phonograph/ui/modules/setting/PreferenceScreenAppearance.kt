/*
 *  Copyright (c) 2022~2025 chr_56
 */

package player.phonograph.ui.modules.setting

import player.phonograph.App
import player.phonograph.R
import player.phonograph.foundation.localization.LocalizationStore
import player.phonograph.mechanism.PhonographShortcutManager
import player.phonograph.model.ui.GeneralTheme
import player.phonograph.settings.Keys
import player.phonograph.settings.Settings
import player.phonograph.ui.modules.setting.components.BooleanPreference
import player.phonograph.ui.modules.setting.components.ColorPreference
import player.phonograph.ui.modules.setting.components.DialogPreference
import player.phonograph.ui.modules.setting.components.ListPreference
import player.phonograph.ui.modules.setting.components.SettingsGroup
import player.phonograph.ui.modules.setting.dialog.DisplaySettingsDialog
import player.phonograph.ui.modules.setting.dialog.HomeTabConfigDialog
import player.phonograph.ui.modules.setting.dialog.LanguageSettingDialog
import player.phonograph.ui.modules.setting.dialog.MaterialColorPickerDialog
import player.phonograph.ui.modules.setting.dialog.MonetColorPickerDialog
import player.phonograph.ui.modules.setting.dialog.NowPlayingScreenStylePreferenceDialog
import player.phonograph.ui.theme.ColorPalette
import player.phonograph.ui.theme.ThemeSettingsDelegate
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import android.annotation.SuppressLint
import android.os.Build.VERSION.SDK_INT
import android.os.Build.VERSION_CODES.N_MR1
import android.os.Build.VERSION_CODES.S

@Composable
fun PreferenceScreenAppearance() {
    val context = LocalContext.current
    Column(
        Modifier.verticalScroll(rememberScrollState())
    ) {
        SettingsGroup(titleRes = R.string.pref_header_appearance) {
            DialogPreference(
                dialog = LanguageSettingDialog::class.java,
                titleRes = R.string.label_app_language,
                currentValueForHint = { context ->
                    val locale = LocalizationStore.current(context)
                    locale.getDisplayName(locale)
                }
            )
            ListPreference(
                key = Keys.theme,
                optionsValues = listOf(
                    GeneralTheme.THEME_AUTO_LIGHTBLACK,
                    GeneralTheme.THEME_AUTO_LIGHTDARK,
                    GeneralTheme.THEME_LIGHT,
                    GeneralTheme.THEME_BLACK,
                    GeneralTheme.THEME_DARK,
                ),
                optionsValuesLocalized = listOf(
                    R.string.theme_name_auto_lightblack,
                    R.string.theme_name_auto_lightdark,
                    R.string.theme_name_light,
                    R.string.theme_name_black,
                    R.string.theme_name_dark,
                ),
                titleRes = R.string.pref_title_general_theme,
            )
        }

        SettingsGroup(titleRes = R.string.pref_header_colors) {
            if (SDK_INT >= S) BooleanPreference(
                key = Keys.enableMonet,
                titleRes = R.string.pref_title_enable_monet,
                summaryRes = R.string.pref_summary_enable_monet,
                onValueChanged = {
                    @SuppressLint("ObsoleteSdkInt")
                    if (SDK_INT >= N_MR1) PhonographShortcutManager.updateDynamicShortcuts(App.instance)
                }
            )
            ColorPreference(
                titleRes = R.string.primary_color,
                summaryRes = R.string.primary_color_desc,
                ColorPalette.Variant.Primary
            )
            ColorPreference(
                titleRes = R.string.accent_color,
                summaryRes = R.string.accent_color_desc,
                ColorPalette.Variant.Accent
            )
            BooleanPreference(
                key = Keys.enableColorSchemeForNight,
                titleRes = R.string.pref_title_enable_night_color_scheme,
                summaryRes = R.string.pref_summary_enable_night_color_scheme,
            )
            ColorPreference(
                titleRes = R.string.primary_color_for_night,
                summaryRes = R.string.primary_color_for_night_desc,
                ColorPalette.Variant.PrimaryForNight
            )
            ColorPreference(
                titleRes = R.string.accent_color_for_night,
                summaryRes = R.string.accent_color_for_night_desc,
                ColorPalette.Variant.AccentForNight
            )
            if (SDK_INT >= N_MR1) BooleanPreference(
                key = Keys.coloredAppShortcuts,
                titleRes = R.string.pref_title_app_shortcuts,
                summaryRes = R.string.pref_summary_colored_app_shortcuts,
                onValueChanged = {
                    @SuppressLint("ObsoleteSdkInt")
                    if (SDK_INT >= N_MR1) PhonographShortcutManager.updateDynamicShortcuts(App.instance)
                }
            )
        }

        SettingsGroup(titleRes = R.string.pref_header_now_playing_screen) {
            DialogPreference(
                dialog = NowPlayingScreenStylePreferenceDialog::class.java,
                titleRes = R.string.pref_title_player_style,
                summaryRes = R.string.pref_title_now_playing_screen_style,
                reset = {
                    resetPreference(it, R.string.pref_title_player_style, Keys.nowPlayingScreenStyle)
                }
            )
        }

        SettingsGroup(titleRes = R.string.pref_header_library) {
            DialogPreference(
                dialog = HomeTabConfigDialog::class.java,
                titleRes = R.string.label_library_categories,
                summaryRes = R.string.pref_summary_library_categories,
                reset = {
                    resetPreference(it, R.string.label_library_categories, Keys.homeTabConfig)
                }
            )
            DialogPreference(
                dialog = DisplaySettingsDialog::class.java,
                titleRes = R.string.pref_title_display_settings,
                summaryRes = R.string.pref_summary_display_settings,
            )
            BooleanPreference(
                key = Keys.rememberLastTab,
                titleRes = R.string.pref_title_remember_last_tab,
                summaryRes = R.string.pref_summary_remember_last_tab,
            )
            BooleanPreference(
                key = Keys.fixedTabLayout,
                titleRes = R.string.perf_title_fixed_tab_layout,
                summaryRes = R.string.pref_summary_fixed_tab_layout,
            )
        }

        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.systemBars))
    }
}


@Composable
private fun ColorPreference(
    @StringRes titleRes: Int,
    @StringRes summaryRes: Int,
    variant: ColorPalette.Variant,
) {
    val context = LocalContext.current

    val enableNightColorsPreference = remember { Settings(context)[Keys.enableColorSchemeForNight] }
    val enableNightColors by enableNightColorsPreference.flow.collectAsState(enableNightColorsPreference.default)

    val enableMonetPreference = remember { Settings(context)[Keys.enableMonet] }
    val enableMonet by enableMonetPreference.flow.collectAsState(enableMonetPreference.default)

    val source = remember(enableMonet, variant) {
        if (enableMonet) {
            when (variant) {
                ColorPalette.Variant.Primary         -> ThemeSettingsDelegate.monetPalettePrimaryColor
                ColorPalette.Variant.Accent          -> ThemeSettingsDelegate.monetPaletteAccentColor
                ColorPalette.Variant.PrimaryForNight -> ThemeSettingsDelegate.monetPalettePrimaryColorForNight
                ColorPalette.Variant.AccentForNight  -> ThemeSettingsDelegate.monetPaletteAccentColorForNight
            }
        } else {
            when (variant) {
                ColorPalette.Variant.Primary         -> ThemeSettingsDelegate.selectedPrimaryColor
                ColorPalette.Variant.Accent          -> ThemeSettingsDelegate.selectedAccentColor
                ColorPalette.Variant.PrimaryForNight -> ThemeSettingsDelegate.selectedPrimaryColorForNight
                ColorPalette.Variant.AccentForNight  -> ThemeSettingsDelegate.selectedAccentColorForNight
            }
        }
    }
    val color by source.collectAsState(0)

    val nightVariants =
        variant == ColorPalette.Variant.PrimaryForNight || variant == ColorPalette.Variant.AccentForNight
    val hidden = nightVariants && !enableNightColors

    if (!hidden) ColorPreference(titleRes, summaryRes, Color(color)) {
        if (SDK_INT >= S && Settings(context)[Keys.enableMonet].data) {
            MonetColorPickerDialog.showColorChooserDialog(context, variant)
        } else {
            MaterialColorPickerDialog.showColorChooserDialog(context, color, variant)
        }
    }
}

