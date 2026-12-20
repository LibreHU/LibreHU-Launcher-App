package org.librehu.launcher.ui

import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Eject
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.librehu.launcher.R
import org.librehu.launcher.data.AaState
import org.librehu.launcher.data.AndroidAutoLink
import org.librehu.launcher.data.AppsRepository
import org.librehu.launcher.data.DrawerSort
import org.librehu.launcher.data.LauncherApp
import org.librehu.launcher.data.LauncherPrefs
import org.librehu.launcher.data.MediaRepository
import org.librehu.launcher.data.NowPlaying
import org.librehu.launcher.data.RailPosition
import org.librehu.launcher.data.ThemeController
import org.librehu.launcher.data.ThemeSettings
import org.librehu.launcher.data.ThemeStore
import org.librehu.launcher.data.WallpaperKind
import org.librehu.launcher.data.WidgetHost
import org.librehu.launcher.sos.SosActivity
import org.librehu.launcher.sos.SosSettings
import org.librehu.launcher.sos.SosStore
import org.librehu.launcher.tpms.TpmsManager
import java.text.DateFormat
import java.util.Date

enum class Screen { HOME, APPS, SETTINGS, TPMS, OBD, SETUP, MEDIA, MENU }

class LauncherActions(
    val launch: (ComponentName) -> Unit,
    val togglePin: (String) -> Unit,
    val movePin: (String, Int) -> Unit,
    val show: (Screen) -> Unit,
    val volumeUp: () -> Unit,
    val volumeDown: () -> Unit,
    /** Current volume step and maximum, and setter (control center slider). */
    val volume: () -> Pair<Int, Int> = { 0 to 1 },
    val setVolume: (Int) -> Unit = {},
    /** Settings backup to a JSON file / restore from one (the launcher restarts after a restore). */
    val exportSettings: () -> Unit = {},
    val importSettings: () -> Unit = {},
    val mediaToggle: () -> Unit,
    val mediaNext: () -> Unit,
    val mediaPrevious: () -> Unit,
    val mediaSeek: (Long) -> Unit = {},
    val mediaEject: () -> Unit = {},
    val mediaOpen: () -> Unit,
    val grantMediaAccess: () -> Unit,
    val addWidget: (LauncherPrefs.Slot, ComponentName) -> Unit,
    val removeWidget: (LauncherPrefs.Slot) -> Unit,
    /** Widgets back to their usual sizes (Settings → Customisation). */
    val resetWidgetSizes: () -> Unit = {},
    val uninstall: (String) -> Unit,
    val forceStop: (String) -> Unit,
    val appInfo: (String) -> Unit,
    /** Own icon (image picked on the unit) and name for an app, and back to its own (app menu). */
    val pickAppIcon: (String) -> Unit = {},
    val renameApp: (String, String) -> Unit = { _, _ -> },
    val resetApp: (String) -> Unit = {},
    val setTheme: ((ThemeSettings) -> ThemeSettings) -> Unit,
    val pickImage: () -> Unit,
    val pickVideo: () -> Unit,
    val setWallpaper: (WallpaperKind) -> Unit,
    /** Internet wallpaper: a new picture now. */
    val renewOnlineWallpaper: () -> Unit = {},
    val chooseLiveWallpaper: () -> Unit,
    val resetAll: () -> Unit,
    /** Standby clock now. */
    val standby: () -> Unit,
    /** SOS screen (countdown before the emergency call). */
    val sos: () -> Unit,
    /** SOS screen without the countdown (settings). */
    val sosTest: () -> Unit,
    val requestPermissions: (Array<String>) -> Unit,
    /** Android screens: default home app, screen saver. */
    val openHomeSettings: () -> Unit,
    val openDreamSettings: () -> Unit,
    /** First start assistant: [finishSetup] marks it done. */
    val finishSetup: () -> Unit,
    /** Power menu choice (confirmed for restart / shut down). */
    val power: (PowerChoice) -> Unit,
    /** The head unit can restart through its MCU (asked when the menu opens: the bridge binds late). */
    val canResetSoc: () -> Boolean,
)

/** Car dashboard: shortcut rail on the left, dashboard or app grid on the right. */
@Composable
fun LauncherScreen(
    appsRepo: AppsRepository,
    prefs: LauncherPrefs,
    media: MediaRepository,
    widgets: WidgetHost,
    theme: ThemeStore,
    themeController: ThemeController,
    screen: Screen,
    actions: LauncherActions,
) {
    val apps by appsRepo.apps.collectAsStateWithLifecycle()
    val pins by prefs.pins.collectAsStateWithLifecycle()
    val slots by prefs.slots.collectAsStateWithLifecycle()
    val look by theme.settings.collectAsStateWithLifecycle()
    val sos by SosStore
        .get(LocalContext.current)
        .settings
        .collectAsStateWithLifecycle()
    var menuFor by remember { mutableStateOf<LauncherApp?>(null) }
    var confirmPower by remember { mutableStateOf<PowerChoice?>(null) }
    val byKey = apps.associateBy { it.key }
    val pinned = pins.mapNotNull { byKey[it] }
    val content: @Composable () -> Unit = {
        when (screen) {
            // MEDIA and MENU are the factory / ambient themes' own screens; elsewhere they are the dashboard.
            Screen.HOME, Screen.MEDIA, Screen.MENU -> HomePages(look.homePages) { page -> if (page == 0) Dashboard(prefs, media, widgets, actions, sos, look) else WidgetPage(page + 1, prefs, widgets, actions, look) }
            Screen.APPS -> AppGrid(apps, pins, look, actions) { menuFor = it }
            Screen.SETTINGS -> SettingsScreen(theme, themeController, actions, apps)
            Screen.TPMS -> TpmsScreen()
            Screen.OBD -> ObdScreen()
            Screen.SETUP -> Unit
        }
    }
    SideEffect { themedIcons.value = look.themedIcons }
    val factory = look.style == ThemeStyle.FACTORY
    val ambient = look.style == ThemeStyle.AMBIENT
    Box(modifier = Modifier.fillMaxSize()) {
        // The factory and ambient styles are black, unless the wallpaper is turned on for them (Settings → Wallpaper).
        val styleWallpaper = (factory || ambient) && look.hasWallpaper && look.style.name.lowercase() in look.styleWallpapers
        if ((!factory && !ambient) || styleWallpaper) Wallpaper(theme)
        when {
            screen == Screen.SETUP -> {
                SetupScreen(theme, themeController, actions)
            }

            // Factory screen theme: MENU of tiles, status bar and soft keys instead of the rail.
            factory -> {
                FactoryShell(screen, apps, pins, look, media, actions, onAppMenu = { menuFor = it }, wallpaper = styleWallpaper) { content() }
            }

            // Ambient screen theme: home pages of widgets, a menu of six tiles, a bar of buttons at the bottom.
            ambient -> {
                AmbientShell(screen, apps, pins, media, actions, onAppMenu = { menuFor = it }, widgets = widgets, slots = slots, wallpaper = styleWallpaper) { content() }
            }

            look.rail == RailPosition.BOTTOM -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                // Gap above the bar (it has a background now).
                                .padding(top = 12.dp, start = 12.dp, end = 12.dp, bottom = 12.dp),
                    ) { content() }
                    BottomRail(pinned, screen, actions, sos, look) { menuFor = it }
                }
            }

            else -> {
                MirrorRow(look.rightHandDrive, modifier = Modifier.fillMaxSize()) {
                    Rail(pinned, screen, actions, sos, look) { menuFor = it }
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(top = 12.dp, start = 12.dp, end = 12.dp, bottom = 12.dp),
                    ) { content() }
                }
            }
        }
        // Retro display styles at night: scan lines over the whole screen.
        if (CarColors.palette.scanLines) ScanLines(Modifier.fillMaxSize())
    }
    if (controlCenter.value) {
        ControlCenter(themeController, theme, actions, onPowerMenu = ::showPowerMenu) { controlCenter.value = false }
    }
    if (volumePanel.value) VolumePanel(actions) { volumePanel.value = false }
    menuFor?.let { app -> AppMenu(app, app.key in pins, app.key in look.hiddenApps, actions) { menuFor = null } }
    if (powerMenu.value) {
        PowerMenu(actions.canResetSoc(), onDismiss = { powerMenu.value = false }) { choice ->
            powerMenu.value = false
            if (choice == PowerChoice.LOCK || choice == PowerChoice.STANDBY) actions.power(choice) else confirmPower = choice
        }
    }
    confirmPower?.let { choice ->
        CarAlertDialog(
            onDismissRequest = { confirmPower = null },
            title = {
                Text(
                    stringResource(
                        when (choice) {
                            PowerChoice.SHUTDOWN -> R.string.power_shutdown
                            PowerChoice.MCU_RESET -> R.string.power_mcu_reset
                            else -> R.string.power_reboot
                        },
                    ),
                )
            },
            text = { Text(stringResource(if (choice == PowerChoice.MCU_RESET) R.string.power_mcu_confirm else R.string.power_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmPower = null
                    actions.power(choice)
                }) {
                    Text(
                        stringResource(
                            when (choice) {
                                PowerChoice.SHUTDOWN -> R.string.power_shutdown
                                PowerChoice.MCU_RESET -> R.string.power_mcu_reset
                                else -> R.string.power_reboot
                            },
                        ),
                        color = if (choice == PowerChoice.SHUTDOWN) androidx.compose.material3.MaterialTheme.colorScheme.error else androidx.compose.ui.graphics.Color.Unspecified,
                    )
                }
            },
            dismissButton = { TextButton(onClick = { confirmPower = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

// --- Rail --------------------------------------------------------------------------------------------------------

@Composable
private fun Rail(
    pinned: List<LauncherApp>,
    screen: Screen,
    actions: LauncherActions,
    sos: SosSettings,
    look: ThemeSettings,
    onMenu: (LauncherApp) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .width(104.dp)
                .fillMaxHeight()
                .background(
                    railBackground(look),
                    if (look.rightHandDrive) RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp) else RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                )
                .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        RailButton(Icons.Default.Dashboard, R.string.home, selected = screen == Screen.HOME) { actions.show(Screen.HOME) }
        LazyColumn(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            items(pinned, key = { it.key }) { app ->
                AppIcon(app, size = 64, onLongClick = { onMenu(app) }) {
                    actions.launch(app.component)
                }
            }
        }
        RailButton(Icons.Default.Apps, R.string.all_apps, selected = screen == Screen.APPS) { actions.show(Screen.APPS) }
        if (sos.onRail) SosButton(sos.longPress, 76, actions.sos)
        if (look.showVolume && look.volumeSingle) {
            SmallRailButton(Icons.AutoMirrored.Filled.VolumeUp, R.string.volume_panel) { volumePanel.value = true }
        } else if (look.showVolume) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SmallRailButton(Icons.AutoMirrored.Filled.VolumeDown, R.string.volume_down, RAIL_HALF, actions.volumeDown)
                SmallRailButton(Icons.AutoMirrored.Filled.VolumeUp, R.string.volume_up, RAIL_HALF, actions.volumeUp)
            }
        }
        if (look.showPhoneStatus) PhoneStatusView(compact = true, label = look.phoneLabel, batteryPercent = look.phoneBatteryPercent)
        // GPS on its own line: « 12 sat. » at 20 sp no longer fits beside the power key in the 104 dp rail.
        if (look.showGps) GpsStatusView { actions.requestPermissions(GPS_PERMISSIONS) }
        if (look.showPower) SmallRailButton(Icons.Default.PowerSettingsNew, R.string.power_title) { powerMenu.value = true }
        LimitChip()
        WeatherChip()
        Clock(onClick = { controlCenter.value = true }, onLongClick = actions.standby)
    }
}

/** The rail laid out along the bottom edge (Settings → Customisation). */
@Composable
private fun BottomRail(
    pinned: List<LauncherApp>,
    screen: Screen,
    actions: LauncherActions,
    sos: SosSettings,
    look: ThemeSettings,
    onMenu: (LauncherApp) -> Unit,
) {
    MirrorRow(
        look.rightHandDrive,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .background(railBackground(look), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RailButton(Icons.Default.Dashboard, R.string.home, selected = screen == Screen.HOME) { actions.show(Screen.HOME) }
        LazyRow(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            // Mirrored: the first shortcuts next to the home button, on the right.
            reverseLayout = look.rightHandDrive,
        ) {
            items(pinned, key = { it.key }) { app ->
                AppIcon(app, size = 64, onLongClick = { onMenu(app) }) {
                    actions.launch(app.component)
                }
            }
        }
        RailButton(Icons.Default.Apps, R.string.all_apps, selected = screen == Screen.APPS) { actions.show(Screen.APPS) }
        if (sos.onRail) SosButton(sos.longPress, 76, actions.sos)
        if (look.showVolume && look.volumeSingle) {
            SmallRailButton(Icons.AutoMirrored.Filled.VolumeUp, R.string.volume_panel) { volumePanel.value = true }
        } else if (look.showVolume) {
            SmallRailButton(Icons.AutoMirrored.Filled.VolumeDown, R.string.volume_down, onClick = actions.volumeDown)
            SmallRailButton(Icons.AutoMirrored.Filled.VolumeUp, R.string.volume_up, onClick = actions.volumeUp)
        }
        if (look.showPhoneStatus) PhoneStatusView(compact = false, label = look.phoneLabel, batteryPercent = look.phoneBatteryPercent)
        if (look.showGps) GpsStatusView { actions.requestPermissions(GPS_PERMISSIONS) }
        if (look.showPower) SmallRailButton(Icons.Default.PowerSettingsNew, R.string.power_title) { powerMenu.value = true }
        LimitChip()
        WeatherChip()
        Clock(onClick = { controlCenter.value = true }, onLongClick = actions.standby)
    }
}

/** Shortcut bar background: the theme's surface at the chosen opacity (Settings → Customisation). */
private fun railBackground(look: ThemeSettings): Color = CarColors.Surface.copy(alpha = look.railOpacity.coerceIn(0, 100) / 100f)

/**
 * A row laid out from the right when [mirror] (right-hand drive, Settings → Customisation), its children drawn as
 * usual: only the row's layout direction is turned round.
 */
@Composable
private fun MirrorRow(
    mirror: Boolean,
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    content: @Composable RowScope.() -> Unit,
) {
    val dir = LocalLayoutDirection.current
    val rowDir = if (!mirror) dir else if (dir == LayoutDirection.Ltr) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides rowDir) {
        Row(modifier, horizontalArrangement, verticalAlignment) {
            CompositionLocalProvider(LocalLayoutDirection provides dir) { content() }
        }
    }
}

/** Power menu visible (opened from the rail, the control center or org.librehu.action.POWER_MENU). */
private val powerMenu = mutableStateOf(false)

/** Control center visible (touch on the rail clock). */
private val controlCenter = mutableStateOf(false)

/** The volume panel of the single rail volume button. */
private val volumePanel = mutableStateOf(false)

/** Opens the power menu (front panel touch key through org.librehu.action.POWER_MENU). */
fun showPowerMenu() {
    controlCenter.value = false
    powerMenu.value = true
}

/** Red SOS button; with [longPress], a short touch only says to hold it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SosButton(
    longPress: Boolean,
    size: Int,
    onSos: () -> Unit,
) {
    val context = LocalContext.current
    Box(
        modifier =
            Modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(SosActivity.SOS_RED)
                .combinedClickable(
                    onClick = { if (longPress) Toast.makeText(context, R.string.sos_hold, Toast.LENGTH_SHORT).show() else onSos() },
                    onLongClick = onSos,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Text(stringResource(R.string.sos), color = Color.White, fontSize = (size / 3.5).sp, fontWeight = FontWeight.Bold)
    }
}

/** Rail clock; a touch opens the control center, a long touch the standby clock. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Clock(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000L * (60 - (System.currentTimeMillis() / 1000) % 60))
        }
    }
    Text(
        android.text.format.DateFormat
            .getTimeFormat(context)
            .format(now),
        color = CarColors.Text,
        fontSize = 22.sp,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center,
        modifier =
            Modifier
                .heightIn(min = CAR_TARGET)
                .clip(RoundedCornerShape(12.dp))
                .carFocus(RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClickLabel = stringResource(R.string.control_center_open),
                    onLongClickLabel = stringResource(R.string.standby_open),
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ).padding(horizontal = 6.dp, vertical = 4.dp)
                .wrapContentHeight(Alignment.CenterVertically),
    )
}

@Composable
private fun RailButton(
    icon: ImageVector,
    label: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    // 76 dp to touch, the 64 dp disc drawn inside (audit 05/12: 64 dp).
    Box(
        modifier =
            Modifier
                .size(CAR_TARGET)
                .clip(CircleShape)
                .carFocus(CircleShape)
                .carSelected(selected)
                .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(64.dp).clip(CircleShape).background(if (selected) CarColors.Accent else CarColors.SurfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, stringResource(label), tint = if (selected) CarColors.OnAccent else CarColors.Text, modifier = Modifier.size(32.dp))
        }
    }
}

/** Half the 104 dp side rail, for two keys side by side (76 dp high). */
private val RAIL_HALF = 50.dp

@Composable
private fun SmallRailButton(
    icon: ImageVector,
    label: Int,
    width: androidx.compose.ui.unit.Dp = CAR_TARGET,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(width = width, height = CAR_TARGET)
                .clip(CircleShape)
                .carFocus(CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, stringResource(label), tint = CarColors.Text, modifier = Modifier.size(30.dp))
    }
}

/** LibreHU apps' icons in the theme colours (Settings → Customisation). */
private val themedIcons = mutableStateOf(true)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppIcon(
    app: LauncherApp,
    size: Int,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(maxOf(size.dp, CAR_TARGET))
            .clip(CircleShape)
            .carFocus(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        contentAlignment = Alignment.Center,
    ) {
        AppIconImage(app, size, Modifier.size(size.dp).clip(CircleShape))
    }
}

/** The app icon, or for LibreHU apps their glyph on the accent colour (follows the theme live). */
@Composable
private fun AppIconImage(
    app: LauncherApp,
    size: Int,
    modifier: Modifier,
) {
    val glyph = app.glyph
    if (glyph != null && themedIcons.value) {
        Box(modifier.background(CarColors.Accent), contentAlignment = Alignment.Center) {
            Image(
                glyph,
                contentDescription = app.label,
                colorFilter = ColorFilter.tint(CarColors.OnAccent),
                modifier = Modifier.size((size * app.glyphScale).dp),
            )
        }
    } else {
        Image(app.icon, contentDescription = app.label, modifier = modifier)
    }
}

// --- Home pages ----------------------------------------------------------------------------------------------------

/** The dashboard, then [count] - 1 pages of widgets, swiped sideways, with dots under them when there are several. */
@Composable
private fun HomePages(
    count: Int,
    content: @Composable (page: Int) -> Unit,
) {
    if (count <= 1) {
        content(0)
        return
    }
    val pager = androidx.compose.foundation.pager.rememberPagerState { count }
    Column(Modifier.fillMaxSize()) {
        androidx.compose.foundation.pager.HorizontalPager(
            state = pager,
            pageSpacing = 16.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { page -> content(page) }
        Row(
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            repeat(count) { i ->
                Box(
                    Modifier
                        .padding(horizontal = 5.dp)
                        .size(if (i == pager.currentPage) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(if (i == pager.currentPage) CarColors.Accent else CarColors.TextDim.copy(alpha = 0.5f)),
                )
            }
        }
    }
}

/** Home page [page] (2 to 4): four widget slots, two by two. */
@Composable
private fun WidgetPage(
    page: Int,
    prefs: LauncherPrefs,
    widgets: WidgetHost,
    actions: LauncherActions,
    look: ThemeSettings,
) {
    val slots by prefs.slots.collectAsStateWithLifecycle()
    val sizes = widgetSizes(prefs, look)
    val pageSlots = LauncherPrefs.Slot.ofPage(page)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        for (row in pageSlots.chunked(2)) {
            val height = LauncherPrefs.Slot.size(sizes, LauncherPrefs.Slot.heightKey(row.first()))
            MirrorRow(look.rightHandDrive, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(height).fillMaxWidth()) {
                for (slot in row) {
                    WidgetSlot(
                        slot = slot,
                        appWidgetId = slots[slot] ?: LauncherPrefs.NO_WIDGET,
                        widgets = widgets,
                        actions = actions,
                        modifier = Modifier.weight(LauncherPrefs.Slot.size(sizes, LauncherPrefs.Slot.widthKey(slot))).fillMaxHeight(),
                        layout = slotLayout(slot, prefs, look, sizes),
                    ) { pick -> EmptySlot(Icons.Default.Widgets, stringResource(R.string.add_widget)) { pick() } }
                }
            }
        }
    }
}

// --- Dashboard ---------------------------------------------------------------------------------------------------

@Composable
private fun Dashboard(
    prefs: LauncherPrefs,
    media: MediaRepository,
    widgets: WidgetHost,
    actions: LauncherActions,
    sos: SosSettings,
    look: ThemeSettings,
) {
    val slots by prefs.slots.collectAsStateWithLifecycle()
    val sizes = widgetSizes(prefs, look)
    val main = LauncherPrefs.Slot.MAIN
    val side = LauncherPrefs.Slot.SIDE
    MirrorRow(look.rightHandDrive, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        WidgetSlot(
            slot = main,
            appWidgetId = slots[main] ?: LauncherPrefs.NO_WIDGET,
            widgets = widgets,
            actions = actions,
            modifier = Modifier.weight(LauncherPrefs.Slot.size(sizes, LauncherPrefs.Slot.widthKey(main))).fillMaxHeight(),
            layout = slotLayout(main, prefs, look, sizes),
        ) { WelcomeCard() }
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
            val aa by AndroidAutoLink.state.collectAsStateWithLifecycle()
            if (aa.active && look.aaLiveVideo && aa.state == "projecting") {
                AndroidAutoVideoCard(Modifier.fillMaxWidth())
            } else if (aa.active) {
                AndroidAutoCard(aa, Modifier.weight(0.8f).fillMaxWidth())
            }
            MediaCard(media, actions, Modifier.weight(1f).fillMaxWidth())
            val tpmsSettings by TpmsManager
                .get(LocalContext.current)
                .settings
                .collectAsStateWithLifecycle()
            if (tpmsSettings.on && tpmsSettings.enabled) TpmsCard(Modifier.weight(0.9f).fillMaxWidth()) { actions.show(Screen.TPMS) }
            if (sos.onDashboard) SosCard(sos, actions, Modifier.weight(0.6f).fillMaxWidth())
            WidgetSlot(
                slot = side,
                appWidgetId = slots[side] ?: LauncherPrefs.NO_WIDGET,
                widgets = widgets,
                actions = actions,
                modifier = Modifier.weight(LauncherPrefs.Slot.size(sizes, LauncherPrefs.Slot.heightKey(side))).fillMaxWidth(),
                layout = slotLayout(side, prefs, look, sizes),
            ) { pick ->
                val fm = widgets.fmWidget()
                EmptySlot(
                    if (fm != null) Icons.Default.Radio else Icons.Default.Widgets,
                    stringResource(if (fm != null) R.string.add_radio_widget else R.string.add_widget),
                ) { if (fm != null) actions.addWidget(LauncherPrefs.Slot.SIDE, fm) else pick() }
            }
        }
    }
}

/**
 * Android Auto (Open Headunit) running: its state, the next maneuver of the navigation (Open Headunit LibreHU), show
 * and disconnect. A touch brings the projection back.
 */
@Composable
private fun AndroidAutoCard(
    aa: AaState,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val maneuver by AndroidAutoLink.maneuver.collectAsStateWithLifecycle()
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(28.dp))
                .background(CarColors.Surface)
                .clickable { AndroidAutoLink.show(context) }
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val m = maneuver
        Icon(
            when (m?.side) {
                1 -> Icons.Default.TurnLeft
                2 -> Icons.Default.TurnRight
                else -> if (m != null) Icons.Default.Navigation else Icons.Default.Smartphone
            },
            contentDescription = null,
            tint = CarColors.Accent,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            if (m != null) {
                Text(
                    listOf(distance(m.distanceMeters), m.action).filter { it.isNotEmpty() }.joinToString(" · "),
                    color = CarColors.Text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOf(
                        m.road,
                        m.arrival
                            .takeIf { it.isNotEmpty() }
                            ?.let { "→ $it" }
                            .orEmpty(),
                    ).filter { it.isNotEmpty() }
                        .joinToString(" · ")
                        .ifEmpty { stringResource(R.string.aa_card_title) },
                    color = CarColors.TextDim,
                    fontSize = CarText.Small,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(stringResource(R.string.aa_card_title), color = CarColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Text(
                    stringResource(
                        when (aa.state) {
                            "projecting" -> R.string.aa_card_projecting
                            "connected" -> R.string.aa_card_connected
                            else -> R.string.aa_card_connecting
                        },
                    ) + if (aa.transport == "usb" || aa.transport == "wifi") " · " + aa.transport.uppercase() else "",
                    color = CarColors.TextDim,
                    fontSize = CarText.Small,
                    maxLines = 1,
                )
            }
        }
        IconButton(onClick = { AndroidAutoLink.disconnect(context) }) {
            Icon(Icons.Default.LinkOff, stringResource(R.string.aa_card_disconnect), tint = CarColors.TextDim)
        }
    }
}

/**
 * Android Auto's picture, live and touchable, in a 16:9 card (experimental, Open Headunit LibreHU): the card's surface
 * goes to its decoder while the projection screen is not shown. Full screen and disconnect buttons over it.
 */
@Composable
private fun AndroidAutoVideoCard(modifier: Modifier) {
    val context = LocalContext.current
    val video = remember { org.librehu.launcher.data.AaVideo(context) }
    DisposableEffect(Unit) { onDispose { video.detach() } }
    Box(
        modifier
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(28.dp))
            .background(androidx.compose.ui.graphics.Color.Black),
    ) {
        androidx.compose.ui.viewinterop.AndroidView(
            factory = { c ->
                android.view.SurfaceView(c).apply {
                    holder.addCallback(
                        object : android.view.SurfaceHolder.Callback {
                            override fun surfaceCreated(h: android.view.SurfaceHolder) = video.attach(h.surface)

                            override fun surfaceChanged(
                                h: android.view.SurfaceHolder,
                                format: Int,
                                width: Int,
                                height: Int,
                            ) = Unit

                            override fun surfaceDestroyed(h: android.view.SurfaceHolder) = video.detach()
                        },
                    )
                    @android.annotation.SuppressLint("ClickableViewAccessibility")
                    setOnTouchListener { v, e ->
                        if (v.width > 0 && v.height > 0) video.touch(e.actionMasked, e.x / v.width, e.y / v.height)
                        true
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        Row(Modifier.align(Alignment.TopEnd).padding(6.dp)) {
            IconButton(onClick = { AndroidAutoLink.show(context) }) {
                Icon(Icons.Default.Fullscreen, stringResource(R.string.aa_card_fullscreen), tint = androidx.compose.ui.graphics.Color.White)
            }
            IconButton(onClick = { AndroidAutoLink.disconnect(context) }) {
                Icon(Icons.Default.LinkOff, stringResource(R.string.aa_card_disconnect), tint = androidx.compose.ui.graphics.Color.White)
            }
        }
    }
}

/** 350 m, 1.2 km. */
private fun distance(meters: Int): String =
    when {
        meters < 0 -> ""
        meters < 1000 -> "${(meters / 10) * 10} m"
        else -> String.format(java.util.Locale.getDefault(), "%.1f km", meters / 1000f)
    }

/** Dashboard SOS card: the button and who will be called. */
@Composable
private fun SosCard(
    sos: SosSettings,
    actions: LauncherActions,
    modifier: Modifier,
) {
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(28.dp))
                .background(CarColors.Surface)
                .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SosButton(sos.longPress, 72, actions.sos)
        Spacer(Modifier.width(16.dp))
        Column {
            Text(
                stringResource(R.string.sos_card_title, sos.number),
                color = CarColors.Text,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                stringResource(if (sos.longPress) R.string.sos_hold else R.string.sos_tap),
                color = CarColors.TextDim,
                fontSize = CarText.Small,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Big clock and date, shown until a widget is placed in the main slot. */
@Composable
private fun WelcomeCard() {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000L * (60 - (System.currentTimeMillis() / 1000) % 60))
        }
    }
    val context = LocalContext.current
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(32.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            android.text.format.DateFormat
                .getTimeFormat(context)
                .format(now),
            color = CarColors.Text,
            fontSize = 96.sp,
            fontWeight = FontWeight.Light,
        )
        Text(DateFormat.getDateInstance(DateFormat.FULL).format(now), color = CarColors.TextDim, fontSize = 24.sp)
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.main_slot_hint), color = CarColors.TextDim, fontSize = CarText.Small)
    }
}

/**
 * A dashboard card holding an app widget. Empty: [empty] content (gets a "pick a widget" callback).
 * Filled: the widget, with a small edit button to replace or remove it.
 */
@Composable
private fun WidgetSlot(
    slot: LauncherPrefs.Slot,
    appWidgetId: Int,
    widgets: WidgetHost,
    actions: LauncherActions,
    modifier: Modifier,
    layout: SlotLayout? = null,
    empty: @Composable (pick: () -> Unit) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    val hostView = remember(appWidgetId) { if (appWidgetId >= 0) widgets.createView(appWidgetId) else null }
    val density = LocalDensity.current.density
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(28.dp))
                .background(CarColors.Surface)
                // The widget's size (dp) in its options: apps lay their content out for it (cut texts, OBD dashboard).
                .onSizeChanged { px ->
                    val w = (px.width / density).toInt()
                    val h = (px.height / density).toInt()
                    @Suppress("DEPRECATION")
                    if (w > 0 && h > 0) hostView?.updateAppWidgetSize(null, w, h, w, h)
                },
    ) {
        if (hostView != null) {
            // AndroidView only calls its factory once: without key(), a replaced widget kept showing the old view
            // until the screen was rebuilt (opening the app drawer).
            key(appWidgetId) { AndroidView(factory = { hostView }, modifier = Modifier.fillMaxSize()) }
            // LibreHU-service's rear view widget: the camera stream drawn by the launcher over it.
            if (hostView.appWidgetInfo?.provider == REAR_WIDGET) key(appWidgetId) { RearLive(Modifier.fillMaxSize()) }
            EditButton { editing = true }
        } else {
            Box(Modifier.fillMaxSize().clickable { picking = true }) { empty { picking = true } }
            // An empty slot can be resized and moved too when the layout may be changed.
            if (layout != null) EditButton { editing = true }
        }
    }
    if (editing) {
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text(stringResource(R.string.edit_widget)) },
            text =
                layout?.let {
                    {
                        SlotLayoutEditor(it) { editing = false }
                    }
                },
            confirmButton = {
                TextButton(onClick = {
                    editing = false
                    picking = true
                }) { Text(stringResource(if (hostView != null) R.string.replace else R.string.add_widget)) }
            },
            dismissButton = {
                if (hostView != null) {
                    TextButton(onClick = {
                        editing = false
                        actions.removeWidget(slot)
                    }) { Text(stringResource(R.string.remove)) }
                }
            },
        )
    }
    if (picking) {
        WidgetPicker(widgets, onDismiss = { picking = false }) { provider ->
            picking = false
            actions.addWidget(slot, provider)
        }
    }
}

/** The small round edit button in a widget slot's corner. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.EditButton(onClick: () -> Unit) {
    Box(
        modifier =
            Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(CarColors.SurfaceHigh)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Default.Edit, stringResource(R.string.edit_widget), tint = CarColors.TextDim, modifier = Modifier.size(20.dp))
    }
}

/** The sizes set by hand when the widget layout may be changed (Settings → Customisation), else none (usual sizes). */
@Composable
private fun widgetSizes(
    prefs: LauncherPrefs,
    look: ThemeSettings,
): Map<String, Float> {
    val sizes by prefs.sizes.collectAsStateWithLifecycle()
    return if (look.widgetLayout) sizes else emptyMap()
}

/** A slot's size and place, changed from its edit dialog: width / height (null when it has none), previous / next slot. */
private class SlotLayout(
    val width: Float?,
    val height: Float?,
    val setWidth: (Float) -> Unit,
    val setHeight: (Float) -> Unit,
    val previous: (() -> Unit)?,
    val next: (() -> Unit)?,
)

private fun slotLayout(
    slot: LauncherPrefs.Slot,
    prefs: LauncherPrefs,
    look: ThemeSettings,
    sizes: Map<String, Float>,
): SlotLayout? {
    if (!look.widgetLayout) return null
    val order = LauncherPrefs.Slot.shown(look.homePages)
    val i = order.indexOf(slot)
    val w = LauncherPrefs.Slot.widthKey(slot)
    val h = LauncherPrefs.Slot.heightKey(slot)
    return SlotLayout(
        width = w?.let { LauncherPrefs.Slot.size(sizes, it) },
        height = h?.let { LauncherPrefs.Slot.size(sizes, it) },
        setWidth = { v -> w?.let { prefs.setSize(it, v) } },
        setHeight = { v -> h?.let { prefs.setSize(it, v) } },
        previous = order.getOrNull(i - 1)?.let { { prefs.swap(slot, it) } },
        next = order.getOrNull(i + 1)?.let { { prefs.swap(slot, it) } },
    )
}

/** Width, height (the row's on the widget pages) and moving to the previous / next slot; [done] after a move. */
@Composable
private fun SlotLayoutEditor(
    layout: SlotLayout,
    done: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        layout.width?.let { w ->
            Text(stringResource(R.string.widget_width), color = CarColors.Text)
            Slider(value = w, onValueChange = layout.setWidth, valueRange = MIN_SIZE..MAX_SIZE)
        }
        layout.height?.let { h ->
            Text(stringResource(R.string.widget_height), color = CarColors.Text)
            Slider(value = h, onValueChange = layout.setHeight, valueRange = MIN_SIZE..MAX_SIZE)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(enabled = layout.previous != null, onClick = {
                layout.previous?.invoke()
                done()
            }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.widget_move_previous))
            }
            TextButton(enabled = layout.next != null, onClick = {
                layout.next?.invoke()
                done()
            }) {
                Text(stringResource(R.string.widget_move_next))
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private const val MIN_SIZE = 0.5f
private const val MAX_SIZE = 3f

@Composable
private fun EmptySlot(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .clickable(onClick = onClick)
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = CarColors.Accent, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text(label, color = CarColors.Text, fontSize = CarText.Small, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun WidgetPicker(
    widgets: WidgetHost,
    onDismiss: () -> Unit,
    onPick: (ComponentName) -> Unit,
) {
    val context = LocalContext.current
    val providers: List<AppWidgetProviderInfo> = remember { widgets.providers.sortedBy { it.loadLabel(context.packageManager) } }
    CarAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_widget)) },
        text = {
            LazyColumn(modifier = Modifier.height(420.dp)) {
                items(providers, key = { it.provider.flattenToString() }) { p ->
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { onPick(p.provider) }
                                .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val icon = remember(p) { runCatching { p.loadIcon(context, 0)?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull() }
                        if (icon != null) Image(icon, null, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(p.loadLabel(context.packageManager), color = CarColors.Text, fontSize = CarText.Small)
                            val appLabel =
                                remember(p) {
                                    runCatching {
                                        val pm = context.packageManager
                                        pm.getApplicationLabel(pm.getApplicationInfo(p.provider.packageName, 0)).toString()
                                    }.getOrDefault(p.provider.packageName)
                                }
                            Text(appLabel, color = CarColors.TextDim, fontSize = CarText.Small)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// --- Media -------------------------------------------------------------------------------------------------------

@Composable
private fun MediaCard(
    media: MediaRepository,
    actions: LauncherActions,
    modifier: Modifier,
) {
    val access by media.hasAccess.collectAsStateWithLifecycle()
    val np by media.nowPlaying.collectAsStateWithLifecycle()
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(28.dp))
                .background(CarColors.Surface)
                .clickable { if (access) actions.mediaOpen() else actions.grantMediaAccess() }
                .padding(20.dp),
    ) {
        when {
            !access -> {
                Hint(Icons.Default.MusicNote, stringResource(R.string.media_access))
            }

            np == null -> {
                Hint(Icons.Default.MusicNote, stringResource(R.string.nothing_playing))
            }

            else -> {
                NowPlayingContent(np!!, actions)
            }
        }
    }
}

@Composable
private fun NowPlayingContent(
    np: NowPlaying,
    actions: LauncherActions,
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val art = remember(np.art) { np.art?.asImageBitmap() }
            if (art != null) {
                Image(
                    art,
                    null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)),
                )
            } else {
                Box(
                    Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(CarColors.SurfaceHigh),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.MusicNote, null, tint = CarColors.TextDim, modifier = Modifier.size(36.dp)) }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    np.title,
                    color = CarColors.Text,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(np.subtitle, color = CarColors.TextDim, fontSize = CarText.Small, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (np.durationMs > 0) SeekBar(np, actions.mediaSeek)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            MediaButton(Icons.Default.SkipPrevious, R.string.previous, false, actions.mediaPrevious)
            MediaButton(if (np.playing) Icons.Default.Pause else Icons.Default.PlayArrow, R.string.play_pause, true, actions.mediaToggle)
            MediaButton(Icons.Default.SkipNext, R.string.next, false, actions.mediaNext)
            if (np.canEject) MediaButton(Icons.Default.Eject, R.string.eject, false, actions.mediaEject)
        }
    }
}

/** Position of the track, draggable when the app accepts seeking; elapsed and total time under it. */
@Composable
private fun SeekBar(
    np: NowPlaying,
    onSeek: (Long) -> Unit,
) {
    var position by remember { mutableLongStateOf(np.positionNow()) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    // Once a second while playing: no recomposition at frame rate for a clock.
    LaunchedEffect(np) {
        position = np.positionNow()
        while (np.playing) {
            delay(1000L - position % 1000L)
            position = np.positionNow()
        }
    }
    val duration = np.durationMs.toFloat()
    val shown = dragging ?: (position / duration).coerceIn(0f, 1f)
    Column(Modifier.fillMaxWidth()) {
        Slider(
            value = shown,
            onValueChange = { if (np.canSeek) dragging = it },
            onValueChangeFinished = {
                dragging?.let { f ->
                    val target = (f * duration).toLong()
                    onSeek(target)
                    position = target
                }
                dragging = null
            },
            enabled = np.canSeek,
            colors =
                SliderDefaults.colors(
                    thumbColor = CarColors.Accent,
                    activeTrackColor = CarColors.Accent,
                    inactiveTrackColor = CarColors.SurfaceHigh,
                    disabledThumbColor = CarColors.TextDim,
                    disabledActiveTrackColor = CarColors.TextDim,
                    disabledInactiveTrackColor = CarColors.SurfaceHigh,
                ),
            modifier = Modifier.fillMaxWidth().height(32.dp),
        )
        Row(Modifier.fillMaxWidth()) {
            Text(formatTime((shown * duration).toLong()), color = CarColors.TextDim, fontSize = CarText.Small)
            Spacer(Modifier.weight(1f))
            Text(formatTime(np.durationMs), color = CarColors.TextDim, fontSize = CarText.Small)
        }
    }
}

private fun formatTime(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

@Composable
private fun MediaButton(
    icon: ImageVector,
    label: Int,
    accent: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(if (accent) 64.dp else 56.dp)
                .clip(CircleShape)
                .background(if (accent) CarColors.Accent else CarColors.SurfaceHigh)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, stringResource(label), tint = if (accent) CarColors.OnAccent else CarColors.Text, modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun Hint(
    icon: ImageVector,
    text: String,
) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = CarColors.Accent, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(8.dp))
        Text(text, color = CarColors.TextDim, fontSize = CarText.Small, textAlign = TextAlign.Center)
    }
}

// --- App grid ----------------------------------------------------------------------------------------------------

@Composable
private fun AppGrid(
    apps: List<LauncherApp>,
    pins: List<String>,
    look: ThemeSettings,
    actions: LauncherActions,
    onMenu: (LauncherApp) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    // Hiding mode: every app shown, a touch hides it from the drawer or shows it again.
    var hiding by rememberSaveable { mutableStateOf(false) }
    val shown =
        remember(apps, pins, look.drawerSort, look.hiddenApps, query, showHidden, hiding) {
            val q = query.trim()
            val visible =
                apps.filter {
                    (showHidden || hiding || it.key !in look.hiddenApps) && (q.isEmpty() || it.label.contains(q, ignoreCase = true))
                }
            when (look.drawerSort) {
                DrawerSort.NAME -> visible.sortedBy { it.label.lowercase() }
                DrawerSort.NAME_DESC -> visible.sortedByDescending { it.label.lowercase() }
                DrawerSort.PINNED_FIRST -> visible.sortedWith(compareBy({ it.key !in pins }, { it.label.lowercase() }))
            }
        }
    val icon = look.drawerIconSize.coerceIn(48, 104)
    val appContext = LocalContext.current
    // OBD screen: values of LibreHU-service's ELM327 adapter.
    val obdAvailable = remember { appContext.packageManager.getLaunchIntentForPackage("org.librehu.service") != null }
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
                .background(CarColors.Surface)
                .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.all_apps), color = CarColors.Text, fontSize = 24.sp, fontWeight = FontWeight.Medium)
                Text(
                    stringResource(if (hiding) R.string.drawer_hiding_hint else R.string.pin_hint),
                    color = if (hiding) CarColors.Accent else CarColors.TextDim,
                    fontSize = CarText.Small,
                )
            }
            if (look.hiddenApps.isNotEmpty() && !hiding) {
                SettingChoice(
                    stringResource(R.string.drawer_show_hidden, look.hiddenApps.size),
                    showHidden,
                ) { showHidden = !showHidden }
                Spacer(Modifier.width(8.dp))
            }
            SettingChoice(stringResource(if (hiding) R.string.drawer_hiding_done else R.string.drawer_hiding), hiding) {
                hiding = !hiding
            }
        }
        if (look.drawerSearch) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, null, tint = CarColors.TextDim) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        Icon(
                            Icons.Default.Close,
                            stringResource(R.string.close),
                            tint = CarColors.TextDim,
                            modifier =
                                Modifier.clickable {
                                    query =
                                        ""
                                },
                        )
                    }
                },
                placeholder = { Text(stringResource(R.string.drawer_search)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive((icon + 60).dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (query.isBlank() && !hiding) {
                item(key = "settings") {
                    GridTile(stringResource(R.string.settings), look.drawerLabels, onClick = { actions.show(Screen.SETTINGS) }) {
                        Box(
                            Modifier.size(icon.dp).clip(CircleShape).background(CarColors.Accent),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Default.Settings, null, tint = CarColors.OnAccent, modifier = Modifier.size((icon * 0.55f).dp)) }
                    }
                }
                if (obdAvailable) {
                    item(key = "obd") {
                        GridTile(stringResource(R.string.obd_title), look.drawerLabels, onClick = { actions.show(Screen.OBD) }) {
                            Box(
                                Modifier.size(icon.dp).clip(CircleShape).background(CarColors.SurfaceHigh),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Default.Speed, null, tint = CarColors.Accent, modifier = Modifier.size((icon * 0.55f).dp)) }
                        }
                    }
                }
                item(key = "tpms") {
                    GridTile(stringResource(R.string.tpms_title), look.drawerLabels, onClick = { actions.show(Screen.TPMS) }) {
                        Box(
                            Modifier.size(icon.dp).clip(CircleShape).background(CarColors.SurfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_tyre),
                                null,
                                tint = CarColors.Accent,
                                modifier = Modifier.size((icon * 0.55f).dp),
                            )
                        }
                    }
                }
            }
            items(shown, key = { it.key }) { app ->
                GridTile(app.label, look.drawerLabels) {
                    val hidden = app.key in look.hiddenApps
                    Box(Modifier.alpha(if (hidden) 0.4f else 1f)) {
                        AppIcon(app, size = icon, onLongClick = { onMenu(app) }) {
                            if (hiding) {
                                actions.setTheme { it.copy(hiddenApps = if (hidden) it.hiddenApps - app.key else it.hiddenApps + app.key) }
                            } else {
                                actions.launch(app.component)
                                actions.show(Screen.HOME)
                            }
                        }
                        if (hiding) {
                            Icon(
                                if (hidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                null,
                                tint = CarColors.OnAccent,
                                modifier =
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (hidden) CarColors.TextDim else CarColors.Accent)
                                        .padding(4.dp),
                            )
                        } else if (app.key in pins) {
                            Icon(
                                Icons.Default.PushPin,
                                null,
                                tint = CarColors.Accent,
                                modifier = Modifier.align(Alignment.TopEnd).size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GridTile(
    label: String,
    showLabel: Boolean = true,
    onClick: (() -> Unit)? = null,
    icon: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .then(if (onClick != null) Modifier.carFocus(RoundedCornerShape(16.dp)).clickable(onClick = onClick) else Modifier)
                .padding(4.dp),
    ) {
        icon()
        if (showLabel) {
            Spacer(Modifier.height(8.dp))
            Text(
                label,
                color = CarColors.Text,
                fontSize = CarText.Small,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                style = androidx.compose.material3.LocalTextStyle.current.copy(lineBreak = androidx.compose.ui.text.style.LineBreak.Heading),
            )
        }
    }
}

/** Long press on an app (rail or grid): pin, reorder, app info, force stop, uninstall. */
@Composable
private fun AppMenu(
    app: LauncherApp,
    pinned: Boolean,
    hidden: Boolean,
    actions: LauncherActions,
    onDismiss: () -> Unit,
) {
    val pkg = app.component.packageName
    var confirmUninstall by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    CarAlertDialog(
        onDismissRequest = onDismiss,
        icon = { AppIconImage(app, 56, Modifier.size(56.dp).clip(CircleShape)) },
        title = { Text(app.label) },
        text = {
            Column {
                MenuRow(Icons.Default.PushPin, stringResource(if (pinned) R.string.unpin else R.string.pin)) {
                    actions.togglePin(app.key)
                    onDismiss()
                }
                if (pinned) {
                    MenuRow(Icons.Default.ArrowUpward, stringResource(R.string.move_up)) { actions.movePin(app.key, -1) }
                    MenuRow(Icons.Default.ArrowDownward, stringResource(R.string.move_down)) { actions.movePin(app.key, 1) }
                }
                MenuRow(
                    if (hidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    stringResource(if (hidden) R.string.drawer_unhide else R.string.drawer_hide),
                ) {
                    actions.setTheme { it.copy(hiddenApps = if (hidden) it.hiddenApps - app.key else it.hiddenApps + app.key) }
                    onDismiss()
                }
                MenuRow(Icons.Default.Image, stringResource(R.string.app_custom_icon)) {
                    actions.pickAppIcon(app.key)
                    onDismiss()
                }
                MenuRow(Icons.Default.Edit, stringResource(R.string.app_rename)) { renaming = true }
                if (app.customized) {
                    MenuRow(Icons.Default.Restore, stringResource(R.string.app_custom_reset)) {
                        actions.resetApp(app.key)
                        onDismiss()
                    }
                }
                MenuRow(Icons.Default.Info, stringResource(R.string.app_info)) {
                    actions.appInfo(pkg)
                    onDismiss()
                }
                var armedStop by remember { mutableStateOf(false) }
                LaunchedEffect(armedStop) {
                    if (armedStop) {
                        delay(4_000)
                        armedStop = false
                    }
                }
                MenuRow(Icons.Default.Block, stringResource(if (armedStop) R.string.force_stop_again else R.string.force_stop)) {
                    if (armedStop) {
                        actions.forceStop(pkg)
                        onDismiss()
                    } else {
                        armedStop = true
                    }
                }
                MenuRow(Icons.Default.Delete, stringResource(R.string.uninstall)) { confirmUninstall = true }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
    if (renaming) {
        var name by remember { mutableStateOf(app.label) }
        CarAlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text(stringResource(R.string.app_rename)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    supportingText = { Text(stringResource(R.string.app_rename_hint)) },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    actions.renameApp(app.key, name)
                    renaming = false
                    onDismiss()
                }) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (confirmUninstall) {
        CarAlertDialog(
            onDismissRequest = { confirmUninstall = false },
            title = { Text(stringResource(R.string.uninstall_confirm, app.label)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmUninstall = false
                    actions.uninstall(pkg)
                    onDismiss()
                }) { Text(stringResource(R.string.uninstall)) }
            },
            dismissButton = { TextButton(onClick = { confirmUninstall = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = CAR_TARGET)
                .clip(RoundedCornerShape(12.dp))
                .carFocus(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = CarColors.Accent, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = CarColors.Text, fontSize = CarText.Small)
    }
}
