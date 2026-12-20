package org.librehu.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import org.librehu.launcher.R

/**
 * The volume panel opened by the single volume button of the rail (Settings → Customisation → Volume buttons → One
 * button): − / slider / + and the level, 76 dp keys. Closes by itself [VOLUME_PANEL_MS] after the last touch, like an
 * on-screen display while driving (`headunit-car-ux`: overlays 6 s at most), or on a touch outside / Back.
 */
@Composable
internal fun VolumePanel(
    actions: LauncherActions,
    onDismiss: () -> Unit,
) {
    var volume by remember { mutableStateOf(actions.volume()) }
    var dragging by remember { mutableStateOf(false) }
    var touched by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            if (!dragging) volume = actions.volume()
            delay(500)
        }
    }
    LaunchedEffect(touched, dragging) {
        if (dragging) return@LaunchedEffect
        delay(VOLUME_PANEL_MS)
        onDismiss()
    }

    fun step(up: Boolean) {
        touched++
        if (up) actions.volumeUp() else actions.volumeDown()
        volume = actions.volume()
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(0.85f)
                    .clip(RoundedCornerShape(32.dp))
                    .background(CarColors.Surface)
                    // A touch on the panel itself does not close it.
                    .clickable(interactionSource = null, indication = null) { touched++ }
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.volume_panel), color = CarColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VolumeKey(up = false) { step(up = false) }
                    Slider(
                        value = volume.first.toFloat(),
                        onValueChange = {
                            dragging = true
                            volume = it.toInt() to volume.second
                            actions.setVolume(it.toInt())
                        },
                        onValueChangeFinished = {
                            dragging = false
                            touched++
                        },
                        valueRange = 0f..volume.second.coerceAtLeast(1).toFloat(),
                        modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                        colors = SliderDefaults.colors(thumbColor = CarColors.Accent, activeTrackColor = CarColors.Accent),
                    )
                    Text(
                        "${volume.first}",
                        color = CarColors.Text,
                        fontSize = 24.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(56.dp),
                    )
                    VolumeKey(up = true) { step(up = true) }
                }
            }
        }
    }
}

@Composable
private fun VolumeKey(
    up: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(if (up) R.string.volume_up else R.string.volume_down)
    Box(
        Modifier
            .size(CAR_TARGET)
            .clip(CircleShape)
            .background(CarColors.SurfaceHigh)
            .carFocus(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (up) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeDown,
            null,
            tint = CarColors.Text,
            modifier = Modifier.size(36.dp),
        )
    }
}

/** `headunit-car-ux`: an on-screen display stays 6 s at most. */
private const val VOLUME_PANEL_MS = 6_000L
