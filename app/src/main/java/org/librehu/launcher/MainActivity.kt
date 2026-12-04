package org.librehu.launcher

import org.librehu.launcher.data.clickSound
import android.app.Activity
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.librehu.launcher.data.AndroidAutoLink
import org.librehu.launcher.data.AppsRepository
import org.librehu.launcher.data.LauncherPrefs
import org.librehu.launcher.data.MediaRepository
import org.librehu.launcher.data.ThemeController
import org.librehu.launcher.data.ThemeStore
import org.librehu.launcher.ui.ThemeStyle
import org.librehu.launcher.data.VehicleLink
import org.librehu.launcher.data.WallpaperKind
import org.librehu.launcher.data.WidgetHost
import org.librehu.launcher.headunit.HeadUnitBridge
import org.librehu.launcher.lock.LockActivity
import org.librehu.launcher.lock.LockStore
import org.librehu.launcher.power.PowerActions
import org.librehu.launcher.sos.SosActivity
import org.librehu.launcher.sos.SosStore
import org.librehu.launcher.speed.SpeedLimitManager
import org.librehu.launcher.speed.SpeedWidget
import org.librehu.launcher.weather.WeatherRepo
import org.librehu.launcher.standby.StandbyActivity
import org.librehu.launcher.standby.StandbyStore
import org.librehu.launcher.status.GpsStatusWatcher
import org.librehu.launcher.tpms.TpmsManager
import org.librehu.launcher.tpms.TpmsWidget
import org.librehu.launcher.ui.CarTheme
import org.librehu.launcher.ui.LauncherActions
import org.librehu.launcher.ui.LauncherScreen
import org.librehu.launcher.ui.PowerChoice
import org.librehu.launcher.ui.Screen
import org.librehu.launcher.ui.showPowerMenu

/** Home screen: dashboard (widgets + now playing), app grid, and the shortcut rail. */
class MainActivity : ComponentActivity() {
    /** A click on each tap, the sound chosen for the style in force (see KeyClick). */
    override fun dispatchTouchEvent(ev: android.view.MotionEvent): Boolean {
        org.librehu.launcher.ui.KeyClick.onTouch(this, ev, org.librehu.launcher.data.ThemeStore.get(this).settings.value.clickSound())
        return super.dispatchTouchEvent(ev)
    }

    private lateinit var apps: AppsRepository
    private lateinit var prefs: LauncherPrefs
    private lateinit var media: MediaRepository
    private lateinit var widgets: WidgetHost
    private lateinit var headUnit: HeadUnitBridge
    private lateinit var theme: ThemeStore
    private lateinit var themeController: ThemeController
    private val screen = mutableStateOf(Screen.HOME)

    /** Screens shown before the current one (factory and ambient styles: back goes to the previous screen). */
    private val trail = ArrayDeque<Screen>()
    private var started = false
    private var homeReported: Boolean? = null

    /** Widget being added: (slot, appWidgetId). */
    private var pending: Pair<LauncherPrefs.Slot, Int>? = null

    private val bindWidget =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val (slot, id) = pending ?: return@registerForActivityResult
            if (result.resultCode == Activity.RESULT_OK) configureOrSave(slot, id) else cancelPending()
        }

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) importWallpaper(R.string.wallpaper_error) { theme.setImage(uri) }
        }

    private val askPermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            // Location just granted: the GPS status starts listening.
            GpsStatusWatcher.get(this).restart()
        }

    private val main = Handler(Looper.getMainLooper())

    private val exportSettings =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri == null) return@registerForActivityResult
            lifecycleScope.launch {
                val ok =
                    withContext(Dispatchers.IO) {
                        org.librehu.launcher.data.SettingsBackup
                            .export(this@MainActivity, uri)
                    }
                Toast.makeText(this@MainActivity, if (ok) R.string.backup_exported else R.string.backup_failed, Toast.LENGTH_LONG).show()
            }
        }

    private val importSettings =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            lifecycleScope.launch {
                val error =
                    withContext(Dispatchers.IO) {
                        org.librehu.launcher.data.SettingsBackup
                            .import(this@MainActivity, uri)
                    }
                if (error != null) {
                    Toast.makeText(this@MainActivity, getString(R.string.backup_import_failed, error), Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this@MainActivity, R.string.backup_imported, Toast.LENGTH_LONG).show()
                    // Everything is loaded at start: restart the launcher.
                    main.postDelayed({
                        packageManager.getLaunchIntentForPackage(packageName)?.let {
                            startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                        }
                        android.os.Process.killProcess(android.os.Process.myPid())
                    }, 800)
                }
            }
        }

    /** Standby clock after a while without touching the home screen. */
    private val idle = Runnable { if (screen.value != Screen.SETUP) StandbyActivity.show(this) }

    /** App whose icon is being chosen (app menu). */
    private var iconFor: String? = null

    private val pickAppIcon =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            val key = iconFor ?: return@registerForActivityResult
            iconFor = null
            if (uri == null) return@registerForActivityResult
            lifecycleScope.launch {
                val ok = withContext(Dispatchers.IO) { apps.setIcon(key, uri) }
                if (!ok) Toast.makeText(this@MainActivity, R.string.app_custom_icon_error, Toast.LENGTH_LONG).show()
            }
        }

    private val pickVideo =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) importWallpaper(R.string.wallpaper_video_error) { theme.setVideo(uri) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        apps = AppsRepository(this)
        prefs = LauncherPrefs(this)
        media = MediaRepository(this)
        widgets = WidgetHost(this)
        headUnit = HeadUnitBridge.create(this)
        theme = ThemeStore.get(this)
        themeController = ThemeController(applicationContext, theme, headUnit.headlights)
        themeController.start(lifecycleScope)
        TpmsManager.get(this).start()
        SpeedWidget.ensureRunning(this)
        // Weather and the road's speed limit (Settings → Driving): followed while on, for the bar and the widgets.
        WeatherRepo.get(this).apply {
            onChange = { org.librehu.launcher.weather.WeatherWidget.refresh(applicationContext) }
            start()
        }
        SpeedLimitManager.get(this).apply {
            onChange = {
                org.librehu.launcher.speed.SpeedLimitWidget.refresh(applicationContext)
                SpeedWidget.refresh(applicationContext)
            }
            start()
        }
        AndroidAutoLink.start(this) // Open Headunit's session and next maneuver for the dashboard
        org.librehu.launcher.headunit.TurnPopup.start(this) // each direction in a popup over the other screens
        Thread({ VehicleLink.start(this) }, "vehicle").start() // the car's description from LibreHU-service
        apps.start()
        // Internet wallpaper: renewed when due (start, back to the front, then hourly while the launcher lives).
        lifecycleScope.launch {
            while (true) {
                org.librehu.launcher.data.OnlineWallpaper.refreshIfDue(this@MainActivity, theme)
                kotlinx.coroutines.delay(3600_000L)
            }
        }
        lifecycleScope.launch {
            theme.settings
                .map { (it.wallpaper == WallpaperKind.ONLINE) to (it.onlineSource.name + it.bingMarket) }
                .distinctUntilChanged()
                .drop(1) // a change of source or market, not the start (the loop above handles it)
                .collect { (online, _) -> if (online) org.librehu.launcher.data.OnlineWallpaper.refreshIfDue(this@MainActivity, theme, force = true) }
        }
        lifecycleScope.launch {
            theme.settings
                .map { it.wallpaper == WallpaperKind.SYSTEM }
                .distinctUntilChanged()
                .collect(::showSystemWallpaper)
        }
        // LibreHU-service's rear view widget shows the live camera only while the dashboard can be seen.
        lifecycleScope.launch { snapshotFlow { screen.value }.collect { reportHome() } }
        hideSystemBars()
        if (intent?.action == TpmsWidget.ACTION_SHOW_TPMS) screen.value = Screen.TPMS
        if (intent?.action == ACTION_SHOW_OBD) screen.value = Screen.OBD
        intent?.let(::handleShortcut)
        if (!prefs.setupDone) screen.value = Screen.SETUP

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                // A launcher never finishes on back: go back to the dashboard (factory and ambient styles: to the
                // screen shown before, like the original systems).
                override fun handleOnBackPressed() {
                    val style = ThemeStore.get(this@MainActivity).settings.value.style
                    val previous = if (style == ThemeStyle.FACTORY || style == ThemeStyle.AMBIENT) trail.removeLastOrNull() else null
                    if (previous == null) trail.clear()
                    screen.value = previous ?: Screen.HOME
                }
            },
        )

        val actions =
            LauncherActions(
                launch = { c -> AppsRepository.launch(this, c) },
                togglePin = prefs::togglePin,
                movePin = prefs::movePin,
                show = {
                    when {
                        it == Screen.HOME -> trail.clear()
                        it != screen.value -> {
                            trail.remove(it)
                            trail.addLast(screen.value)
                            if (trail.size > 8) trail.removeFirst()
                        }
                    }
                    screen.value = it
                },
                volumeUp = headUnit::volumeUp,
                volumeDown = headUnit::volumeDown,
                volume = headUnit::volume,
                setVolume = headUnit::setVolume,
                exportSettings = {
                    val stamp = java.text.SimpleDateFormat("yyyyMMdd-HHmm", java.util.Locale.US).format(java.util.Date())
                    exportSettings.launch("librehu-launcher-$stamp.json")
                },
                importSettings = { importSettings.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                mediaToggle = media::togglePlay,
                mediaNext = media::next,
                mediaPrevious = media::previous,
                mediaSeek = media::seekTo,
                mediaEject = { media.eject() },
                mediaOpen = media::open,
                grantMediaAccess = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                addWidget = ::addWidget,
                removeWidget = { slot ->
                    widgets.delete(prefs.slots.value[slot] ?: LauncherPrefs.NO_WIDGET)
                    prefs.setSlot(slot, LauncherPrefs.NO_WIDGET)
                },
                resetWidgetSizes = prefs::resetSizes,
                uninstall = { pkg -> startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))) },
                forceStop = { pkg ->
                    val full = headUnit.forceStop(pkg)
                    Toast.makeText(this, if (full) R.string.force_stopped else R.string.force_stop_partial, Toast.LENGTH_LONG).show()
                },
                appInfo = { pkg ->
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
                },
                pickAppIcon = { key ->
                    iconFor = key
                    pickAppIcon.launch("image/*")
                },
                renameApp = { key, label -> apps.rename(key, label) },
                resetApp = { key -> apps.resetCustom(key) },
                setTheme = theme::update,
                pickImage = { pickImage.launch("image/*") },
                pickVideo = { pickVideo.launch("video/*") },
                setWallpaper = theme::setWallpaperKind,
                renewOnlineWallpaper = {
                    lifecycleScope.launch {
                        val ok = org.librehu.launcher.data.OnlineWallpaper.refreshIfDue(this@MainActivity, theme, force = true)
                        if (!ok) {
                            android.widget.Toast
                                .makeText(this@MainActivity, R.string.wallpaper_online_failed, android.widget.Toast.LENGTH_SHORT)
                                .show()
                        }
                    }
                },
                chooseLiveWallpaper = ::chooseLiveWallpaper,
                resetAll = {
                    prefs.reset().forEach(widgets::delete)
                    theme.reset()
                    StandbyStore.get(this).reset()
                    SosStore.get(this).reset()
                    LockStore.get(this).reset()
                    screen.value = Screen.SETUP
                },
                standby = { StandbyActivity.show(this) },
                sos = { startActivity(Intent(this, SosActivity::class.java)) },
                sosTest = { startActivity(Intent(this, SosActivity::class.java).putExtra(SosActivity.EXTRA_TEST, true)) },
                requestPermissions = { askPermissions.launch(it) },
                openHomeSettings = { openSettings(Settings.ACTION_HOME_SETTINGS) },
                openDreamSettings = { openSettings(Settings.ACTION_DREAM_SETTINGS) },
                finishSetup = {
                    prefs.setupDone = true
                    screen.value = Screen.HOME
                },
                power = ::power,
                canResetSoc = { headUnit.canResetSoc },
            )
        setContent {
            CarTheme {
                LauncherScreen(apps, prefs, media, widgets, theme, themeController, screen.value, actions)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        widgets.host.startListening()
        media.start()
        started = true
        reportHome()
    }

    override fun onStop() {
        started = false
        reportHome()
        media.stop()
        widgets.host.stopListening()
        super.onStop()
    }

    /** Tells LibreHU-service when the dashboard (and its widgets) is on screen or not. */
    private fun reportHome() {
        val visible = started && screen.value == Screen.HOME
        if (visible == homeReported) return
        homeReported = visible
        sendBroadcast(Intent(ACTION_HOME_VISIBLE).setPackage(SERVICE_PACKAGE).putExtra("visible", visible))
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home pressed while already home: back to the dashboard.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) screen.value = Screen.HOME
        // USB TPMS receiver plugged in (device filter): permission granted, connect.
        if (intent.action == UsbManager.ACTION_USB_DEVICE_ATTACHED) TpmsManager.get(this).connect()
        // TPMS widget tapped.
        if (intent.action == TpmsWidget.ACTION_SHOW_TPMS) screen.value = Screen.TPMS
        if (intent.action == ACTION_SHOW_OBD) screen.value = Screen.OBD
        handleShortcut(intent)
    }

    /** org.librehu.action.POWER_MENU / ALL_APPS (front panel touch keys of LibreHU-service, key mapping apps). */
    private fun handleShortcut(intent: Intent) {
        when (intent.action) {
            ACTION_POWER_MENU -> showPowerMenu()
            ACTION_ALL_APPS -> screen.value = Screen.APPS
        }
    }

    override fun onResume() {
        super.onResume()
        // Home pressed while locked: the lock screen comes back over the launcher.
        if (LockStore.get(this).locked) LockActivity.show(this)
        scheduleIdle()
        if (::theme.isInitialized) lifecycleScope.launch { org.librehu.launcher.data.OnlineWallpaper.refreshIfDue(this@MainActivity, theme) }
    }

    private fun power(choice: PowerChoice) {
        val ok =
            when (choice) {
                PowerChoice.LOCK -> {
                    LockActivity.lock(this)
                    true
                }

                PowerChoice.STANDBY -> {
                    StandbyActivity.show(this)
                    true
                }

                PowerChoice.REBOOT -> {
                    PowerActions.reboot(this)
                }

                PowerChoice.SHUTDOWN -> {
                    PowerActions.shutdown(this)
                }

                PowerChoice.RECOVERY -> {
                    PowerActions.rebootRecovery(this)
                }

                PowerChoice.BOOTLOADER -> {
                    PowerActions.rebootBootloader(this)
                }

                PowerChoice.MCU_RESET -> {
                    headUnit.resetSoc()
                }
            }
        if (!ok) Toast.makeText(this, R.string.power_failed, Toast.LENGTH_LONG).show()
    }

    override fun onPause() {
        main.removeCallbacks(idle)
        super.onPause()
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        scheduleIdle()
    }

    private fun scheduleIdle() {
        main.removeCallbacks(idle)
        val minutes =
            StandbyStore
                .get(this)
                .settings.value.idleMinutes
        if (minutes > 0) main.postDelayed(idle, minutes * 60_000L)
    }

    private fun openSettings(action: String) {
        try {
            startActivity(Intent(action))
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onDestroy() {
        apps.stop()
        headUnit.release()
        super.onDestroy()
    }

    // --- Widgets -------------------------------------------------------------------------------------------------

    private fun addWidget(
        slot: LauncherPrefs.Slot,
        provider: ComponentName,
    ) {
        val id = widgets.allocate()
        pending = slot to id
        if (widgets.bindIfAllowed(id, provider)) {
            configureOrSave(slot, id)
        } else {
            bindWidget.launch(
                Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider),
            )
        }
    }

    private fun configureOrSave(
        slot: LauncherPrefs.Slot,
        id: Int,
    ) {
        if (widgets.info(id)?.configure != null) {
            @Suppress("DEPRECATION")
            widgets.host.startAppWidgetConfigureActivityForResult(this, id, 0, REQUEST_CONFIGURE, null)
        } else {
            save(slot, id)
        }
    }

    @Deprecated("Widget configuration activities only report through onActivityResult")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?,
    ) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_CONFIGURE) return
        val (slot, id) = pending ?: return
        if (resultCode == Activity.RESULT_OK) save(slot, id) else cancelPending()
    }

    private fun save(
        slot: LauncherPrefs.Slot,
        id: Int,
    ) {
        val old = prefs.slots.value[slot] ?: LauncherPrefs.NO_WIDGET
        if (old != id) widgets.delete(old)
        prefs.setSlot(slot, id)
        pending = null
    }

    private fun cancelPending() {
        pending?.let { widgets.delete(it.second) }
        pending = null
    }

    // --- Wallpaper -----------------------------------------------------------------------------------------------

    private fun importWallpaper(
        error: Int,
        work: () -> Boolean,
    ) {
        lifecycleScope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching(work).getOrDefault(false) }
            if (!ok) Toast.makeText(this@MainActivity, error, Toast.LENGTH_LONG).show()
        }
    }

    /** Lets the Android wallpaper (static or live) show through the launcher window, like Launcher3 does. */
    private fun showSystemWallpaper(show: Boolean) {
        if (show) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
            window.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        }
    }

    private fun chooseLiveWallpaper() {
        val choices =
            listOf(
                Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER),
                Intent.createChooser(Intent(Intent.ACTION_SET_WALLPAPER), getString(R.string.wallpaper_live_choose)),
            )
        for (intent in choices) {
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
            }
        }
        Toast.makeText(this, R.string.wallpaper_live_error, Toast.LENGTH_LONG).show()
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    private companion object {
        /** Opens the OBD screen (e.g. from another app or a key mapping). */
        const val ACTION_SHOW_OBD = "org.librehu.launcher.action.SHOW_OBD"
        const val REQUEST_CONFIGURE = 2
        const val ACTION_POWER_MENU = "org.librehu.action.POWER_MENU"
        const val ACTION_ALL_APPS = "org.librehu.action.ALL_APPS"
        const val ACTION_HOME_VISIBLE = "org.librehu.action.HOME_VISIBLE"
        const val SERVICE_PACKAGE = "org.librehu.service"
    }
}
