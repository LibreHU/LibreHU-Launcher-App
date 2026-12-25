package org.librehu.launcher.ui

import android.Manifest
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.librehu.launcher.R
import org.librehu.launcher.data.DrawerSort
import org.librehu.launcher.data.LauncherApp
import org.librehu.launcher.data.PhoneLabel
import org.librehu.launcher.data.RailPosition
import org.librehu.launcher.data.SpectrumPalette
import org.librehu.launcher.data.ThemeController
import org.librehu.launcher.data.ThemeMode
import org.librehu.launcher.data.ThemeStore
import org.librehu.launcher.data.WallpaperKind
import org.librehu.launcher.lock.LockLook
import org.librehu.launcher.lock.LockStore
import org.librehu.launcher.sos.SosContact
import org.librehu.launcher.sos.SosSettings
import org.librehu.launcher.sos.SosStore
import org.librehu.launcher.standby.ClockStyle
import org.librehu.launcher.standby.ObdClockStyle
import org.librehu.launcher.standby.StandbySettings
import org.librehu.launcher.standby.StandbyStore

private enum class SettingsTab(
    val label: Int,
) {
    LOOK(R.string.settings_look),
    STANDBY(R.string.standby_title),
    SOS(R.string.sos_settings),
    LOCK(R.string.lock_title),
    DRIVING(R.string.driving_title),
    REGION(R.string.region_title),
    GENERAL(R.string.settings_general),
    INFO(R.string.info_title),
}

/** Launcher settings: customisation, standby clock, SOS, general (assistant, reset). */
@Composable
fun SettingsScreen(
    theme: ThemeStore,
    controller: ThemeController,
    actions: LauncherActions,
    apps: List<LauncherApp> = emptyList(),
) {
    var tab by rememberSaveable { mutableStateOf(SettingsTab.LOOK) }
    // A page asked by a menu tile (Driving aids, Display…): opened directly.
    val asked = SettingsNav.page?.let { n -> SettingsTab.entries.firstOrNull { it.name == n } }
    val page: @Composable (SettingsTab) -> Unit = { t ->
        when (t) {
            SettingsTab.LOOK -> LookSettings(theme, controller, actions, apps = apps)
            SettingsTab.STANDBY -> StandbySettingsPage(actions)
            SettingsTab.SOS -> SosSettingsPage(actions)
            SettingsTab.LOCK -> LockSettingsPage(actions)
            SettingsTab.DRIVING -> DrivingSettingsPage(actions)
            SettingsTab.REGION -> RegionSettingsPage()
            SettingsTab.GENERAL -> GeneralSettings(actions)
            SettingsTab.INFO -> InfoColumn()
        }
    }
    // Factory and ambient styles: the list of pages, then one page, like the original systems.
    if (settingLook != SettingLook.MATERIAL) {
        var open by rememberSaveable { mutableStateOf<Int?>(null) }
        androidx.compose.runtime.LaunchedEffect(asked) {
            if (asked != null) {
                open = asked.ordinal
                SettingsNav.page = null
            }
        }
        // After the launcher's pages, the other settings of the head unit, like the original Setup menu.
        val context = androidx.compose.ui.platform.LocalContext.current
        val links =
            listOf(
                stringResource(R.string.ambient_sound) to { openSound(context) },
                stringResource(R.string.ambient_unit_audio) to { openServiceTab(context, "AUDIO") },
                stringResource(R.string.ambient_vehicle_settings) to { openServiceTab(context, "VEHICLE") },
                stringResource(R.string.ambient_brightness) to { openServiceTab(context, "DISPLAY") },
                stringResource(R.string.ambient_smartphone) to { openServiceTab(context, "BLUETOOTH") },
                stringResource(R.string.ambient_language) to {
                    runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_LOCALE_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    Unit
                },
                stringResource(R.string.ambient_date_time) to {
                    runCatching { context.startActivity(android.content.Intent(android.provider.Settings.ACTION_DATE_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    Unit
                },
            )
        val n = SettingsTab.entries.size
        StyledSettingsFrame(
            stringResource(R.string.settings),
            SettingsTab.entries.map { stringResource(it.label) } + links.map { it.first },
            open,
            { i -> if (i != null && i >= n) links[i - n].second() else open = i },
        ) { i ->
            page(SettingsTab.entries[i])
        }
        return
    }
    androidx.compose.runtime.LaunchedEffect(asked) {
        if (asked != null) {
            tab = asked
            SettingsNav.page = null
        }
    }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
                .background(CarColors.Surface)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.settings), color = CarColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Medium)
        SettingTabs(SettingsTab.entries.map { it to stringResource(it.label) }, tab) { tab = it }
        page(tab)
        Spacer(Modifier.height(8.dp))
    }
}

// --- Customisation -----------------------------------------------------------------------------------------------

/** [full] = false: the short version shown by the first start assistant. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LookSettings(
    theme: ThemeStore,
    controller: ThemeController,
    actions: LauncherActions,
    full: Boolean = true,
    apps: List<LauncherApp> = emptyList(),
) {
    val s by theme.settings.collectAsStateWithLifecycle()
    var choosingHidden by remember { mutableStateOf(false) }
    val dark by controller.dark.collectAsStateWithLifecycle()
    val systemAllowed by controller.systemWideAllowed.collectAsStateWithLifecycle()

    SettingSection(stringResource(R.string.theme))
    SettingChoices(
        listOf(
            ThemeMode.LIGHT to stringResource(R.string.theme_light),
            ThemeMode.DARK to stringResource(R.string.theme_dark),
            ThemeMode.AUTO to stringResource(R.string.theme_auto),
        ),
        s.mode,
    ) { m -> actions.setTheme { it.copy(mode = m) } }
    SettingHint(
        stringResource(R.string.theme_auto_hint) + "  " + stringResource(if (dark) R.string.theme_now_dark else R.string.theme_now_light),
    )
    SettingSection(stringResource(R.string.theme_style))
    SettingChoices(
        listOf(
            ThemeStyle.MODERN to stringResource(R.string.theme_style_modern),
            ThemeStyle.RETRO to stringResource(R.string.theme_style_retro),
            ThemeStyle.FACTORY to stringResource(R.string.theme_style_factory),
            ThemeStyle.AMBIENT to stringResource(R.string.theme_style_ambient),
        ),
        s.style,
    ) { st -> actions.setTheme { it.copy(style = st) } }
    if (s.style == ThemeStyle.RETRO) SettingHint(stringResource(R.string.theme_style_hint))
    if (s.style == ThemeStyle.FACTORY) SettingHint(stringResource(R.string.theme_style_factory_hint))
    if (s.style == ThemeStyle.AMBIENT) SettingHint(stringResource(R.string.theme_style_ambient_hint))
    SettingSection(stringResource(R.string.theme_font))
    SettingChoices(
        listOf(false to stringResource(R.string.theme_font_normal), true to stringResource(R.string.theme_font_segment)),
        s.segmentFont,
    ) { seg -> actions.setTheme { it.copy(segmentFont = seg) } }
    SettingHint(stringResource(R.string.theme_font_hint))
    // Key clicks: on / off, and the sound of the style in force (a touch plays it and chooses it).
    SettingSection(stringResource(R.string.click_section))
    SettingSwitch(stringResource(R.string.click_on), stringResource(R.string.click_on_hint), s.keyClicks) { on ->
        actions.setTheme { it.copy(keyClicks = on) }
    }
    if (s.keyClicks) {
        val clickContext = LocalContext.current
        val styleKey = s.style.name.lowercase()
        SettingHint(
            stringResource(
                R.string.click_choose_hint,
                stringResource(
                    when (s.style) {
                        ThemeStyle.RETRO -> R.string.theme_style_retro
                        ThemeStyle.FACTORY -> R.string.theme_style_factory
                        ThemeStyle.AMBIENT -> R.string.theme_style_ambient
                        ThemeStyle.MODERN -> R.string.theme_style_modern
                    },
                ),
            ),
        )
        SettingChoices(CLICK_LABELS.map { (n, l) -> n to stringResource(l) }, s.clickSounds[styleKey] ?: KeyClick.default(styleKey)) { n ->
            KeyClick.preview(clickContext, n)
            actions.setTheme { it.copy(clickSounds = it.clickSounds + (styleKey to n)) }
        }
        SettingHint(stringResource(R.string.click_credits))
    }
    if (full) {
        SettingSwitch(
            stringResource(R.string.theme_system_wide),
            stringResource(if (s.systemWide && !systemAllowed) R.string.theme_system_wide_denied else R.string.theme_system_wide_hint),
            s.systemWide,
        ) { on -> actions.setTheme { it.copy(systemWide = on) } }
    }

    SettingSection(stringResource(R.string.accent))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Accent.entries.forEach { a ->
            val selected = a == s.accent
            Box(
                modifier =
                    Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .then(
                            if (a == Accent.CUSTOM) {
                                // The colour wheel: any colour, set below.
                                Modifier.background(androidx.compose.ui.graphics.Brush.sweepGradient(RAINBOW))
                            } else {
                                Modifier.background(a.color(dark))
                            },
                        )
                        .border(if (selected) 4.dp else 0.dp, CarColors.Text, CircleShape)
                        .clickable { actions.setTheme { it.copy(accent = a) } },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(Icons.Default.Check, null, tint = CarColors.OnAccent, modifier = Modifier.size(28.dp))
            }
        }
    }

    if (s.accent == Accent.CUSTOM) RgbPicker(s.customAccent) { argb -> actions.setTheme { it.copy(customAccent = argb) } }

    SettingSection(stringResource(R.string.home_pages))
    SettingChoices(
        (1..org.librehu.launcher.data.ThemeStore.MAX_HOME_PAGES).map { it to "$it" },
        s.homePages,
    ) { n -> actions.setTheme { it.copy(homePages = n) } }
    SettingHint(stringResource(R.string.home_pages_hint))

    SettingSection(stringResource(R.string.rail_position))
    SettingChoices(
        listOf(RailPosition.LEFT to stringResource(R.string.rail_left), RailPosition.BOTTOM to stringResource(R.string.rail_bottom)),
        s.rail,
    ) { r -> actions.setTheme { it.copy(rail = r) } }
    SettingSwitch(stringResource(R.string.right_hand_drive), stringResource(R.string.right_hand_drive_hint), s.rightHandDrive) { on ->
        actions.setTheme { it.copy(rightHandDrive = on) }
    }
    SettingSwitch(stringResource(R.string.widget_layout), stringResource(R.string.widget_layout_hint), s.widgetLayout) { on ->
        actions.setTheme { it.copy(widgetLayout = on) }
    }
    if (s.widgetLayout) SettingChoice(stringResource(R.string.widget_sizes_reset), false, actions.resetWidgetSizes)
    SettingSection(stringResource(R.string.rail_opacity))
    SettingChoices(
        org.librehu.launcher.data.ThemeStore.RAIL_OPACITIES.map { it to "$it %" },
        s.railOpacity,
    ) { o -> actions.setTheme { it.copy(railOpacity = o) } }
    SettingHint(stringResource(R.string.rail_opacity_hint))
    if (full) {
        SettingSwitch(stringResource(R.string.bar_phone), stringResource(R.string.bar_phone_hint), s.showPhoneStatus) { on ->
            actions.setTheme { it.copy(showPhoneStatus = on) }
        }
        if (s.showPhoneStatus) {
            SettingChoices(
                listOf(
                    PhoneLabel.OPERATOR to stringResource(R.string.phone_label_operator),
                    PhoneLabel.NAME to stringResource(R.string.phone_label_name),
                    PhoneLabel.BOTH to stringResource(R.string.phone_label_both),
                    PhoneLabel.NONE to stringResource(R.string.phone_label_none),
                ),
                s.phoneLabel,
            ) { l -> actions.setTheme { it.copy(phoneLabel = l) } }
            SettingSwitch(
                stringResource(R.string.phone_percent),
                stringResource(R.string.phone_percent_hint),
                s.phoneBatteryPercent,
            ) { on ->
                actions.setTheme { it.copy(phoneBatteryPercent = on) }
            }
        }
        SettingSwitch(stringResource(R.string.bar_gps), stringResource(R.string.bar_gps_hint), s.showGps) { on ->
            if (on) actions.requestPermissions(GPS_PERMISSIONS)
            actions.setTheme { it.copy(showGps = on) }
        }
        SettingSwitch(stringResource(R.string.bar_power), stringResource(R.string.bar_power_hint), s.showPower) { on ->
            actions.setTheme { it.copy(showPower = on) }
        }
        // Volume buttons: hidden, - and +, or one button opening the volume panel (asked 20/12/2026).
        SettingSection(stringResource(R.string.bar_volume))
        SettingChoices(
            listOf(
                0 to stringResource(R.string.bar_volume_off),
                1 to stringResource(R.string.bar_volume_pair),
                2 to stringResource(R.string.bar_volume_single),
            ),
            if (!s.showVolume) 0 else if (s.volumeSingle) 2 else 1,
        ) { v -> actions.setTheme { it.copy(showVolume = v != 0, volumeSingle = v == 2) } }
        SettingHint(stringResource(if (s.showVolume && s.volumeSingle) R.string.bar_volume_single_hint else R.string.bar_volume_hint))

        SettingSwitch(stringResource(R.string.themed_icons), stringResource(R.string.themed_icons_hint), s.themedIcons) { on ->
            actions.setTheme { it.copy(themedIcons = on) }
        }
        SettingSwitch(stringResource(R.string.aa_live_video), stringResource(R.string.aa_live_video_hint), s.aaLiveVideo) { on ->
            actions.setTheme { it.copy(aaLiveVideo = on) }
        }
        val popupContext = LocalContext.current
        SettingSwitch(stringResource(R.string.aa_turn_popup), stringResource(R.string.aa_turn_popup_hint), s.aaTurnPopup) { on ->
            actions.setTheme { it.copy(aaTurnPopup = on) }
            if (on) org.librehu.launcher.headunit.TurnPopup.ensurePermission(popupContext, ask = true)
        }
        if (s.aaTurnPopup) TurnLockScreenSwitch(s.aaTurnLockScreen) { on -> actions.setTheme { it.copy(aaTurnLockScreen = on) } }
        AaLowLatencySwitch()

        SettingSection(stringResource(R.string.drawer_title))
        SettingChoices(
            listOf(
                56 to stringResource(R.string.drawer_small),
                72 to stringResource(R.string.drawer_medium),
                92 to stringResource(R.string.drawer_large),
            ),
            s.drawerIconSize,
        ) { v -> actions.setTheme { it.copy(drawerIconSize = v) } }
        SettingChoices(
            listOf(
                DrawerSort.NAME to stringResource(R.string.drawer_sort_name),
                DrawerSort.NAME_DESC to stringResource(R.string.drawer_sort_name_desc),
                DrawerSort.PINNED_FIRST to stringResource(R.string.drawer_sort_pinned),
            ),
            s.drawerSort,
        ) { v -> actions.setTheme { it.copy(drawerSort = v) } }
        SettingSwitch(
            stringResource(R.string.drawer_labels),
            null,
            s.drawerLabels,
        ) { on -> actions.setTheme { it.copy(drawerLabels = on) } }
        SettingSwitch(stringResource(R.string.drawer_search_switch), null, s.drawerSearch) { on ->
            actions.setTheme { it.copy(drawerSearch = on) }
        }
        SettingChoice(stringResource(R.string.drawer_hidden_choose, s.hiddenApps.size), false) { choosingHidden = true }
        SettingHint(stringResource(R.string.drawer_hidden_hint))
        if (choosingHidden) {
            HiddenAppsDialog(apps, s.hiddenApps, { key, hide ->
                actions.setTheme { it.copy(hiddenApps = if (hide) it.hiddenApps + key else it.hiddenApps - key) }
            }) { choosingHidden = false }
        }
    }

    SettingSection(stringResource(R.string.wallpaper))
    // Factory and ambient styles: black by default, the wallpaper only when turned on for the style.
    if (s.style == ThemeStyle.FACTORY || s.style == ThemeStyle.AMBIENT) {
        val key = s.style.name.lowercase()
        SettingSwitch(stringResource(R.string.wallpaper_in_style), stringResource(R.string.wallpaper_in_style_hint), key in s.styleWallpapers) { on ->
            actions.setTheme { it.copy(styleWallpapers = if (on) it.styleWallpapers + key else it.styleWallpapers - key) }
        }
    }
    val w = s.wallpaper
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingChoice(stringResource(R.string.wallpaper_none), w == WallpaperKind.NONE) { actions.setWallpaper(WallpaperKind.NONE) }
        SettingChoice(
            stringResource(R.string.wallpaper_spectrum),
            w == WallpaperKind.SPECTRUM,
        ) { actions.setWallpaper(WallpaperKind.SPECTRUM) }
        SettingChoice(stringResource(R.string.wallpaper_aurora), w == WallpaperKind.AURORA) { actions.setWallpaper(WallpaperKind.AURORA) }
        SettingChoice(stringResource(R.string.wallpaper_stars), w == WallpaperKind.STARS) { actions.setWallpaper(WallpaperKind.STARS) }
        SettingChoice(stringResource(R.string.wallpaper_waves), w == WallpaperKind.WAVES) { actions.setWallpaper(WallpaperKind.WAVES) }
        // Car stereo display animations (dot matrix), in the theme's colours: made for the retro styles.
        for ((kind, label) in RETRO_SCENES) {
            SettingChoice(stringResource(label), w == kind) { actions.setWallpaper(kind) }
        }
        SettingChoice(stringResource(R.string.wallpaper_vaporwave), w == WallpaperKind.VAPORWAVE) { actions.setWallpaper(WallpaperKind.VAPORWAVE) }
        SettingChoice(stringResource(R.string.wallpaper_online), w == WallpaperKind.ONLINE) { actions.setWallpaper(WallpaperKind.ONLINE) }
        if (full) {
            SettingChoice(
                stringResource(R.string.wallpaper_pick),
                w == WallpaperKind.IMAGE || w == WallpaperKind.ANIMATED,
                actions.pickImage,
            )
            SettingChoice(stringResource(R.string.wallpaper_video), w == WallpaperKind.VIDEO, actions.pickVideo)
            SettingChoice(
                stringResource(R.string.wallpaper_system),
                w == WallpaperKind.SYSTEM,
            ) { actions.setWallpaper(WallpaperKind.SYSTEM) }
        }
    }
    if (w == WallpaperKind.SYSTEM) SettingChoice(stringResource(R.string.wallpaper_live_choose), false, actions.chooseLiveWallpaper)
    if (w == WallpaperKind.ONLINE) {
        SettingHint(stringResource(R.string.wallpaper_online_source))
        SettingChoices(
            listOf(
                org.librehu.launcher.data.OnlineSource.BING to stringResource(R.string.wallpaper_online_bing),
                org.librehu.launcher.data.OnlineSource.WIKIMEDIA to stringResource(R.string.wallpaper_online_wikimedia),
                org.librehu.launcher.data.OnlineSource.PICSUM to stringResource(R.string.wallpaper_online_picsum),
            ),
            s.onlineSource,
        ) { v -> actions.setTheme { it.copy(onlineSource = v) } }
        if (s.onlineSource == org.librehu.launcher.data.OnlineSource.BING) {
            SettingHint(stringResource(R.string.wallpaper_online_market))
            SettingChoices(
                org.librehu.launcher.data.OnlineWallpaper.BING_MARKETS.map {
                    it to if (it == "auto") stringResource(R.string.wallpaper_online_market_auto) else it
                },
                s.bingMarket,
            ) { v -> actions.setTheme { it.copy(bingMarket = v) } }
        }
        SettingHint(stringResource(R.string.wallpaper_online_refresh))
        SettingChoices(
            listOf(
                org.librehu.launcher.data.OnlineRefresh.DAILY to stringResource(R.string.wallpaper_online_daily),
                org.librehu.launcher.data.OnlineRefresh.SIX_HOURS to stringResource(R.string.wallpaper_online_6h),
                org.librehu.launcher.data.OnlineRefresh.EACH_START to stringResource(R.string.wallpaper_online_start),
            ),
            s.onlineRefresh,
        ) { v -> actions.setTheme { it.copy(onlineRefresh = v) } }
        SettingSwitch(stringResource(R.string.wallpaper_online_caption), null, s.onlineCaption) { on ->
            actions.setTheme { it.copy(onlineCaption = on) }
        }
        SettingChoice(stringResource(R.string.wallpaper_online_now), false, actions.renewOnlineWallpaper)
        SettingHint(stringResource(R.string.wallpaper_online_hint))
    }
    if (w == WallpaperKind.SPECTRUM) {
        SettingHint(stringResource(R.string.spectrum_colors))
        SettingChoices(
            SpectrumPalette.entries.map {
                it to spectrumName(it)
            },
            s.spectrumPalette,
        ) { p -> actions.setTheme { it.copy(spectrumPalette = p) } }
        SettingSwitch(stringResource(R.string.spectrum_audio), stringResource(R.string.spectrum_audio_hint), s.spectrumAudio) { on ->
            if (on) actions.requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO))
            actions.setTheme { it.copy(spectrumAudio = on) }
        }
        if (s.spectrumAudio) {
            val status by SpectrumAudio.status.collectAsStateWithLifecycle()
            SettingHint(spectrumStatus(status))
        }
        SettingHint(stringResource(R.string.spectrum_credits))
    }
    if (gpuDrawn(w)) {
        SettingSwitch(stringResource(R.string.gpu_animations), stringResource(R.string.gpu_animations_hint), s.gpuAnimations) { on ->
            actions.setTheme { it.copy(gpuAnimations = on) }
        }
    }
    if (full) SettingHint(stringResource(R.string.wallpaper_hint))
}

@Composable
private fun spectrumName(p: SpectrumPalette): String =
    stringResource(
        when (p) {
            SpectrumPalette.ACCENT -> R.string.spectrum_accent
            SpectrumPalette.ICE -> R.string.spectrum_ice
            SpectrumPalette.FIRE -> R.string.spectrum_fire
            SpectrumPalette.LIME -> R.string.spectrum_lime
            SpectrumPalette.MAGENTA -> R.string.spectrum_magenta
            SpectrumPalette.CYAN -> R.string.spectrum_cyan
            SpectrumPalette.VIOLET -> R.string.spectrum_violet
        },
    )

@Composable
private fun spectrumStatus(st: SpectrumAudio.Status): String =
    when (st.kind) {
        SpectrumAudio.Kind.OFF -> stringResource(R.string.spectrum_status_off)
        SpectrumAudio.Kind.NO_PERMISSION -> stringResource(R.string.spectrum_status_permission)
        SpectrumAudio.Kind.ERROR -> stringResource(R.string.spectrum_status_error, st.detail)
        SpectrumAudio.Kind.LISTENING -> stringResource(R.string.spectrum_status_listening)
        SpectrumAudio.Kind.SILENT -> stringResource(R.string.spectrum_status_silent)
        SpectrumAudio.Kind.SOUND -> stringResource(R.string.spectrum_status_sound)
    }

// --- Lock screen -------------------------------------------------------------------------------------------------

@Composable
fun LockSettingsPage(actions: LauncherActions) {
    val store = LockStore.get(LocalContext.current)
    val s by store.settings.collectAsStateWithLifecycle()
    var pin by remember { mutableStateOf(s.pin) }
    SettingHint(stringResource(R.string.lock_hint))
    SettingSection(stringResource(R.string.lock_look))
    SettingChoices(
        listOf(LockLook.CLOCK to stringResource(R.string.lock_look_clock), LockLook.BLACK to stringResource(R.string.lock_look_black)),
        s.look,
    ) { l -> store.update { it.copy(look = l) } }
    SettingSection(stringResource(R.string.lock_pin))
    SettingText(stringResource(R.string.lock_pin_label), pin, KeyboardType.NumberPassword) { v ->
        pin = v.filter { it.isDigit() }.take(8)
        store.update { it.copy(pin = pin) }
    }
    SettingHint(stringResource(R.string.lock_pin_hint))
    SettingSwitch(stringResource(R.string.lock_toggle), stringResource(R.string.lock_toggle_hint), s.toggle) { on ->
        store.update {
            it.copy(toggle = on)
        }
    }
    SettingSwitch(stringResource(R.string.standby_pause), stringResource(R.string.standby_pause_hint), s.pauseMedia) { on ->
        store.update { it.copy(pauseMedia = on) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingChoice(stringResource(R.string.lock_now), false) { actions.power(PowerChoice.LOCK) }
    }
}

// --- Standby clock -----------------------------------------------------------------------------------------------

@Composable
fun StandbySettingsPage(
    actions: LauncherActions,
    full: Boolean = true,
) {
    val store = StandbyStore.get(LocalContext.current)
    val s by store.settings.collectAsStateWithLifecycle()
    SettingHint(stringResource(R.string.standby_hint))
    SettingSection(stringResource(R.string.standby_idle))
    SettingChoices(
        StandbySettings.IDLE_CHOICES.map { it to if (it == 0) stringResource(R.string.never) else stringResource(R.string.minutes, it) },
        s.idleMinutes,
    ) { m -> store.update { it.copy(idleMinutes = m) } }
    SettingSection(stringResource(R.string.standby_style))
    SettingChoices(
        listOf(
            ClockStyle.DIGITAL to stringResource(R.string.standby_digital),
            ClockStyle.ANALOG to stringResource(R.string.standby_analog),
        ),
        s.style,
    ) { st -> store.update { it.copy(style = st) } }
    SettingSwitch(stringResource(R.string.standby_seconds), null, s.showSeconds) { on -> store.update { it.copy(showSeconds = on) } }
    SettingSwitch(stringResource(R.string.standby_date), null, s.showDate) { on -> store.update { it.copy(showDate = on) } }
    if (full) {
        SettingSwitch(stringResource(R.string.standby_media), stringResource(R.string.standby_media_hint), s.showMedia) { on ->
            store.update { it.copy(showMedia = on) }
        }
        SettingSwitch(stringResource(R.string.standby_phone), stringResource(R.string.standby_phone_hint), s.showPhone) { on ->
            store.update { it.copy(showPhone = on) }
        }
        SettingSwitch(stringResource(R.string.standby_car_battery), stringResource(R.string.standby_car_battery_hint), s.showCarBattery) { on ->
            store.update { it.copy(showCarBattery = on) }
        }
        StandbyObdSettings(s) { change -> store.update(change) }
        SettingSwitch(stringResource(R.string.standby_accent), null, s.accentColor) { on -> store.update { it.copy(accentColor = on) } }
        SettingSwitch(stringResource(R.string.standby_pause), stringResource(R.string.standby_pause_hint), s.pauseMedia) { on ->
            store.update { it.copy(pauseMedia = on) }
        }
        SettingSwitch(stringResource(R.string.standby_shift), stringResource(R.string.standby_shift_hint), s.shift) { on ->
            store.update {
                it.copy(shift = on)
            }
        }
        SettingSection(stringResource(R.string.standby_brightness))
        SettingChoices(
            StandbySettings.BRIGHTNESS_CHOICES.map {
                it to if (it < 0) stringResource(R.string.standby_brightness_keep) else "${(it * 100).toInt()} %"
            },
            s.brightness,
        ) { b -> store.update { it.copy(brightness = b) } }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingChoice(stringResource(R.string.standby_show), false, actions.standby)
        SettingChoice(stringResource(R.string.standby_dream), false, actions.openDreamSettings)
    }
    SettingHint(stringResource(R.string.standby_dream_hint))
}

/** OBD values under the clock: the chosen ones in order (up, remove), adding from the list, line or tiles, names. */
@Composable
private fun StandbyObdSettings(
    s: StandbySettings,
    update: ((StandbySettings) -> StandbySettings) -> Unit,
) {
    var adding by remember { mutableStateOf(false) }
    SettingSection(stringResource(R.string.standby_obd))
    SettingHint(stringResource(R.string.standby_obd_hint))
    s.obdValues.forEachIndexed { i, key ->
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CarColors.SurfaceHigh).padding(start = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${i + 1}.  " + obdClockName(key), color = CarColors.Text, fontSize = CarText.Small, modifier = Modifier.weight(1f))
            if (i > 0) {
                IconButton(onClick = {
                    update { it.copy(obdValues = it.obdValues.toMutableList().apply { add(i - 1, removeAt(i)) }) }
                }) { Icon(Icons.Default.KeyboardArrowUp, stringResource(R.string.standby_obd_up), tint = CarColors.Text) }
            }
            IconButton(onClick = { update { it.copy(obdValues = it.obdValues - key) } }) {
                Icon(Icons.Default.Close, stringResource(R.string.standby_obd_remove), tint = CarColors.TextDim)
            }
        }
    }
    if (s.obdValues.size < StandbySettings.MAX_OBD) {
        Row { SettingChoice(stringResource(R.string.standby_obd_add), false) { adding = true } }
    }
    if (s.obdValues.isNotEmpty()) {
        SettingChoices(
            listOf(
                ObdClockStyle.LINE to stringResource(R.string.standby_obd_line),
                ObdClockStyle.TILES to stringResource(R.string.standby_obd_tiles),
            ),
            s.obdStyle,
        ) { st -> update { it.copy(obdStyle = st) } }
        SettingSwitch(stringResource(R.string.standby_obd_labels), null, s.obdLabels) { on -> update { it.copy(obdLabels = on) } }
    }
    if (adding) {
        val live = rememberObdLive()
        val choices = obdClockChoices(live).filter { it.first !in s.obdValues }
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text(stringResource(R.string.standby_obd_add)) },
            text = {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    items(choices.size) { n ->
                        val (key, name) = choices[n]
                        Text(
                            name + if (key.startsWith("car:")) "  (" + key.removePrefix("car:").substringBefore('/') + ")" else "",
                            color = CarColors.Text,
                            fontSize = CarText.Small,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        update { it.copy(obdValues = (it.obdValues + key).take(StandbySettings.MAX_OBD)) }
                                        adding = false
                                    }.padding(vertical = 12.dp, horizontal = 8.dp),
                        )
                    }
                    item { SettingHint(stringResource(R.string.standby_obd_car_hint)) }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { adding = false }) { Text(stringResource(android.R.string.cancel)) } },
        )
    }
}

// --- SOS ---------------------------------------------------------------------------------------------------------

/**
 * The car's name and description, kept by LibreHU-service and given to the other LibreHU apps (SOS screen, Android
 * Auto, CarPlay): typed once here (first setup) or in the service's Véhicule tab.
 */
@Composable
fun VehicleSettingsPage() {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val info by org.librehu.launcher.data.VehicleLink.info
        .collectAsStateWithLifecycle()
    var available by remember { mutableStateOf<Boolean?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        available =
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                org.librehu.launcher.data.VehicleLink.available(context).also {
                    if (it) {
                        org.librehu.launcher.data.VehicleLink
                            .refresh(context)
                    }
                }
            }
    }
    if (available == false) {
        SettingHint(stringResource(R.string.vehicle_no_service))
        return
    }
    val current = info ?: return
    var name by remember(current.name) { mutableStateOf(current.name) }
    var make by remember(current.make) { mutableStateOf(current.make) }
    var model by remember(current.model) { mutableStateOf(current.model) }
    var year by remember(current.year) { mutableStateOf(current.year) }
    var color by remember(current.color) { mutableStateOf(current.color) }
    var plate by remember(current.plate) { mutableStateOf(current.plate) }
    var fuel by remember(current.fuel) { mutableStateOf(current.fuel) }
    var side by remember(current.driverSide) { mutableStateOf(current.driverSide) }
    var saved by remember { mutableStateOf<Boolean?>(null) }
    SettingHint(stringResource(R.string.vehicle_hint))
    SettingText(stringResource(R.string.vehicle_name), name) { name = it.take(64) }
    SettingHint(stringResource(R.string.vehicle_name_hint))
    SettingText(stringResource(R.string.vehicle_make), make) { make = it.take(40) }
    SettingText(stringResource(R.string.vehicle_model), model) { model = it.take(40) }
    SettingText(stringResource(R.string.vehicle_year), year, KeyboardType.Number) { year = it.filter(Char::isDigit).take(4) }
    SettingText(stringResource(R.string.vehicle_color), color) { color = it.take(40) }
    SettingText(stringResource(R.string.vehicle_plate), plate) { plate = it.uppercase().take(16) }
    SettingText(stringResource(R.string.vehicle_fuel), fuel) { fuel = it.take(40) }
    SettingSection(stringResource(R.string.vehicle_driver_side))
    SettingChoices(
        listOf("left" to stringResource(R.string.vehicle_driver_left), "right" to stringResource(R.string.vehicle_driver_right)),
        side,
    ) { side = it }
    Row(verticalAlignment = Alignment.CenterVertically) {
        SettingChoice(stringResource(R.string.vehicle_save), true) {
            scope.launch {
                saved =
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        org.librehu.launcher.data.VehicleLink.write(
                            context,
                            mapOf(
                                "make" to make,
                                "model" to model,
                                "year" to year,
                                "color" to color,
                                "plate" to plate,
                                "fuel" to fuel,
                                "driver_side" to side,
                            ) + (if (name.isNotBlank() && name != current.name) mapOf("name" to name) else emptyMap()),
                        )
                    }
            }
        }
        Spacer(Modifier.width(16.dp))
        saved?.let { ok -> SettingHint(stringResource(if (ok) R.string.vehicle_saved else R.string.vehicle_not_saved)) }
    }
}

@Composable
fun SosSettingsPage(
    actions: LauncherActions,
    full: Boolean = true,
) {
    val context = LocalContext.current
    val store = SosStore.get(context)
    val s by store.settings.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Int?>(null) }
    SettingHint(stringResource(R.string.sos_hint))
    SettingText(stringResource(R.string.sos_number), s.number, KeyboardType.Phone) { v -> store.update { it.copy(number = v.trim()) } }
    SettingHint(stringResource(R.string.sos_number_hint))
    val ownNumber = remember { org.librehu.launcher.status.FindPhone.number(context) }
    SettingHint(
        if (ownNumber.isNotBlank()) stringResource(R.string.sos_own_number_settings, ownNumber) else stringResource(R.string.sos_own_number_none),
    )
    SettingSection(stringResource(R.string.sos_button))
    SettingSwitch(stringResource(R.string.sos_on_rail), null, s.onRail) { on -> store.update { it.copy(onRail = on) } }
    SettingSwitch(stringResource(R.string.sos_on_dashboard), null, s.onDashboard) { on -> store.update { it.copy(onDashboard = on) } }
    SettingSwitch(stringResource(R.string.sos_long_press), stringResource(R.string.sos_long_press_hint), s.longPress) { on ->
        store.update { it.copy(longPress = on) }
    }
    SettingHint(stringResource(R.string.sos_widget_info))
    SettingSection(stringResource(R.string.sos_countdown_title))
    SettingChoices(
        SosSettings.COUNTDOWN_CHOICES.map {
            it to
                if (it == 0) stringResource(R.string.sos_no_auto) else stringResource(R.string.seconds, it)
        },
        s.countdown,
    ) { c -> store.update { it.copy(countdown = c) } }
    SettingSection(stringResource(R.string.sos_contacts))
    s.contacts.forEachIndexed { i, c ->
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { editing = i }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(c.name.ifBlank { c.number }, color = CarColors.Text, fontSize = CarText.Small)
                Text(c.number, color = CarColors.TextDim, fontSize = CarText.Small)
            }
            Icon(
                Icons.Default.Delete,
                stringResource(R.string.remove),
                tint = CarColors.TextDim,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .clickable { store.update { st -> st.copy(contacts = st.contacts.filterIndexed { j, _ -> j != i }) } }
                        .padding(8.dp),
            )
        }
    }
    if (s.contacts.size < SosSettings.MAX_CONTACTS) {
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(CarColors.SurfaceHigh)
                .clickable { editing = -1 }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.Add, null, tint = CarColors.Accent)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.sos_add_contact), color = CarColors.Text, fontSize = CarText.Small)
        }
    }
    if (full) {
        SettingSection(stringResource(R.string.sos_info))
        SettingHint(stringResource(R.string.sos_info_hint))
        SettingText(stringResource(R.string.sos_owner), s.owner) { v -> store.update { it.copy(owner = v) } }
        SettingText(stringResource(R.string.sos_medical), s.medical) { v -> store.update { it.copy(medical = v) } }
        SettingText(stringResource(R.string.sos_vehicle), s.vehicle) { v -> store.update { it.copy(vehicle = v) } }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingChoice(stringResource(R.string.sos_permissions), false) {
            actions.requestPermissions(arrayOf(Manifest.permission.CALL_PHONE, Manifest.permission.ACCESS_FINE_LOCATION))
        }
        SettingChoice(stringResource(R.string.sos_test), false, actions.sosTest)
    }
    SettingHint(stringResource(R.string.sos_call_hint))

    editing?.let { i ->
        val initial = s.contacts.getOrNull(i) ?: SosContact("", "")
        ContactDialog(initial, onDismiss = { editing = null }) { c ->
            store.update { st ->
                st.copy(
                    contacts =
                        if (i >=
                            0
                        ) {
                            st.contacts.mapIndexed { j, old -> if (j == i) c else old }
                        } else {
                            st.contacts + c
                        },
                )
            }
            editing = null
        }
    }
}

@Composable
private fun ContactDialog(
    initial: SosContact,
    onDismiss: () -> Unit,
    onSave: (SosContact) -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var number by remember { mutableStateOf(initial.number) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sos_contact)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.sos_contact_name)) })
                OutlinedTextField(
                    number,
                    { number = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.sos_contact_number)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = number.isNotBlank(), onClick = { onSave(SosContact(name.trim(), number.trim())) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// --- General -----------------------------------------------------------------------------------------------------

@Composable
private fun GeneralSettings(actions: LauncherActions) {
    var confirmReset by remember { mutableStateOf(false) }
    val context = LocalContext.current
    var phoneNumber by remember {
        mutableStateOf(
            org.librehu.launcher.status.FindPhone
                .typedNumber(context),
        )
    }
    val detected =
        remember {
            org.librehu.launcher.status.FindPhone
                .detectedNumber(context)
        }
    SettingSection(stringResource(R.string.find_phone))
    SettingHint(stringResource(R.string.find_phone_hint))
    SettingText(
        if (detected.isNotEmpty()) {
            stringResource(
                R.string.find_phone_number_detected,
                detected,
            )
        } else {
            stringResource(R.string.find_phone_number)
        },
        phoneNumber,
        KeyboardType.Phone,
    ) { v ->
        phoneNumber = v.filter { it.isDigit() || it == '+' || it == ' ' }.take(20)
        org.librehu.launcher.status.FindPhone
            .setNumber(context, phoneNumber)
    }
    SettingSection(stringResource(R.string.setup_title))
    SettingHint(stringResource(R.string.setup_rerun_hint))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingChoice(stringResource(R.string.setup_rerun), false) { actions.show(Screen.SETUP) }
        SettingChoice(stringResource(R.string.setup_default_home), false, actions.openHomeSettings)
    }
    SettingSection(stringResource(R.string.backup_title))
    SettingHint(stringResource(R.string.backup_hint))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingChoice(stringResource(R.string.backup_export), false, actions.exportSettings)
        SettingChoice(stringResource(R.string.backup_import), false, actions.importSettings)
    }
    SettingSection(stringResource(R.string.reset))
    SettingChoice(stringResource(R.string.reset_all), false) { confirmReset = true }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(stringResource(R.string.reset_all)) },
            text = { Text(stringResource(R.string.reset_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmReset = false
                    actions.resetAll()
                }) { Text(stringResource(R.string.reset)) }
            },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// --- Building blocks (also used by the first start assistant) ----------------------------------------------------

/** Every app with a switch: off = hidden from the drawer (and the search). */
@Composable
private fun HiddenAppsDialog(
    apps: List<LauncherApp>,
    hidden: Set<String>,
    onChange: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sorted = remember(apps) { apps.sortedBy { it.label.lowercase() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarColors.Surface,
        title = { Text(stringResource(R.string.drawer_hidden_title), color = CarColors.Text) },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                items(sorted, key = { it.key }) { app ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = CAR_TARGET)
                            .carFocus()
                            .toggleable(value = app.key !in hidden, role = Role.Switch) { shown -> onChange(app.key, !shown) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(app.icon, null, Modifier.size(40.dp))
                        Spacer(Modifier.width(14.dp))
                        Text(app.label, color = CarColors.Text, fontSize = CarText.Small, modifier = Modifier.weight(1f))
                        Switch(
                            checked = app.key !in hidden,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(checkedTrackColor = CarColors.Accent, checkedThumbColor = CarColors.OnAccent),
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.drawer_hiding_done), color = CarColors.Accent) } },
    )
}

@Composable
fun SettingSection(title: String) {
    if (settingLook != SettingLook.MATERIAL) return StyledSection(title)
    Text(title, color = CarColors.Accent, fontSize = CarText.Small, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 12.dp))
}

@Composable
fun SettingHint(text: String) = HintText(text)

@Composable
fun SettingChoice(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    if (settingLook != SettingLook.MATERIAL) return StyledChoice(label, selected, onClick)
    Text(
        label,
        color = if (selected) CarColors.OnAccent else CarColors.Text,
        fontSize = CarText.Small,
        fontWeight = FontWeight.Medium,
        modifier =
            Modifier
                .heightIn(min = CAR_TARGET)
                .clip(RoundedCornerShape(50))
                .background(if (selected) CarColors.Accent else CarColors.SurfaceHigh)
                .carFocus(RoundedCornerShape(50))
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .wrapContentHeight(Alignment.CenterVertically),
    )
}

/**
 * The pages of the settings: one line of tabs that scrolls sideways, the open one underlined in the accent colour.
 * Not drawn like the choices of a setting (audit 05/12: same pills, on two lines, « where am I » read as « what I chose »).
 */
@Composable
fun <T> SettingTabs(
    tabs: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for ((value, label) in tabs) {
            val open = value == selected
            Column(
                Modifier
                    .heightIn(min = CAR_TARGET)
                    .clip(RoundedCornerShape(12.dp))
                    .carFocus(RoundedCornerShape(12.dp))
                    .selectable(selected = open, role = Role.Tab) { onSelect(value) }
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    label,
                    color = if (open) CarColors.Accent else CarColors.TextDim,
                    fontSize = 20.sp,
                    fontWeight = if (open) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
                Spacer(Modifier.height(6.dp))
                Box(Modifier.width(48.dp).height(3.dp).clip(RoundedCornerShape(50)).background(if (open) CarColors.Accent else Color.Transparent))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> SettingChoices(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((value, label) in options) SettingChoice(label, value == selected) { onSelect(value) }
    }
}

/** Directions' popup over the lock screen too ([PanelLayer]). */
@Composable
private fun TurnLockScreenSwitch(
    on: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val connected by PanelLayer.connected.collectAsStateWithLifecycle()

    /** With root at once; else Android's accessibility settings, when the user asked for them. */
    fun enable(openSettings: Boolean) {
        scope.launch {
            if (withContext(Dispatchers.IO) { PanelLayer.enableWithRoot(context) } || !openSettings) return@launch
            runCatching {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }
    SettingSwitch(stringResource(R.string.aa_turn_lock_screen), stringResource(R.string.aa_turn_lock_screen_hint), on) {
        onChange(it)
        if (it) enable(openSettings = false)
    }
    if (on && !connected) {
        SettingHint(stringResource(R.string.aa_turn_lock_permission, stringResource(R.string.aa_turn_lock_service)))
        SettingChoice(stringResource(R.string.setup_bridge_allow), true) { enable(openSettings = true) }
    }
}

@Composable
fun SettingSwitch(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    if (settingLook != SettingLook.MATERIAL) return StyledSwitch(title, subtitle, checked, onChange)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = CAR_TARGET)
                .clip(RoundedCornerShape(16.dp))
                .carFocus(RoundedCornerShape(16.dp))
                // One stop that says its state; the Switch only draws it (audit 05/12: two stops, line without state).
                .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
                .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = CarColors.Text, fontSize = CarText.Small)
            if (subtitle != null) HintText(subtitle)
        }
        Spacer(Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = CarColors.Accent, checkedThumbColor = CarColors.OnAccent),
        )
    }
}

/** Text setting, saved on each change. */
@Composable
fun SettingText(
    label: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Text,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Android Auto's decoder low-latency mode (Open Headunit LibreHU, `debug-video-low-latency`), for the full screen and
 * the dashboard card alike: read and written through the fork's settings commands. Hidden when the fork does not answer.
 */
@Composable
private fun AaLowLatencySwitch() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var on by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Boolean?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) { on = org.librehu.launcher.data.AndroidAutoLink.videoLowLatency(context) }
    val value = on ?: return
    SettingSwitch(stringResource(R.string.aa_low_latency), stringResource(R.string.aa_low_latency_hint), value) { v ->
        scope.launch { if (org.librehu.launcher.data.AndroidAutoLink.setVideoLowLatency(context, v)) on = v }
    }
}

/** Car stereo display animations offered as wallpapers. */
private val RETRO_SCENES =
    listOf(
        WallpaperKind.RETRO_DOLPHIN to R.string.wallpaper_retro_dolphin,
        WallpaperKind.RETRO_ANALYZER to R.string.wallpaper_retro_analyzer,
        WallpaperKind.RETRO_CASSETTE to R.string.wallpaper_retro_cassette,
        WallpaperKind.RETRO_ROAD to R.string.wallpaper_retro_road,
        WallpaperKind.RETRO_RALLY to R.string.wallpaper_retro_rally,
        WallpaperKind.RETRO_GALAXY to R.string.wallpaper_retro_galaxy,
        WallpaperKind.RETRO_DEMO to R.string.wallpaper_retro_demo,
    )

private val RAINBOW =
    listOf(
        androidx.compose.ui.graphics.Color.Red,
        androidx.compose.ui.graphics.Color.Yellow,
        androidx.compose.ui.graphics.Color.Green,
        androidx.compose.ui.graphics.Color.Cyan,
        androidx.compose.ui.graphics.Color.Blue,
        androidx.compose.ui.graphics.Color.Magenta,
        androidx.compose.ui.graphics.Color.Red,
    )

/**
 * The custom colour by its red, green and blue (0..255 each), with a preview and its hexadecimal value; saved when a
 * slider is let go (the theme, the apps and the retro display's pixels follow it).
 */
@Composable
private fun RgbPicker(
    argb: Int,
    onChange: (Int) -> Unit,
) {
    var r by remember(argb) { androidx.compose.runtime.mutableIntStateOf(android.graphics.Color.red(argb)) }
    var g by remember(argb) { androidx.compose.runtime.mutableIntStateOf(android.graphics.Color.green(argb)) }
    var b by remember(argb) { androidx.compose.runtime.mutableIntStateOf(android.graphics.Color.blue(argb)) }
    fun save() = onChange(android.graphics.Color.rgb(r, g, b))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(androidx.compose.ui.graphics.Color(r, g, b)),
        )
        Text(String.format("#%02X%02X%02X", r, g, b), color = CarColors.Text, fontSize = 20.sp)
    }
    for ((label, value, tint, set) in listOf(
        RgbChannel(stringResource(R.string.rgb_red), r, androidx.compose.ui.graphics.Color.Red) { v: Int -> r = v },
        RgbChannel(stringResource(R.string.rgb_green), g, androidx.compose.ui.graphics.Color.Green) { v: Int -> g = v },
        RgbChannel(stringResource(R.string.rgb_blue), b, androidx.compose.ui.graphics.Color.Blue) { v: Int -> b = v },
    )) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = CarColors.Text, fontSize = CarText.Small, modifier = Modifier.width(96.dp))
            androidx.compose.material3.Slider(
                value = value.toFloat(),
                onValueChange = { set(it.toInt()) },
                onValueChangeFinished = { save() },
                valueRange = 0f..255f,
                colors =
                    androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = tint,
                        activeTrackColor = tint,
                        inactiveTrackColor = CarColors.SurfaceHigh,
                    ),
                modifier = Modifier.weight(1f),
            )
            Text("$value", color = CarColors.TextDim, fontSize = CarText.Small, modifier = Modifier.width(48.dp))
        }
    }
}

private data class RgbChannel(
    val label: String,
    val value: Int,
    val tint: androidx.compose.ui.graphics.Color,
    val set: (Int) -> Unit,
)

/** Names of the key click sounds (KeyClick.SOUNDS), in the same order. */
internal val CLICK_LABELS =
    listOf(
        "soft_modern" to R.string.click_soft_modern,
        "synth_modern_b" to R.string.click_synth_modern_b,
        "synth_modern_c" to R.string.click_synth_modern_c,
        "aosp_effect_tick" to R.string.click_aosp_effect_tick,
        "aosp_keypress_standard" to R.string.click_aosp_keypress_standard,
        "kenney_tick_002" to R.string.click_kenney_tick_002,
        "kenney_click_001" to R.string.click_kenney_click_001,
        "soft_retro" to R.string.click_soft_retro,
        "synth_retro_b" to R.string.click_synth_retro_b,
        "synth_retro_c" to R.string.click_synth_retro_c,
        "kenney_select_003" to R.string.click_kenney_select_003,
        "kenney_toggle_004" to R.string.click_kenney_toggle_004,
        "kenney_bong_001" to R.string.click_kenney_bong_001,
        "soft_factory" to R.string.click_soft_factory,
        "synth_factory_b" to R.string.click_synth_factory_b,
        "synth_factory_c" to R.string.click_synth_factory_c,
        "aosp_keypress_spacebar" to R.string.click_aosp_keypress_spacebar,
        "kenney_toggle_001" to R.string.click_kenney_toggle_001,
        "kenney_click_005" to R.string.click_kenney_click_005,
        "kenney_switch_002" to R.string.click_kenney_switch_002,
        "soft_ambient" to R.string.click_soft_ambient,
        "synth_ambient_b" to R.string.click_synth_ambient_b,
        "synth_ambient_c" to R.string.click_synth_ambient_c,
        "kenney_glass_005" to R.string.click_kenney_glass_005,
        "kenney_glass_006" to R.string.click_kenney_glass_006,
        "kenney_select_005" to R.string.click_kenney_select_005,
    )
