package org.librehu.launcher.ui

import android.content.Context
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.librehu.launcher.R

/**
 * Car rules shared by every screen of the launcher (audit of 05/12/2026, `headunit-car-ux`): the 76 dp touch target
 * of Google's Design for Driving, a focus ring for the steering-wheel and front keys, the selected state for TalkBack.
 */
internal val CAR_TARGET = 76.dp

/**
 * Car text sizes (audit 05/12/2026, `headunit-car-ux`): nothing under [Small] on a screen used while driving; a text
 * that no longer fits is shortened, not made smaller.
 */
internal object CarText {
    val Small = 20.sp
    val Body = 24.sp
    val Title = 28.sp
}

/**
 * A 3 dp accent ring while the element has the key focus. The styles take the press effect away
 * (`indication = null`), which took the focus mark away too; this one stays. Put it before the clickable.
 */
@Composable
internal fun Modifier.carFocus(shape: Shape = RectangleShape): Modifier {
    var focused by remember { mutableStateOf(false) }
    return this
        .onFocusChanged { focused = it.isFocused }
        .then(if (focused) Modifier.border(BorderStroke(3.dp, CarColors.Accent), shape) else Modifier)
}

/** The selected state said by TalkBack, not only by the colour (WCAG 1.4.1, 4.1.2). */
internal fun Modifier.carSelected(selected: Boolean): Modifier = if (selected) semantics { this.selected = true } else this

/**
 * True when Android's « Remove animations » is on (animator duration scale 0). The animated wallpapers then show one
 * still picture (WCAG 2.3.3, audit 05/12/2026); read once per screen.
 */
@Composable
internal fun animationsOff(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        runCatching { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }.getOrDefault(false)
    }
}

/**
 * An error that stays on screen until « Close » (audit 05/12/2026: failures were Toasts, gone after 2 to 3.5 s at the
 * bottom of the screen and missed while driving). Toasts stay for confirmations only.
 */
internal object CarNotice {
    val text: MutableState<String?> = mutableStateOf(null)

    fun error(
        context: Context,
        @StringRes id: Int,
        vararg args: Any,
    ) {
        text.value = context.getString(id, *args)
    }

    fun error(message: String) {
        text.value = message
    }
}

/** The [CarNotice] banner, at the top of the launcher, above every screen. */
@Composable
internal fun CarNoticeBanner() {
    val message = CarNotice.text.value ?: return
    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.TopCenter) {
        Row(
            Modifier
                .widthIn(max = 960.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CarColors.SurfaceHigh)
                .padding(start = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(Icons.Default.Warning, null, tint = NOTICE_RED, modifier = Modifier.size(32.dp))
            Text(
                message,
                color = CarColors.Text,
                fontSize = 20.sp,
                modifier = Modifier.weight(1f, fill = false).padding(vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Assertive },
            )
            Text(
                stringResource(R.string.close),
                color = CarColors.Accent,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                modifier =
                    Modifier
                        .heightIn(min = CAR_TARGET)
                        .widthIn(min = CAR_TARGET)
                        .carFocus(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { CarNotice.text.value = null }
                        .padding(horizontal = 20.dp)
                        .wrapContentHeight(),
            )
        }
    }
}

private val NOTICE_RED = Color(0xFFF28B82)
