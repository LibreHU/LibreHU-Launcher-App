@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package org.librehu.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Straight
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.librehu.launcher.data.AaManeuver
import java.util.Locale

/** Android Auto's next direction: the arrow, the distance and what to do, then the road and the arrival time. */
@Composable
internal fun TurnCard(
    m: AaManeuver,
    onClick: () -> Unit,
) {
    val screen = LocalConfiguration.current.screenWidthDp.dp
    val lines = if (screen < 600.dp) 2 else 1
    Surface(
        onClick = onClick,
        // At most 60 % of the screen, so that a long road name does not cover it all; the window keeps room for the shadow.
        modifier = Modifier.padding(12.dp).widthIn(max = maxOf(screen * 0.6f, 336.dp)),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 6.dp,
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 28.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(Modifier.size(if (lines > 1) 64.dp else 80.dp), shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                Box(contentAlignment = Alignment.Center) {
                    val arrow =
                        when (m.side) {
                            1 -> Icons.Default.TurnLeft
                            2 -> Icons.Default.TurnRight
                            else -> Icons.Default.Straight
                        }
                    Icon(arrow, null, Modifier.size(if (lines > 1) 40.dp else 56.dp))
                }
            }
            Column {
                Text(
                    listOf(distance(m.distanceMeters), m.action).filter { it.isNotEmpty() }.joinToString(" · "),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    maxLines = lines,
                    overflow = TextOverflow.Ellipsis,
                )
                if (m.road.isNotEmpty() || m.arrival.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (m.road.isNotEmpty()) {
                            Text(
                                m.road,
                                Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = lines,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (m.arrival.isNotEmpty()) {
                            Icon(Icons.Default.Flag, null, Modifier.size(24.dp))
                            Text(m.arrival, style = MaterialTheme.typography.bodyLargeEmphasized, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

private fun distance(meters: Int): String =
    when {
        meters < 0 -> ""
        meters < 1000 -> "${(meters / 10) * 10} m"
        else -> String.format(Locale.getDefault(), "%.1f km", meters / 1000f)
    }
