package io.github.sunken1110.tandemplanner.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sunken1110.tandemplanner.ui.effects.rememberHaptics
import io.github.sunken1110.tandemplanner.ui.theme.ThemeChoice

/** Settings of this phone (not shared with the other member): the light/dark theme. */
@Composable
fun SettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    var theme by remember { mutableStateOf(ThemeChoice.current(context)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("설정") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("화면 테마", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeChoice.entries.forEachIndexed { i, choice ->
                        SegmentedButton(
                            selected = theme == choice,
                            onClick = {
                                if (theme != choice) {
                                    haptics.tick()
                                    theme = choice
                                    choice.apply(context)
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(i, ThemeChoice.entries.size),
                            // No check mark: the fill shows the choice, and the label keeps its place.
                            icon = {}
                        ) {
                            Text(choice.label, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    when (theme) {
                        ThemeChoice.SYSTEM -> "폰의 다크 모드 설정을 따라가요."
                        ThemeChoice.LIGHT -> "폰 설정과 상관없이 라이트로 보여요."
                        ThemeChoice.DARK -> "폰 설정과 상관없이 다크로 보여요."
                    } + " 이 폰에만 적용되고, 위젯은 폰 설정을 따라가요.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("확인") }
        }
    )
}

private val ThemeChoice.label: String
    get() = when (this) {
        ThemeChoice.SYSTEM -> "시스템"
        ThemeChoice.LIGHT -> "라이트"
        ThemeChoice.DARK -> "다크"
    }
