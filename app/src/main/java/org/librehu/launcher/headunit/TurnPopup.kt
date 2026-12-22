package org.librehu.launcher.headunit

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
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
import org.librehu.launcher.ui.TurnCard

/**
 * Android Auto's directions in a popup over the other screens (FM, music, home…): each new direction, then once more
 * when it comes close ([REMIND_METERS]), for [SHOW_MS]. Never over Android Auto itself, which shows the maneuver
 * already: Open Headunit LibreHU says with each NAVIGATION_UPDATE whether its projection is in front
 * ([AaManeuver.projectionOnScreen]). A touch on it brings Android Auto to the front, a touch elsewhere closes it. Switched in Settings → Look
 * ([org.librehu.launcher.data.ThemeSettings.aaTurnPopup]); drawn as an overlay window, which needs the
 * SYSTEM_ALERT_WINDOW app-op: granted by root (`appops set`) or by the user in Android's settings.
 */
object TurnPopup {
    private const val SHOW_MS = 6_000L
    private const val REMIND_METERS = 200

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
        if (ThemeStore.get(app).settings.value.aaTurnPopup) ensurePermission(app, ask = false)
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).launch {
            AndroidAutoLink.maneuver.collect { onManeuver(app, it) }
        }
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
        if (show && ThemeStore.get(context).settings.value.aaTurnPopup && canDraw(context)) show(context, m)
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
            if ((!granted || !canDraw(app)) && ask) {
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
