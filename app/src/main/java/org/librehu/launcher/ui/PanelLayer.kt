package org.librehu.launcher.ui

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.librehu.launcher.data.ThemeStore
import org.librehu.launcher.system.EnabledServices
import org.librehu.launcher.system.Su
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Where the panels over the apps ([OverlayWindow]) are drawn.
 *
 * "Display over other apps" (TYPE_APPLICATION_OVERLAY) is below the lock screen and the screen saver in Android's order
 * of windows (`WindowManagerPolicy.getWindowLayerFromTypeLw`: 12, against 13 / 14 for the screen saver and 17 for the
 * lock screen), and Android hides every window below the lock screen. The only type above them that an app without
 * Android's own signature may use is TYPE_ACCESSIBILITY_OVERLAY (30), with the window manager of an accessibility
 * service: [PanelLayerService]. While that service is not enabled, or with the option off, the panels keep the usual type.
 */
internal object PanelLayer {
    /** A window manager with the token it adds, and the type of the windows it takes. */
    class Layer(
        val windows: WindowManager,
        val type: Int,
    )

    private const val TAG = "LibreHU-Panels"

    private val listeners = CopyOnWriteArraySet<() -> Unit>()

    /** Layer of the accessibility service, while Android keeps it connected. */
    @Volatile
    private var top: Layer? = null

    @Volatile
    private var usual: Layer? = null

    private val _connected = MutableStateFlow(false)

    /** True while the accessibility service is there: the panels can show over the lock screen. */
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    /** The panels show over the lock screen: accessibility service there, and the user's option on. Any thread. */
    fun overLockScreen(context: Context): Boolean = highest(context) != null

    /** False when Android lets no panel show at all. Any thread. */
    fun canShow(context: Context): Boolean = overLockScreen(context) || Settings.canDrawOverlays(context)

    /** The layer for a new window. Main thread. */
    fun current(context: Context): Layer = highest(context) ?: usual(context)

    /** [layer] took no window (accessibility service being stopped): the usual one from now on. */
    fun refused(layer: Layer) {
        if (layer === top) disconnected()
    }

    /** [listener] is told, on the main thread, each time the accessibility service comes or goes. */
    fun follow(listener: () -> Unit) {
        listeners += listener
    }

    fun forget(listener: () -> Unit) {
        listeners -= listener
    }

    fun connected(service: AccessibilityService) {
        top = Layer(service.getSystemService(WindowManager::class.java), WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY)
        _connected.value = true
        listeners.forEach { it() }
    }

    /** Android has already removed the windows of the service: the listeners show theirs again in the usual layer. */
    fun disconnected() {
        if (top == null) return
        top = null
        _connected.value = false
        listeners.forEach { it() }
    }

    private fun highest(context: Context): Layer? = top.takeIf { ThemeStore.get(context).settings.value.aaTurnLockScreen }

    private fun usual(context: Context): Layer =
        usual ?: Layer(
            context.applicationContext.getSystemService(WindowManager::class.java),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        ).also { usual = it }

    private fun component(context: Context) = ComponentName(context, PanelLayerService::class.java).flattenToString()

    private fun list(context: Context): String? = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)

    private fun enabled(context: Context) = EnabledServices.contains(list(context), component(context))

    /** Enables the accessibility service with root, the others kept. Blocking: off the main thread. False without root. */
    fun enableWithRoot(context: Context): Boolean {
        if (enabled(context)) return true
        // Asks for root before reading the list: a prompt can stay for long, and other apps write the list too.
        if (!root("id")) return false
        val services = EnabledServices.add(list(context), component(context)).replace("'", "'\\''")
        val put = "settings put secure"
        root("$put ${Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES} '$services' && $put ${Settings.Secure.ACCESSIBILITY_ENABLED} 1")
        return enabled(context).also { Log.i(TAG, "accessibility service by root: ${if (it) "enabled" else "refused"}") }
    }

    private fun root(command: String): Boolean =
        runCatching {
            val p = ProcessBuilder(*Su.argv(command)).redirectErrorStream(true).start()
            p.outputStream.close()
            p.inputStream.readBytes()
            p.waitFor() == 0
        }.getOrDefault(false)
}

/**
 * Accessibility service that only lends its window layer to the panels ([PanelLayer]): it asks for no event and cannot
 * read the screen (res/xml/panel_layer_service.xml).
 */
class PanelLayerService : AccessibilityService() {
    override fun onServiceConnected() = PanelLayer.connected(this)

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        PanelLayer.disconnected()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        PanelLayer.disconnected()
        super.onDestroy()
    }
}
