package org.librehu.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Bundle
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlin.math.abs

/**
 * A Compose panel over every app, the lock screen included when Android lets it ([PanelLayer]), at the top centre of the
 * screen unless [show] places it elsewhere. It never takes the focus. Main thread only.
 *
 * The window stays attached once shown, without a surface while hidden (its root view is GONE): the first composition
 * is the slow part on the head unit. [close] takes it away for good.
 */
internal class OverlayWindow(
    private val context: Context,
    private val name: String,
    /**
     * A touch anywhere else, which still reaches the app below (FLAG_WATCH_OUTSIDE_TOUCH, as Android's own volume
     * panel does). Null: the panel does not follow them.
     */
    private val onOutside: (() -> Unit)? = null,
    private val content: @Composable () -> Unit,
) {
    private var root: Root? = null

    /** Layer that holds [root]. */
    private var layer: PanelLayer.Layer? = null
    private val onLayer = { moved() }

    var visible = false
        private set

    /** The panel follows a finger dragged on it, buttons included. */
    var movable = false

    /** Shows the panel where [place] puts it; false when Android refuses it (permission taken back). */
    fun show(place: WindowManager.LayoutParams.() -> Unit): Boolean {
        val r = attach(place) ?: return false
        if (visible) return true
        visible = true
        r.lifecycle.currentState = Lifecycle.State.RESUMED
        r.visibility = View.VISIBLE
        return true
    }

    fun hide() {
        if (!visible) return
        visible = false
        root?.let {
            it.visibility = View.GONE
            // Stopped: Compose draws no frame for a panel nobody sees.
            it.lifecycle.currentState = Lifecycle.State.CREATED
        }
    }

    fun close() {
        PanelLayer.forget(onLayer)
        drop()
    }

    /** Removes the window: the type of a window cannot change. */
    private fun drop() {
        hide()
        root?.let {
            runCatching { layer?.windows?.removeView(it) }
            it.lifecycle.currentState = Lifecycle.State.DESTROYED
        }
        root = null
        layer = null
    }

    /** Another layer: a panel on screen is shown again there at once, at the same place; a hidden one at its next use. */
    private fun moved() {
        val from = layer ?: return
        if (from === PanelLayer.current(context)) return
        val shown = visible
        val at = root?.layoutParams as? WindowManager.LayoutParams
        drop()
        if (shown) {
            show {
                x = at?.x ?: 0
                y = at?.y ?: 0
            }
        }
    }

    private fun attach(place: WindowManager.LayoutParams.() -> Unit): Root? {
        val wanted = PanelLayer.current(context)
        if (!visible && layer !== wanted) drop()
        val used = layer ?: wanted
        val lp =
            WindowManager
                .LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    used.type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or
                        (if (onOutside != null) WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH else 0),
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    title = "LibreHU $name"
                    windowAnimations = android.R.style.Animation_Toast
                    gravity = android.view.Gravity.TOP or android.view.Gravity.CENTER_HORIZONTAL
                    place()
                }
        root?.let {
            val now = it.layoutParams as WindowManager.LayoutParams
            if (now.copyFrom(lp) != 0) used.windows.updateViewLayout(it, now)
            return it
        }
        val r = Root()
        return try {
            used.windows.addView(r, lp)
            root = r
            layer = used
            PanelLayer.follow(onLayer)
            r
        } catch (e: RuntimeException) {
            Log.w("LibreHU", "$name: ${e.message}")
            r.lifecycle.currentState = Lifecycle.State.DESTROYED
            PanelLayer.refused(used)
            // Refused by the layer above the lock screen: the usual one.
            if (PanelLayer.current(context) !== used) attach(place) else null
        }
    }

    /** Root view of the window: sees the touches outside and the drags, and owns the lifecycle that Compose needs. */
    @SuppressLint("ViewConstructor")
    private inner class Root :
        FrameLayout(context),
        LifecycleOwner,
        SavedStateRegistryOwner {
        private val saved = SavedStateRegistryController.create(this)
        override val lifecycle = LifecycleRegistry(this)
        override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

        private val slop = ViewConfiguration.get(context).scaledTouchSlop
        private var downX = 0f
        private var downY = 0f
        private var fromX = 0
        private var fromY = 0
        private var dragging = false

        init {
            saved.performRestore(null as Bundle?)
            lifecycle.currentState = Lifecycle.State.CREATED
            visibility = GONE
            setViewTreeLifecycleOwner(this)
            setViewTreeSavedStateRegistryOwner(this)
            addView(ComposeView(context).apply { setContent { content() } })
        }

        override fun dispatchTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_OUTSIDE -> {
                    onOutside?.invoke()
                    return true
                }
                MotionEvent.ACTION_DOWN -> {
                    val lp = layoutParams as WindowManager.LayoutParams
                    downX = e.rawX
                    downY = e.rawY
                    fromX = lp.x
                    fromY = lp.y
                    dragging = false
                }
            }
            return super.dispatchTouchEvent(e)
        }

        /** Past the slop the finger moves the panel: the button under it gets a cancel, not a click. */
        override fun onInterceptTouchEvent(e: MotionEvent): Boolean = drag(e)

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(e: MotionEvent): Boolean = drag(e) || super.onTouchEvent(e)

        private fun drag(e: MotionEvent): Boolean {
            if (!movable || e.actionMasked != MotionEvent.ACTION_MOVE) return dragging
            val dx = (e.rawX - downX).toInt()
            val dy = (e.rawY - downY).toInt()
            if (abs(dx) > slop || abs(dy) > slop) dragging = true
            if (dragging) {
                val lp = layoutParams as WindowManager.LayoutParams
                val screen = resources.displayMetrics
                val side = ((screen.widthPixels - width) / 2).coerceAtLeast(0)
                lp.x = (fromX + dx).coerceIn(-side, side)
                lp.y = (fromY + dy).coerceIn(0, (screen.heightPixels - height).coerceAtLeast(0))
                layer?.windows?.updateViewLayout(this, lp)
            }
            return dragging
        }
    }
}
