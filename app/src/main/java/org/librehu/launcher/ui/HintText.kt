package org.librehu.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.librehu.launcher.R

/**
 * Above this many characters a setting's explanation is a paragraph (Google Design for Driving: 120 at most per text,
 * `headunit-car-ux`; audit of 05/12/2026: 61 such texts).
 */
private const val HINT_MAX = 120

/**
 * A setting's explanation: in full when short; otherwise its first two lines and an (i) key that shows the whole
 * text in a dialog. The pages stay short and nothing is lost (the 20 translations are kept as they are).
 */
@Composable
internal fun HintText(
    text: String,
    color: Color = CarColors.TextDim,
    fontFamily: FontFamily? = null,
) {
    if (text.length <= HINT_MAX) {
        Text(text, color = color, fontSize = CarText.Small, fontFamily = fontFamily)
        return
    }
    var open by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text,
            color = color,
            fontSize = CarText.Small,
            fontFamily = fontFamily,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .size(CAR_TARGET)
                .clip(CircleShape)
                .carFocus(CircleShape)
                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.more_info)) { open = true },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Info, stringResource(R.string.more_info), tint = CarColors.Accent, modifier = Modifier.size(32.dp))
        }
    }
    if (open) HintDialog(text) { open = false }
}

/** The whole explanation, scrollable, closed by « Close », Back or a touch outside. */
@Composable
private fun HintDialog(
    text: String,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth(0.85f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CarColors.Surface)
                    .clickable(interactionSource = null, indication = null) {}
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text,
                    color = CarColors.Text,
                    fontSize = CarText.Body,
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                )
                Text(
                    stringResource(R.string.close),
                    color = CarColors.Accent,
                    fontSize = CarText.Small,
                    fontWeight = FontWeight.Medium,
                    modifier =
                        Modifier
                            .align(Alignment.End)
                            .heightIn(min = CAR_TARGET)
                            .clip(RoundedCornerShape(16.dp))
                            .carFocus(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .padding(horizontal = 24.dp)
                            .wrapContentHeight(),
                )
            }
        }
    }
}
