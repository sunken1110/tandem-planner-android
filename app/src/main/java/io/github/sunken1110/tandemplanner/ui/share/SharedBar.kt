package io.github.sunken1110.tandemplanner.ui.share

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sunken1110.tandemplanner.data.SharedCalendar
import io.github.sunken1110.tandemplanner.ui.common.MemberDot
import io.github.sunken1110.tandemplanner.ui.common.colorOf
import io.github.sunken1110.tandemplanner.ui.common.memberLabel
import io.github.sunken1110.tandemplanner.ui.settings.SettingsButton
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/** Sync status must persist this long before it is shown, to avoid a flash on app start. */
private val STATUS_DEBOUNCE = 2_000.milliseconds

/**
 * Top bar of the calendar: members (color dot + name) on the left, a sync status
 * pill and the settings button on the right. Tapping the members chip opens the
 * share dialog.
 */
@Composable
fun SharedBar(calendar: SharedCalendar, onClick: () -> Unit, onSettings: () -> Unit) {
    val pill = Modifier
        .clip(RoundedCornerShape(50))
        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.75f))

    Row(verticalAlignment = Alignment.CenterVertically) {
        // Everything but the settings button shares the free width, so the button always fits.
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Measured before the status pill (which has a weight), so the names come first.
            Row(
                pill
                    .clickable(onClick = onClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val members = calendar.members
                if (members.isEmpty()) {
                    Text("공동 달력", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                members.forEachIndexed { i, uid ->
                    if (i > 0) Text("  ·  ", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MemberDot(color = calendar.colorOf(uid), size = 8.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        calendar.memberLabel(uid),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        // An equal share at most, so one long name can't hide the other.
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (members.size == 1) {
                    Text("  ·  초대하기", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                }
            }

            var showStatus by remember { mutableStateOf(false) }
            val busy = calendar.offline || calendar.pendingWrites
            LaunchedEffect(busy) {
                if (busy) delay(STATUS_DEBOUNCE)
                showStatus = busy
            }
            AnimatedVisibility(visible = showStatus, modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    if (calendar.offline) "오프라인 · 연결되면 자동 저장" else "저장 중…",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .then(pill)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        SettingsButton(onClick = onSettings)
    }
}
