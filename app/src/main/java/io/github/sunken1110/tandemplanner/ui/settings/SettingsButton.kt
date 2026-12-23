package io.github.sunken1110.tandemplanner.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Round button at the right end of the top bar that opens [SettingsDialog]. */
@Composable
fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onSurface
    Box(
        modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "설정" },
        contentAlignment = Alignment.Center
    ) {
        // Two sliders, drawn with strokes like the checklist icon.
        Canvas(Modifier.size(18.dp)) {
            val stroke = size.width * 0.09f
            val knob = size.width * 0.12f
            fun slider(y: Float, knobX: Float) {
                val gap = knob + stroke / 2
                drawLine(color, Offset(stroke, y), Offset(knobX - gap, y), stroke, StrokeCap.Round)
                drawLine(color, Offset(knobX + gap, y), Offset(size.width - stroke, y), stroke, StrokeCap.Round)
                drawCircle(color, radius = knob, center = Offset(knobX, y), style = Stroke(stroke))
            }
            slider(y = size.height * 0.3f, knobX = size.width * 0.66f)
            slider(y = size.height * 0.7f, knobX = size.width * 0.34f)
        }
    }
}
