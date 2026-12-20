package org.librehu.launcher.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddRoad
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.ManageSearch
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TireRepair
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import org.librehu.launcher.R
import org.librehu.launcher.data.AndroidAutoLink
import org.librehu.launcher.data.LauncherApp
import org.librehu.launcher.data.LauncherPrefs
import org.librehu.launcher.data.MediaRepository
import org.librehu.launcher.data.NowPlaying
import org.librehu.launcher.data.WidgetHost
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Ambient style ([ThemeStyle.AMBIENT]): the layout of a connected-car tablet screen. Black fading to night blue, the
 * accent colour as the ambient light (glow at the bottom, frames, pressed buttons), a top bar (clock, map and audio
 * shortcuts, page dots, phone, weather), home pages of widgets in a frame, a menu of six tiles, and a bar of buttons
 * at the bottom (Menu / Back, the screen's main action, Options). LibreHU's own Material icons: no maker's artwork,
 * logo, font or name. Settings, apps, OBD and TPMS keep their screens between the two bars.
 */

private val SHEEN = Color(0xFF75716C)
private val BAR_TOP = Color(0xFF3A3D42)
private val BAR_BOTTOM = Color(0xFF191819)
private val LIGHT = Color(0xFFEEF2F6)
private val DIM = Color(0xFF98A3B0)

/**
 * The ambient light: the accent colour, deeper and fully saturated (the lines are the accent itself, e.g. #0078DC,
 * the light under them a deep blue like #003CC7).
 */
private fun deep(accent: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(android.graphics.Color.argb(255, (accent.red * 255).toInt(), (accent.green * 255).toInt(), (accent.blue * 255).toInt()), hsv)
    return Color(android.graphics.Color.HSVToColor(floatArrayOf((hsv[0] + 12f) % 360f, 1f, hsv[2] * 0.9f)))
}

/** The whole screen in the ambient style; [content] draws the screens that keep their own look (settings, apps…). */
@Composable
internal fun AmbientShell(
    screen: Screen,
    apps: List<LauncherApp>,
    pins: List<String>,
    media: MediaRepository,
    actions: LauncherActions,
    onAppMenu: (LauncherApp) -> Unit,
    /** Android app widgets on the LHU-Link pages after the apps ([LauncherPrefs.Slot.ambient]). */
    widgets: WidgetHost,
    slots: Map<LauncherPrefs.Slot, Int>,
    /** The wallpaper shows behind (dimmed) instead of black. */
    wallpaper: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val accent = CarColors.Accent
    val byKey = apps.associateBy { it.key }
    val pinned = pins.mapNotNull { byKey[it] }
    // Home page 0: clock and what is playing; then pinned apps four by page, the last page ending with Add.
    val appPages = (pinned.map<LauncherApp, LauncherApp?> { it } + null).chunked(4)
    // Then the widget pages: the first one always, the second once the first is full or holds something.
    val widgetPages =
        LauncherPrefs.Slot.ambient.filterIndexed { i, page ->
            i == 0 || page.any { (slots[it] ?: LauncherPrefs.NO_WIDGET) >= 0 } ||
                LauncherPrefs.Slot.ambient[i - 1].all { (slots[it] ?: LauncherPrefs.NO_WIDGET) >= 0 }
        }
    val pager = rememberPagerState { 1 + appPages.size + widgetPages.size }
    var sources by remember { mutableStateOf(false) }
    // The menu and its sub-menus (Navigation, Multimedia, Phone, Apps): kept while a tile's screen is open, so Back
    // comes back to the same sub-menu; the menu itself again after the home screen.
    var section by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(AmbientSection.ROOT) }
    androidx.compose.runtime.LaunchedEffect(screen) { if (screen == Screen.HOME) section = AmbientSection.ROOT }
    // Pop-up menu of the Options key (null: closed).
    var options by remember { mutableStateOf<List<AmbientOption>?>(null) }
    Box(
        Modifier
            .fillMaxSize()
            .background(if (wallpaper) Color.Black.copy(alpha = 0.4f) else Color.Black)
            .drawBehind {
                // The ambient light: an oval of the deep accent rising behind the bottom bar.
                val glow = deep(accent)
                drawOval(
                    Brush.radialGradient(
                        0f to glow,
                        0.55f to Color.Transparent,
                        center = Offset(size.width / 2, size.height),
                        radius = size.width * 0.5f,
                    ),
                    topLeft = Offset(0f, size.height * 0.62f),
                    size = androidx.compose.ui.geometry.Size(size.width, size.height * 0.76f),
                )
            },
    ) {
        Column(Modifier.fillMaxSize()) {
            AmbientTopBar(
                actions,
                if (screen == Screen.HOME) pager else null,
                when (screen) {
                    Screen.MENU -> stringResource(section.title)
                    Screen.MEDIA -> stringResource(R.string.ambient_multimedia)
                    Screen.APPS -> stringResource(R.string.factory_apps)
                    Screen.SETTINGS -> stringResource(R.string.ambient_system)
                    Screen.OBD -> stringResource(R.string.factory_vehicle)
                    else -> ""
                },
            )
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                when (screen) {
                    Screen.HOME -> AmbientHome(pager, appPages, widgetPages, widgets, slots, media, actions, onAppMenu) { options = it }
                    Screen.MENU -> AmbientMenu(section, { section = it }, actions)
                    Screen.MEDIA -> AmbientMedia(media, actions)
                    Screen.APPS -> AmbientApps(apps, actions, onAppMenu)
                    else -> content()
                }
            }
            // Back: one step up (a sub-menu to the menu, the menu to home…); a long press, straight home.
            val backDispatcher = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
            val back =
                AmbientButton(R.string.ambient_back, Icons.AutoMirrored.Outlined.Undo, onLongClick = { actions.show(Screen.HOME) }) {
                    when {
                        screen == Screen.MENU && section == AmbientSection.LIGHT -> section = AmbientSection.VEHICLE
                        screen == Screen.MENU && section != AmbientSection.ROOT -> section = AmbientSection.ROOT
                        // The screen shown before (MainActivity keeps the trail).
                        backDispatcher != null -> backDispatcher.onBackPressed()
                        else -> actions.show(Screen.HOME)
                    }
                }
            val optionList = ambientOptions(screen, actions) { sources = true }
            val optionsKey = AmbientButton(R.string.ambient_options, null, enabled = optionList.isNotEmpty()) { options = optionList }
            AmbientBottomBar(
                when (screen) {
                    Screen.HOME -> listOf(AmbientButton(R.string.ambient_menu, null) { actions.show(Screen.MENU) }, optionsKey)
                    // Main action of the menu: the phone projection (a long press: CarPlay).
                    Screen.MENU ->
                        listOf(
                            back,
                            AmbientButton(R.string.factory_projection, null, onLongClick = { openPackage(context, actions, CARPLAY) }) {
                                if (AndroidAutoLink.state.value.active) AndroidAutoLink.show(context) else openPackage(context, actions, *ANDROID_AUTO)
                            },
                            optionsKey,
                        )
                    Screen.MEDIA -> listOf(back, AmbientButton(R.string.factory_browse, null) { actions.mediaOpen() }, optionsKey)
                    else -> listOf(back, optionsKey)
                },
            )
        }
        if (sources) AmbientSources(actions) { sources = false }
        // Back closes the Options menu first (it is drawn over the screen, not a window).
        androidx.activity.compose.BackHandler(enabled = options != null) { options = null }
        options?.let { list -> AmbientOptionsPopup(list) { options = null } }
    }
}

// --- Bars ----------------------------------------------------------------------------------------------------------

/** Clock, map and audio shortcuts on the left; page dots in the middle (home); phone and weather on the right. */
@Composable
private fun AmbientTopBar(
    actions: LauncherActions,
    pager: PagerState?,
    title: String,
) {
    val context = LocalContext.current
    val now = rememberMinute()
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().heightIn(min = CAR_TARGET).padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterStart)) {
                Text(
                    android.text.format.DateFormat
                        .getTimeFormat(context)
                        .format(now),
                    color = LIGHT,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Light,
                )
                Spacer(Modifier.width(2.dp))
                ShortcutIcon(Icons.Outlined.Map, R.string.ambient_map) { openNavigation(context, actions) }
                ShortcutIcon(Icons.Outlined.MusicNote, R.string.ambient_music) { actions.show(Screen.MEDIA) }
            }
            // In the middle: the page dots on the home pages, the name of the screen elsewhere.
            if (pager != null && pager.pageCount > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.Center)) {
                    repeat(pager.pageCount) { i ->
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = if (i == pager.currentPage) 1f else 0.5f)),
                        )
                    }
                }
            } else if (title.isNotEmpty()) {
                Text(title, color = LIGHT, fontSize = 22.sp, fontWeight = FontWeight.Light, modifier = Modifier.align(Alignment.Center))
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.CenterEnd)) {
                // The phone in a box drawn like the shortcuts, the outside temperature after it.
                Row(
                    Modifier.height(40.dp).border(BorderStroke(1.5.dp, CarColors.Accent)).padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Phone, null, tint = LIGHT, modifier = Modifier.size(24.dp))
                    PhoneStatusView(compact = true)
                }
                Spacer(Modifier.width(14.dp))
                WeatherChip()
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(2.dp).background(CarColors.Accent))
    }
}

@Composable
private fun ShortcutIcon(
    icon: ImageVector,
    label: Int,
    onClick: () -> Unit,
) {
    // 76 dp to touch, the 40 dp framed key drawn in the middle.
    Box(
        Modifier.size(CAR_TARGET).carFocus().clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(40.dp).border(BorderStroke(1.5.dp, CarColors.Accent)), contentAlignment = Alignment.Center) {
            Icon(icon, stringResource(label), tint = LIGHT, modifier = Modifier.size(24.dp))
        }
    }
}

private class AmbientButton(
    val label: Int,
    val icon: ImageVector?,
    val onLongClick: (() -> Unit)? = null,
    /** Off: drawn at 40 % and not touchable, like the original's greyed keys. */
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** Two or three buttons side by side: grey sheen on top, black in the middle, the accent light at the bottom. */
@Composable
private fun AmbientBottomBar(buttons: List<AmbientButton>) {
    Row(Modifier.fillMaxWidth().height(CAR_TARGET + 6.dp).padding(start = 16.dp, end = 16.dp, bottom = 6.dp)) {
        buttons.forEach { BarButton(it) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.BarButton(b: AmbientButton) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val accent = CarColors.Accent
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .weight(1f)
                .fillMaxHeight()
                .graphicsLayer { alpha = if (b.enabled) 1f else 0.4f }
                .background(
                    Brush.verticalGradient(
                        0.0225f to SHEEN,
                        (if (pressed) 0.25f else 0.4581f) to Color.Black,
                        1f to if (pressed) accent else deep(accent),
                    ),
                ).border(BorderStroke(1.dp, accent))
                .carFocus()
                .then(
                    if (b.enabled) {
                        Modifier.combinedClickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = b.onClick, onLongClick = b.onLongClick)
                    } else {
                        Modifier
                    },
                ),
    ) {
        if (b.icon != null) {
            Icon(b.icon, stringResource(b.label), tint = LIGHT, modifier = Modifier.size(30.dp))
        } else {
            Text(stringResource(b.label), color = LIGHT, fontSize = 22.sp, fontWeight = FontWeight.Light)
        }
    }
}

// --- Home ----------------------------------------------------------------------------------------------------------

/** The home pages in a lit frame: clock and what is playing, then pinned apps as small widgets. */
@Composable
private fun AmbientHome(
    pager: PagerState,
    appPages: List<List<LauncherApp?>>,
    widgetPages: List<List<LauncherPrefs.Slot>>,
    widgets: WidgetHost,
    slots: Map<LauncherPrefs.Slot, Int>,
    media: MediaRepository,
    actions: LauncherActions,
    onAppMenu: (LauncherApp) -> Unit,
    onOptions: (List<AmbientOption>) -> Unit,
) {
    Frame(Modifier.fillMaxSize()) {
        HorizontalPager(state = pager, beyondViewportPageCount = 1, modifier = Modifier.fillMaxSize()) { page ->
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                if (page == 0) {
                    Widget(Modifier.weight(1f)) { ClockWidget() }
                    Widget(Modifier.weight(1f), onClick = { actions.show(Screen.MEDIA) }) { MediaWidget(media, actions) }
                } else if (page > appPages.size) {
                    // Android app widgets, two by two.
                    val pageSlots = widgetPages[page - 1 - appPages.size]
                    for (col in 0 until 2) {
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            for (row in 0 until 2) {
                                val slot = pageSlots[row * 2 + col]
                                AmbientWidgetSlot(slot, slots[slot] ?: LauncherPrefs.NO_WIDGET, widgets, actions, Modifier.weight(1f).fillMaxWidth(), onOptions)
                            }
                        }
                    }
                } else {
                    // Four small widgets: two by two.
                    val apps = appPages[page - 1]
                    for (col in 0 until 2) {
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            for (row in 0 until 2) {
                                val i = row * 2 + col
                                val m = Modifier.weight(1f).fillMaxWidth()
                                when {
                                    i >= apps.size -> Spacer(m)
                                    apps[i] == null -> Widget(m, onClick = { actions.show(Screen.APPS) }) { AppWidget(null, stringResource(R.string.ambient_add)) }
                                    else -> {
                                        val app = apps[i]!!
                                        Widget(m, onClick = { actions.launch(app.component) }, onLongClick = { onAppMenu(app) }) { AppWidget(app, app.label) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * An app widget in a frame of the accent colour; empty, an "Add a widget" tile opening the list of widgets. A long
 * press on a widget: the Options pop-up (replace, remove).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AmbientWidgetSlot(
    slot: LauncherPrefs.Slot,
    appWidgetId: Int,
    widgets: WidgetHost,
    actions: LauncherActions,
    modifier: Modifier,
    onOptions: (List<AmbientOption>) -> Unit,
) {
    var picking by remember { mutableStateOf(false) }
    val hostView = remember(appWidgetId) { if (appWidgetId >= 0) widgets.createView(appWidgetId) else null }
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    if (hostView == null) {
        Widget(modifier, onClick = { picking = true }) { AppWidget(null, stringResource(R.string.ambient_add_widget)) }
    } else {
        val menu =
            listOf(
                AmbientOption(R.string.replace) { picking = true },
                AmbientOption(R.string.remove) { actions.removeWidget(slot) },
            )
        Box(
            modifier
                .fillMaxHeight()
                .background(Color.Black)
                .border(BorderStroke(1.dp, CarColors.Accent))
                .padding(1.dp)
                .onSizeChanged { px ->
                    val w = (px.width / density).toInt()
                    val h = (px.height / density).toInt()
                    @Suppress("DEPRECATION")
                    if (w > 0 && h > 0) hostView.updateAppWidgetSize(null, w, h, w, h)
                },
        ) {
            androidx.compose.runtime.key(appWidgetId) {
                androidx.compose.ui.viewinterop.AndroidView(factory = { hostView }, modifier = Modifier.fillMaxSize())
            }
            if (hostView.appWidgetInfo?.provider == REAR_WIDGET) androidx.compose.runtime.key(appWidgetId) { RearLive(Modifier.fillMaxSize()) }
            // The widget keeps its own touches; the small key in the corner opens the menu (a long press would not
            // reach the launcher through the widget's views).
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(CAR_TARGET)
                    .carFocus()
                    .combinedClickable(role = Role.Button, onClick = { onOptions(menu) }),
                contentAlignment = Alignment.TopEnd,
            ) {
                Box(
                    Modifier.size(40.dp).background(Color.Black.copy(alpha = 0.6f)).border(BorderStroke(1.dp, CarColors.Accent)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.ambient_options), tint = LIGHT, modifier = Modifier.size(24.dp)) }
            }
        }
    }
    if (picking) {
        WidgetPicker(widgets, onDismiss = { picking = false }) { provider ->
            picking = false
            actions.addWidget(slot, provider)
        }
    }
}

/** A panel: a thin line of the accent colour around it, the ambient light of the screen showing through. */
@Composable
private fun Frame(
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val accent = CarColors.Accent
    Box(
        modifier
            .background(Color.Black.copy(alpha = 0.55f))
            .border(BorderStroke(1.dp, accent)),
        content = content,
    )
}

/** The light along the bottom of a panel: nothing over its top 64 %, then rising to the edge. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.bottomGlow(
    accent: Color,
    strength: Float,
) = drawRect(
    Brush.verticalGradient(
        0f to Color.Transparent,
        0.64f to Color.Transparent,
        1f to accent.copy(alpha = strength),
    ),
)

/** A widget: a frame whose bottom edge glows in the accent colour, brighter while pressed. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Widget(
    modifier: Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val accent = CarColors.Accent
    Box(
        modifier
            .fillMaxHeight()
            .background(Color.Black)
            .drawBehind { bottomGlow(if (pressed) accent else deep(accent), 0.85f) }
            .border(BorderStroke(1.dp, accent))
            .then(
                if (onClick != null) {
                    Modifier.carFocus().combinedClickable(interactionSource = interaction, indication = null, onClick = onClick, onLongClick = onLongClick)
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}

/** Analog clock: white ticks and hands on black, no dial, the date inside under the centre. */
@Composable
private fun BoxScope.ClockWidget() {
    val now = rememberMinute()
    val date = java.text.DateFormat.getDateInstance(java.text.DateFormat.SHORT).format(now)
    Box(Modifier.align(Alignment.Center).padding(16.dp).aspectRatio(1f).heightIn(max = 300.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            val c = Offset(size.width / 2, size.height / 2)
            for (i in 0 until 60) {
                val a = i * PI / 30
                val hour = i % 5 == 0
                val inner = if (hour) r * 0.9f else r * 0.94f
                drawLine(
                    Color.White,
                    Offset(c.x + (inner * sin(a)).toFloat(), c.y - (inner * cos(a)).toFloat()),
                    Offset(c.x + (r * sin(a)).toFloat(), c.y - (r * cos(a)).toFloat()),
                    if (hour) r * 0.035f else r * 0.012f,
                )
            }
            val cal = java.util.Calendar.getInstance().apply { time = now }
            val m = cal.get(java.util.Calendar.MINUTE)
            val h = cal.get(java.util.Calendar.HOUR) + m / 60f
            fun hand(
                angle: Double,
                length: Float,
                width: Float,
            ) = drawLine(Color.White, c, Offset(c.x + (length * sin(angle)).toFloat(), c.y - (length * cos(angle)).toFloat()), width)
            hand(h * PI / 6, r * 0.6f, r * 0.03f)
            hand(m * PI / 30, r * 0.8f, r * 0.018f)
            drawCircle(Color.White, r * 0.065f, c)
        }
        Text(date, color = LIGHT, fontSize = 22.sp, fontWeight = FontWeight.Light, modifier = Modifier.align(Alignment.Center).padding(top = 120.dp))
    }
}

/** What is playing: cover, title, artist, previous / play / next. */
@Composable
private fun BoxScope.MediaWidget(
    media: MediaRepository,
    actions: LauncherActions,
) {
    val np by media.nowPlaying.collectAsStateWithLifecycle()
    val p = np
    Column(Modifier.fillMaxSize().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Cover(p, Modifier.weight(1f, fill = false).aspectRatio(1f).heightIn(max = 180.dp))
        Spacer(Modifier.height(12.dp))
        Text(p?.title ?: stringResource(R.string.factory_no_media), color = LIGHT, fontSize = 22.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!p?.subtitle.isNullOrEmpty()) Text(p!!.subtitle, color = DIM, fontSize = CarText.Small, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        Transport(p?.playing == true, actions, small = true)
    }
}

@Composable
private fun BoxScope.AppWidget(
    app: LauncherApp?,
    label: String,
) {
    Row(Modifier.align(Alignment.CenterStart).padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
        if (app != null) {
            Image(app.icon, null, modifier = Modifier.size(56.dp))
        } else {
            GlowIcon(Icons.Outlined.Add, 56.dp)
        }
        Spacer(Modifier.width(18.dp))
        Text(label, color = LIGHT, fontSize = 22.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// --- Menu ----------------------------------------------------------------------------------------------------------

/** The menu and its sub-menus, each a grid of tiles with its own title. */
internal enum class AmbientSection(
    val title: Int,
) {
    ROOT(R.string.ambient_menu),
    NAV(R.string.factory_navigation),
    MULTIMEDIA(R.string.ambient_multimedia),
    PHONE(R.string.factory_phone),
    APPS(R.string.factory_apps),
    VEHICLE(R.string.factory_vehicle),
    SYSTEM(R.string.ambient_system),

    /** Not tiles: the ambient light page of the vehicle menu. */
    LIGHT(R.string.ambient_light),
}

private class AmbientTile(
    val icon: ImageVector,
    val label: Int,
    val onClick: () -> Unit,
)

/** Opens [intent] as a new task; nothing to open it: a short note. */
private fun startOrNote(
    context: android.content.Context,
    intent: android.content.Intent,
) {
    try {
        context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: RuntimeException) {
        CarNotice.error(context, R.string.factory_no_app)
    }
}

/** The LibreHU phone app on one of its tabs (CONTACTS, RECENTS, KEYPAD, SETTINGS). */
private fun dialerTab(
    context: android.content.Context,
    tab: String,
) {
    val i = context.packageManager.getLaunchIntentForPackage(DIALER)
    if (i == null) {
        CarNotice.error(context, R.string.factory_no_app)
        return
    }
    startOrNote(context, i.putExtra("org.librehu.dialer.extra.OPEN_TAB", tab))
}

@Composable
private fun sectionTiles(
    section: AmbientSection,
    onSection: (AmbientSection) -> Unit,
    actions: LauncherActions,
): List<AmbientTile> {
    val context = LocalContext.current
    return when (section) {
        AmbientSection.ROOT ->
            listOf(
                AmbientTile(Icons.Outlined.Navigation, R.string.factory_navigation) { onSection(AmbientSection.NAV) },
                AmbientTile(Icons.Outlined.PlayCircle, R.string.ambient_multimedia) { onSection(AmbientSection.MULTIMEDIA) },
                AmbientTile(Icons.Outlined.Phone, R.string.factory_phone) { onSection(AmbientSection.PHONE) },
                AmbientTile(Icons.Outlined.Apps, R.string.factory_apps) { onSection(AmbientSection.APPS) },
                AmbientTile(Icons.Outlined.DirectionsCar, R.string.factory_vehicle) { onSection(AmbientSection.VEHICLE) },
                AmbientTile(Icons.Outlined.Settings, R.string.ambient_system) { onSection(AmbientSection.SYSTEM) },
            )
        AmbientSection.NAV ->
            listOf(
                // Destination: the navigation app's search (geo: query), else the app itself.
                AmbientTile(Icons.Outlined.Flag, R.string.ambient_destination) {
                    val geo = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("geo:0,0?q="))
                    if (geo.resolveActivity(context.packageManager) != null) startOrNote(context, geo) else openNavigation(context, actions)
                },
                AmbientTile(Icons.Outlined.Map, R.string.ambient_map) { openNavigation(context, actions) },
                AmbientTile(Icons.Outlined.Speed, R.string.ambient_nav_settings) { openSettingsPage(actions, "DRIVING") },
            )
        AmbientSection.MULTIMEDIA ->
            listOf(
                AmbientTile(Icons.Outlined.Radio, R.string.factory_radio) { openPackage(context, actions, LauncherPrefs.FM_PACKAGE) },
                AmbientTile(Icons.Outlined.Album, R.string.ambient_media) { actions.show(Screen.MEDIA) },
                AmbientTile(Icons.Outlined.Image, R.string.ambient_photo) {
                    startOrNote(context, android.content.Intent.makeMainSelectorActivity(android.content.Intent.ACTION_MAIN, android.content.Intent.CATEGORY_APP_GALLERY))
                },
                AmbientTile(Icons.Outlined.Movie, R.string.ambient_video) { openPackage(context, actions, "org.videolan.vlc", "org.librehu.disc") },
                // Sound: ViPER4Android LibreHU (DSP, equaliser); the head unit's own audio (volumes, loudness) beside it.
                AmbientTile(Icons.Outlined.Tune, R.string.ambient_sound) { openSound(context) },
                AmbientTile(Icons.Outlined.Speaker, R.string.ambient_unit_audio) { openServiceTab(context, "AUDIO") },
            )
        AmbientSection.PHONE ->
            listOf(
                AmbientTile(Icons.Outlined.Contacts, R.string.ambient_contacts) { dialerTab(context, "CONTACTS") },
                AmbientTile(Icons.Outlined.History, R.string.ambient_call_log) { dialerTab(context, "RECENTS") },
                AmbientTile(Icons.Outlined.Dialpad, R.string.ambient_dial) { dialerTab(context, "KEYPAD") },
                AmbientTile(Icons.Outlined.Smartphone, R.string.ambient_smartphone) { openServiceTab(context, "BLUETOOTH") },
                AmbientTile(Icons.Outlined.Settings, R.string.ambient_phone_settings) { dialerTab(context, "SETTINGS") },
            )
        AmbientSection.VEHICLE ->
            listOf(
                AmbientTile(Icons.Outlined.Lightbulb, R.string.ambient_light) { onSection(AmbientSection.LIGHT) },
                AmbientTile(Icons.Outlined.AddRoad, R.string.ambient_driving_aids) { openSettingsPage(actions, "DRIVING") },
                AmbientTile(Icons.Outlined.Videocam, R.string.ambient_parking_aids) { openServiceTab(context, "REVERSE") },
                AmbientTile(Icons.Outlined.Speed, R.string.ambient_trip_computer) { actions.show(Screen.OBD) },
                AmbientTile(Icons.Outlined.TireRepair, R.string.tpms_title) { actions.show(Screen.TPMS) },
                AmbientTile(Icons.Outlined.DirectionsCar, R.string.ambient_vehicle_settings) { openServiceTab(context, "VEHICLE") },
            )
        AmbientSection.SYSTEM -> {
            fun android(action: String) = { startOrNote(context, android.content.Intent(action)) }
            listOf(
                AmbientTile(Icons.Outlined.Palette, R.string.ambient_display) { openSettingsPage(actions, "LOOK") },
                AmbientTile(Icons.Outlined.LightMode, R.string.ambient_brightness) { openServiceTab(context, "DISPLAY") },
                AmbientTile(Icons.Outlined.VolumeUp, R.string.ambient_sound) { openSound(context) },
                AmbientTile(Icons.Outlined.Translate, R.string.ambient_language, android(android.provider.Settings.ACTION_LOCALE_SETTINGS)),
                AmbientTile(Icons.Outlined.Schedule, R.string.ambient_date_time, android(android.provider.Settings.ACTION_DATE_SETTINGS)),
                AmbientTile(Icons.Outlined.Info, R.string.ambient_system_info, android(android.provider.Settings.ACTION_DEVICE_INFO_SETTINGS)),
            )
        }
        AmbientSection.LIGHT -> emptyList()
        AmbientSection.APPS ->
            listOf(
                AmbientTile(Icons.Outlined.Apps, R.string.ambient_my_apps) { actions.show(Screen.APPS) },
                // Where the original shows its maker's store: our own jack.
                AmbientTile(JackIcon, R.string.ambient_store) { openPackage(context, actions, "org.librehu.ota") },
                AmbientTile(Icons.Outlined.ManageSearch, R.string.ambient_app_manager) {
                    startOrNote(context, android.content.Intent(android.provider.Settings.ACTION_APPLICATION_SETTINGS))
                },
            )
    }
}

/** A menu: its tiles three by row, side by side in thin frames of the accent colour. */
@Composable
internal fun AmbientMenu(
    section: AmbientSection,
    onSection: (AmbientSection) -> Unit,
    actions: LauncherActions,
) {
    if (section == AmbientSection.LIGHT) return AmbientLightPage(actions)
    val tiles = sectionTiles(section, onSection, actions)
    // A new set of tiles zooms in, like the original.
    androidx.compose.runtime.key(section) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            tiles.chunked(3).forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { t -> MenuTile(t, Modifier.weight(1f)) }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            // Fewer than six tiles: keep the tiles the size of the menu's.
            repeat(2 - (tiles.size + 2) / 3) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** The ambient light colours offered, like the original's five (green, red, blue, purple, amber). */
private val AMBIENT_LIGHTS = listOf(0xFF7BC23A, 0xFFE0261B, 0xFF0078DC, 0xFF8E3FD1, 0xFFC9A24A)

/**
 * Ambient light: the five colours as swatches lit from the bottom, the one in force framed in white; a touch makes it
 * the accent colour (everything LibreHU follows it).
 */
@Composable
private fun AmbientLightPage(actions: LauncherActions) {
    val look by org.librehu.launcher.data.ThemeStore
        .get(LocalContext.current)
        .settings
        .collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().border(BorderStroke(1.dp, CarColors.Accent)).padding(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Text(stringResource(R.string.ambient_light), color = LIGHT, fontSize = 24.sp, fontWeight = FontWeight.Light)
        Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AMBIENT_LIGHTS.forEach { argb ->
                val color = Color(argb)
                val on = look.accent == Accent.CUSTOM && look.customAccent == argb.toInt()
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Brush.verticalGradient(listOf(Color(0xFF15171B), color.copy(alpha = 0.85f))))
                        .border(BorderStroke(if (on) 3.dp else 1.dp, if (on) Color.White else color))
                        .clickable { actions.setTheme { it.copy(accent = Accent.CUSTOM, customAccent = argb.toInt()) } },
                    contentAlignment = Alignment.Center,
                ) { if (on) Icon(Icons.Outlined.Check, null, tint = Color.White, modifier = Modifier.size(48.dp)) }
            }
        }
        Text(stringResource(R.string.ambient_light_hint), color = DIM, fontSize = CarText.Small, fontWeight = FontWeight.Light)
    }
}

/** A menu tile: black in a thin frame of the accent colour, icon over its name; pressed, lit from the bottom. */
@Composable
private fun MenuTile(
    t: AmbientTile,
    modifier: Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val accent = CarColors.Accent
    // Previews and screenshots draw the end of the animation.
    val still = androidx.compose.ui.platform.LocalInspectionMode.current
    val zoom = remember { androidx.compose.animation.core.Animatable(if (still) 1f else 0.86f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { zoom.animateTo(1f, androidx.compose.animation.core.tween(220)) }
    Box(
        modifier
            .fillMaxHeight()
            .graphicsLayer {
                scaleX = zoom.value
                scaleY = zoom.value
                alpha = (zoom.value - 0.86f) / 0.14f
            }.background(Color.Black.copy(alpha = 0.75f))
            .drawBehind { if (pressed) bottomGlow(deep(accent), 0.9f) }
            .border(BorderStroke(1.dp, accent))
            .carFocus()
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = t.onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MetalIcon(t.icon, 76.dp)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(t.label), color = LIGHT, fontSize = 23.sp, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** An icon in brushed metal: white at the top fading to grey at the bottom, like the original's grey glyphs. */
@Composable
private fun MetalIcon(
    icon: ImageVector,
    size: androidx.compose.ui.unit.Dp,
) = Icon(
    icon,
    null,
    tint = Color.White,
    modifier =
        Modifier
            .size(size)
            .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFC9CDD3), Color(0xFF7E848D))),
                    blendMode = androidx.compose.ui.graphics.BlendMode.SrcIn,
                )
            },
)

// --- Apps --------------------------------------------------------------------------------------------------------

/** My apps: every app as a tile framed in the accent colour, four by row, sorted by name. Long press: its menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AmbientApps(
    apps: List<LauncherApp>,
    actions: LauncherActions,
    onAppMenu: (LauncherApp) -> Unit,
) {
    val look by org.librehu.launcher.data.ThemeStore
        .get(LocalContext.current)
        .settings
        .collectAsStateWithLifecycle()
    val shown = remember(apps, look.hiddenApps) { apps.filter { it.key !in look.hiddenApps }.sortedBy { it.label.lowercase() } }
    val accent = CarColors.Accent
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(shown.size, key = { shown[it].key }) { i ->
            val app = shown[i]
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier =
                    Modifier
                        .height(150.dp)
                        .background(Color.Black.copy(alpha = 0.75f))
                        .drawBehind { if (pressed) bottomGlow(deep(accent), 0.9f) }
                        .border(BorderStroke(1.dp, accent))
                        .combinedClickable(interactionSource = interaction, indication = null, onClick = { actions.launch(app.component) }, onLongClick = { onAppMenu(app) })
                        .padding(8.dp),
            ) {
                Image(app.icon, null, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(10.dp))
                Text(app.label, color = LIGHT, fontSize = CarText.Small, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// --- Options pop-up ------------------------------------------------------------------------------------------------

internal class AmbientOption(
    val label: Int,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

/** What the Options key offers on each screen; empty: the key is greyed. */
@Composable
private fun ambientOptions(
    screen: Screen,
    actions: LauncherActions,
    onSources: () -> Unit,
): List<AmbientOption> {
    val context = LocalContext.current
    return when (screen) {
        Screen.HOME ->
            listOf(
                AmbientOption(R.string.ambient_edit_home) { actions.show(Screen.APPS) },
                AmbientOption(R.string.ambient_change_theme) { openSettingsPage(actions, "LOOK") },
                AmbientOption(R.string.ambient_date_time) { startOrNote(context, android.content.Intent(android.provider.Settings.ACTION_DATE_SETTINGS)) },
                AmbientOption(R.string.ambient_black_screen) { actions.standby() },
            )
        Screen.MEDIA ->
            listOf(
                AmbientOption(R.string.ambient_sources, onClick = onSources),
                AmbientOption(R.string.ambient_open_player) { actions.mediaOpen() },
                AmbientOption(R.string.ambient_sound) { openSound(context) },
                AmbientOption(R.string.home) { actions.show(Screen.HOME) },
            )
        // The long presses of the bar (Back: home; projection: CarPlay) as plain choices too.
        Screen.MENU ->
            listOf(
                AmbientOption(R.string.factory_carplay) { openPackage(context, actions, CARPLAY) },
                AmbientOption(R.string.home) { actions.show(Screen.HOME) },
            )
        else -> listOf(AmbientOption(R.string.home) { actions.show(Screen.HOME) })
    }
}

/**
 * The pop-up menu: a column of choices over the right of the bottom bar, each line framed in the accent colour on
 * night blue, the screen dimmed behind. A touch outside closes it.
 */
@Composable
internal fun AmbientOptionsPopup(
    items: List<AmbientOption>,
    onDismiss: () -> Unit,
) {
    val accent = CarColors.Accent
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
    ) {
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 62.dp)
                .fillMaxWidth(0.5f)
                .background(Color(0xF00E1626))
                .border(BorderStroke(1.dp, accent))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        ) {
            items.forEachIndexed { i, item ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(accent))
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(CAR_TARGET)
                        .drawBehind { if (pressed) drawRect(Brush.verticalGradient(listOf(Color.Transparent, accent))) }
                        .then(
                            if (item.enabled) {
                                Modifier.carFocus().clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                                    onDismiss()
                                    item.onClick()
                                }
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(item.label), color = if (item.enabled) LIGHT else DIM.copy(alpha = 0.6f), fontSize = 21.sp, fontWeight = FontWeight.Light)
                }
            }
        }
    }
}

/** A white icon on a soft disc of the accent colour. */
@Composable
private fun GlowIcon(
    icon: ImageVector,
    size: androidx.compose.ui.unit.Dp,
) {
    val accent = CarColors.Accent
    Box(
        Modifier.size(size).drawBehind {
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent)), radius = this.size.minDimension * 0.62f)
        },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = LIGHT, modifier = Modifier.size(size * 0.7f)) }
}

// --- Multimedia ----------------------------------------------------------------------------------------------------

/**
 * Multimedia: two tabs like the original, Playback (the cover, title, artist, a framed progress bar with the times on
 * each side, previous / play / next keys side by side) and Sources (the players as tiles).
 */
@Composable
private fun AmbientMedia(
    media: MediaRepository,
    actions: LauncherActions,
) {
    var tab by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        AmbientTabs(listOf(stringResource(R.string.ambient_playback), stringResource(R.string.ambient_sources)), tab) { tab = it }
        Box(Modifier.weight(1f).fillMaxWidth().border(BorderStroke(1.dp, CarColors.Accent))) {
            if (tab == 0) AmbientPlayback(media, actions) else AmbientSourceTiles(actions)
        }
    }
}

/** Tabs: framed in the accent colour, the open one without its bottom line and in white, the others dimmed. */
@Composable
private fun AmbientTabs(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val accent = CarColors.Accent
    Row(Modifier.fillMaxWidth().height(52.dp)) {
        labels.forEachIndexed { i, label ->
            val open = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .drawBehind {
                        val w = 1.dp.toPx()
                        drawLine(accent, Offset(0f, w / 2), Offset(size.width, w / 2), w)
                        drawLine(accent, Offset(w / 2, 0f), Offset(w / 2, size.height), w)
                        drawLine(accent, Offset(size.width - w / 2, 0f), Offset(size.width - w / 2, size.height), w)
                        if (!open) drawLine(accent, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
                    }.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(label, color = if (open) LIGHT else DIM.copy(alpha = 0.7f), fontSize = 21.sp, fontWeight = FontWeight.Light) }
        }
    }
}

@Composable
private fun AmbientPlayback(
    media: MediaRepository,
    actions: LauncherActions,
) {
    val access by media.hasAccess.collectAsStateWithLifecycle()
    val np by media.nowPlaying.collectAsStateWithLifecycle()
    val p = np
    Box(Modifier.fillMaxSize()) {
        when {
            !access ->
                Text(
                    stringResource(R.string.factory_no_access),
                    color = DIM,
                    fontSize = 22.sp,
                    modifier = Modifier.align(Alignment.Center).clickable { actions.grantMediaAccess() },
                )
            p == null -> Text(stringResource(R.string.factory_no_media), color = DIM, fontSize = 22.sp, modifier = Modifier.align(Alignment.Center))
            else ->
                Row(Modifier.fillMaxSize().padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(p, Modifier.fillMaxHeight(0.92f).aspectRatio(1f))
                    Spacer(Modifier.width(32.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.title, color = LIGHT, fontSize = 28.sp, fontWeight = FontWeight.Light, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (p.subtitle.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Person, null, tint = LIGHT, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(p.subtitle, color = LIGHT, fontSize = CarText.Small, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        if (p.durationMs > 0) ProgressLine(p)
                        Spacer(Modifier.height(16.dp))
                        Transport(p.playing, actions, small = false)
                    }
                }
        }
    }
}

/** The players as tiles, three by row: the radio, the disc player, the projections and the music apps installed. */
@Composable
private fun AmbientSourceTiles(actions: LauncherActions) {
    val context = LocalContext.current
    val list = remember { mediaSources(context) }
    androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
        columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize().padding(4.dp),
    ) {
        items(list.size, key = { list[it].key }) { i ->
            val src = list[i]
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val accent = CarColors.Accent
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier =
                    Modifier
                        .height(170.dp)
                        .background(Color.Black.copy(alpha = 0.75f))
                        .drawBehind { if (pressed) bottomGlow(deep(accent), 0.9f) }
                        .border(BorderStroke(1.dp, accent))
                        .clickable(interactionSource = interaction, indication = null) { src.activate(context, actions) },
            ) {
                when {
                    src.icon != null -> MetalIcon(src.icon, 64.dp)
                    src.image != null -> Image(src.image, null, modifier = Modifier.size(64.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(src.label, color = LIGHT, fontSize = 21.sp, fontWeight = FontWeight.Light, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun Cover(
    np: NowPlaying?,
    modifier: Modifier,
) {
    val art = remember(np?.art) { np?.art?.asImageBitmap() }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (art != null) {
            Image(art, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize().background(Color(0xFF111824)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.MusicNote, null, tint = DIM, modifier = Modifier.fillMaxSize(0.45f))
            }
        }
    }
}

/** Progress of the track: a thin framed bar filled in the accent colour, the times on each side (shown only). */
@Composable
private fun ProgressLine(np: NowPlaying) {
    var position by remember { mutableLongStateOf(np.positionNow()) }
    LaunchedEffect(np) {
        position = np.positionNow()
        while (np.playing) {
            delay(1000L - position % 1000L)
            position = np.positionNow()
        }
    }
    val f = (position.toFloat() / np.durationMs).coerceIn(0f, 1f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(time(position), color = LIGHT, fontSize = CarText.Small, fontWeight = FontWeight.Light)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f).height(12.dp).border(BorderStroke(1.dp, CarColors.Accent)).padding(2.dp)) {
            Box(Modifier.fillMaxWidth(f).fillMaxHeight().background(CarColors.Accent))
        }
        Spacer(Modifier.width(8.dp))
        Text(time(np.durationMs), color = LIGHT, fontSize = CarText.Small, fontWeight = FontWeight.Light)
    }
}

/** Previous, play / pause, next: keys side by side like the bottom bar's (round ones in the small home widget). */
@Composable
private fun Transport(
    playing: Boolean,
    actions: LauncherActions,
    small: Boolean,
) {
    if (small) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Icons.Outlined.SkipPrevious, R.string.factory_previous, 44.dp, false, actions.mediaPrevious)
            RoundButton(if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, if (playing) R.string.factory_pause else R.string.factory_play, 52.dp, true, actions.mediaToggle)
            RoundButton(Icons.Outlined.SkipNext, R.string.factory_next, 44.dp, false, actions.mediaNext)
        }
        return
    }
    Row(Modifier.fillMaxWidth().height(CAR_TARGET)) {
        BarButton(AmbientButton(R.string.factory_previous, Icons.Outlined.SkipPrevious, onClick = actions.mediaPrevious))
        BarButton(AmbientButton(if (playing) R.string.factory_pause else R.string.factory_play, if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, onClick = actions.mediaToggle))
        BarButton(AmbientButton(R.string.factory_next, Icons.Outlined.SkipNext, onClick = actions.mediaNext))
    }
}

@Composable
private fun RoundButton(
    icon: ImageVector,
    label: Int,
    size: androidx.compose.ui.unit.Dp,
    lit: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // 76 dp to touch, the round key drawn at its size inside.
    Box(
        Modifier
            .size(maxOf(size, CAR_TARGET))
            .clip(CircleShape)
            .carFocus(CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.verticalGradient(0f to SHEEN, 0.2f to BAR_TOP, 0.5f to BAR_BOTTOM, 1f to Color.Black))
                .border(BorderStroke(if (lit || pressed) 2.dp else 1.dp, if (lit || pressed) CarColors.Accent else Color(0xFF4A515B)), CircleShape),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, stringResource(label), tint = LIGHT, modifier = Modifier.size(size * 0.55f)) }
    }
}

/** Sources: radio, disc, Android Auto, CarPlay and the music apps, in a lit frame. */
@Composable
private fun AmbientSources(
    actions: LauncherActions,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val list = remember { mediaSources(context) }
    Dialog(onDismissRequest = onDismiss) {
        Frame(Modifier.width(520.dp)) {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(stringResource(R.string.ambient_sources), color = LIGHT, fontSize = 24.sp, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(list, key = { it.key }) { src ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        src.activate(context, actions)
                                    }.padding(horizontal = 20.dp, vertical = 14.dp),
                        ) {
                            when {
                                src.icon != null -> GlowIcon(src.icon, 40.dp)
                                src.image != null -> Image(src.image, null, modifier = Modifier.size(40.dp))
                                else -> GlowIcon(Icons.Outlined.PhoneAndroid, 40.dp)
                            }
                            Spacer(Modifier.width(18.dp))
                            Text(src.label, color = LIGHT, fontSize = 22.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).height(1.dp).background(Color(0xFF243040)))
                    }
                }
            }
        }
    }
}

/** The current time, updated on each minute. */
@Composable
private fun rememberMinute(): java.util.Date {
    var now by remember { mutableStateOf(java.util.Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = java.util.Date()
            delay(1000L * (60 - (System.currentTimeMillis() / 1000) % 60))
        }
    }
    return now
}

/**
 * A scissor jack, drawn here (base plate, scissor arms, threaded rod and crank, saddle on top): LHU-Link's stand-in
 * wherever the original would show its maker's logo.
 */
internal val JackIcon: ImageVector by lazy {
    ImageVector
        .Builder(name = "Jack", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .apply {
            val stroke = androidx.compose.ui.graphics.SolidColor(Color.White)
            fun line(build: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit) =
                addPath(
                    pathData = androidx.compose.ui.graphics.vector.PathBuilder().apply(build).nodes,
                    stroke = stroke,
                    strokeLineWidth = 1.6f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
                )
            // Saddle and base plate.
            line {
                moveTo(9f, 3.5f)
                lineTo(15f, 3.5f)
            }
            line {
                moveTo(3.5f, 20.5f)
                lineTo(20.5f, 20.5f)
            }
            // Scissor arms: a diamond from the saddle to the base.
            line {
                moveTo(12f, 3.5f)
                lineTo(17.5f, 12f)
                lineTo(12f, 20.5f)
                lineTo(6.5f, 12f)
                close()
            }
            // Threaded rod through the joints, the crank on its end.
            line {
                moveTo(5f, 12f)
                lineTo(21f, 12f)
                lineTo(21f, 15.5f)
                lineTo(23f, 15.5f)
            }
            // Hinge pins.
            line {
                moveTo(6.5f, 12f)
                lineTo(6.6f, 12f)
            }
            line {
                moveTo(17.5f, 12f)
                lineTo(17.6f, 12f)
            }
        }.build()
}
