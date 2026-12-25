package org.librehu.launcher.headunit

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.librehu.launcher.data.AaManeuver
import org.librehu.launcher.data.AndroidAutoLink
import org.librehu.launcher.data.ThemeStore
import org.librehu.launcher.system.Su
import org.librehu.launcher.ui.CarColors
import org.librehu.launcher.ui.OverlayTheme
import org.librehu.launcher.ui.OverlayWindow
import org.librehu.launcher.ui.PanelLayer
import org.librehu.launcher.ui.TurnCard
import kotlin.concurrent.thread

/**
 * Android Auto's directions in a popup over the other screens (FM, music, home…): each new direction, then once more
 * when it comes close ([REMIND_METERS]), for [SHOW_MS]. Never over Android Auto itself, which shows the maneuver
 * already: Open Headunit LibreHU says with each NAVIGATION_UPDATE whether its projection is in front
 * ([AaManeuver.projectionOnScreen]). A touch on it brings Android Auto to the front, a touch elsewhere closes it. Switched in Settings → Look
 * ([org.librehu.launcher.data.ThemeSettings.aaTurnPopup]); drawn as an overlay window, which needs the
 * SYSTEM_ALERT_WINDOW app-op: granted by root (`appops set`) or by the user in Android's settings. Over the lock screen
 * and the screen saver too, with the window layer of [PanelLayer].
 */
object TurnPopup {
    private const val SHOW_MS = 6_000L
    private const val REMIND_METERS = 200

    /**
     * The LibreHU ROM, then LibreHU-service (3 minutes after the start), write Android's list of accessibility services
     * too: this app comes after them.
     */
    private const val LOCK_SCREEN_DELAY_MS = 4 * 60_000L

    private val main = Handler(Looper.getMainLooper())
    private var started = false
    private var lastKey: String? = null
    private var reminded = false
    private var shown by mutableStateOf<AaManeuver?>(null)
    private var window: OverlayWindow? = null
    private val hide = Runnable { remove() }

    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        if (ThemeStore.get(app).settings.value.aaTurnPopup) {
            ensurePermission(app, ask = false)
            main.postDelayed({ reachLockScreen(app) }, (LOCK_SCREEN_DELAY_MS - SystemClock.elapsedRealtime()).coerceAtLeast(0))
        }
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            AndroidAutoLink.maneuver.collect { onManeuver(app, it) }
        }
    }

    /** Over the lock screen too (option, on by default): with root, nothing to allow by hand. */
    private fun reachLockScreen(app: Context) {
        val s = ThemeStore.get(app).settings.value
        if (s.aaTurnPopup && s.aaTurnLockScreen) thread(name = "panel-layer") { PanelLayer.enableWithRoot(app) }
    }

    private fun onManeuver(
        context: Context,
        m: AaManeuver?,
    ) {
        if (m == null) {
            lastKey = null
            remove()
            return
        }
        val key = "${m.action}|${m.road}|${m.side}"
        val show =
            if (key != lastKey) {
                lastKey = key
                // Already close when announced: the announcement is the reminder.
                reminded = m.distanceMeters in 0..REMIND_METERS
                true
            } else if (!reminded && m.distanceMeters in 0..REMIND_METERS) {
                reminded = true
                true
            } else {
                false
            }
        if (m.projectionOnScreen) {
            remove()
            return
        }
        // The distance of a popup on screen follows the updates.
        if (window?.visible == true) shown = m
        if (show && ThemeStore.get(context).settings.value.aaTurnPopup && PanelLayer.canShow(context)) show(context, m)
    }

    private fun show(
        context: Context,
        m: AaManeuver,
    ) {
        shown = m
        val w =
            window ?: OverlayWindow(context, "turn", onOutside = ::remove) {
                shown?.let {
                    OverlayTheme(CarColors.palette.dark, CarColors.palette.accent) {
                        TurnCard(it) {
                            AndroidAutoLink.show(context)
                            remove()
                        }
                    }
                }
            }.also { window = it }
        if (!w.show {}) return
        main.removeCallbacks(hide)
        main.postDelayed(hide, SHOW_MS)
    }

    private fun remove() {
        main.removeCallbacks(hide)
        window?.hide()
    }

    private fun canDraw(context: Context) = Settings.canDrawOverlays(context)

    /**
     * Gets the overlay permission: by root first (`appops set … SYSTEM_ALERT_WINDOW allow`), else, when [ask], Android's
     * screen for it.
     */
    fun ensurePermission(
        context: Context,
        ask: Boolean,
    ) {
        val app = context.applicationContext
        if (canDraw(app)) return
        Thread({
            val granted =
                runCatching {
                    val p = ProcessBuilder(*Su.argv("appops set ${app.packageName} SYSTEM_ALERT_WINDOW allow")).redirectErrorStream(true).start()
                    p.inputStream.readBytes()
                    p.waitFor() == 0
                }.getOrDefault(false)
            if ((!granted || !canDraw(app)) && ask && !PanelLayer.canShow(app)) {
                main.post {
                    runCatching {
                        app.startActivity(
                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${app.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                }
            }
        }, "turn-popup-permission").start()
    }
}
