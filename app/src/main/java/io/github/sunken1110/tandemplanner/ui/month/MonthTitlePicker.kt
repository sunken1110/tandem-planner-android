package io.github.sunken1110.tandemplanner.ui.month

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.sunken1110.tandemplanner.ui.common.GlyphButton
import io.github.sunken1110.tandemplanner.ui.effects.rememberHaptics
import io.github.sunken1110.tandemplanner.ui.effects.rememberReduceMotion
import java.time.YearMonth
import kotlin.math.abs

private const val PICKER_IN_MS = 180
private const val PICKER_OUT_MS = 120
private const val MONTHS_PER_ROW = 4

// Year change inside the popup: the year strip and the month board move together.
private const val YEAR_SLIDE_MS = 350
private val YEAR_FONT_SIZE = 16.sp
/**
 * Distance between two years on the strip, in multiples of the scaled font size, so they
 * never overlap. (A large sp value wouldn't do: Android scales it less than small text.)
 */
private const val YEAR_STEP_EM = 3.5f
/** Above this font scale the side years don't fit next to the arrows and are hidden. */
private const val SIDE_YEAR_MAX_FONT_SCALE = 1.2f
private const val SIDE_YEAR_SCALE = 0.72f
private const val SIDE_YEAR_ALPHA = 0.4f

/**
 * The month view's title ("12월 ▾", or "2027년 / 1월 ▾" for another year than
 * [today]'s). Tapping it opens a small popup to jump straight to any month of
 * [years]; back or a tap outside closes the popup without moving.
 *
 * @param canOpen checked on tap: false while this month is sliding out.
 * @param onPick called with the picked month, never with [yearMonth] itself.
 */
@Composable
fun MonthTitlePicker(
    yearMonth: YearMonth,
    today: YearMonth,
    years: IntRange,
    canOpen: () -> Boolean = { true },
    onPick: (YearMonth) -> Unit
) {
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()
    // Stays composed while the closing animation runs.
    var picker by remember { mutableStateOf(MutableTransitionState(false)) }

    Box {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClickLabel = "달 고르기", role = Role.Button) {
                    if (!canOpen()) return@clickable
                    haptics.tap()
                    picker.targetState = true
                }
                .semantics { contentDescription = "${yearMonth.year}년 ${yearMonth.monthValue}월" }
                .heightIn(min = 48.dp)
                .padding(horizontal = 4.dp)
        ) {
            // Another year's month gets its year above it ("2027년 / 1월"), so moving
            // past December reads as a new year, not as this year's January.
            if (yearMonth.year != today.year) {
                Text(
                    "${yearMonth.year}년",
                    fontSize = 11.sp,
                    lineHeight = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {}
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clearAndSetSemantics {}) {
                Text("${yearMonth.monthValue}월", fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Text(
                    "▾",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 3.dp)
                )
            }
        }

        if (picker.currentState || picker.targetState) {
            val gap = with(LocalDensity.current) { 4.dp.roundToPx() }
            val margin = with(LocalDensity.current) { 12.dp.roundToPx() }
            Popup(
                popupPositionProvider = remember(gap, margin) { CenteredBelowAnchor(gap, margin) },
                onDismissRequest = { picker.targetState = false },
                properties = PopupProperties(focusable = true)
            ) {
                // The title sits near the screen's right edge, so the popup is pushed
                // left of center; it grows out of the title's side.
                val origin = TransformOrigin(0.75f, 0f)
                AnimatedVisibility(
                    visibleState = picker,
                    enter = if (reduceMotion) fadeIn(tween(PICKER_IN_MS)) else {
                        fadeIn(tween(PICKER_IN_MS)) +
                            scaleIn(tween(PICKER_IN_MS, easing = FastOutSlowInEasing), initialScale = 0.9f, transformOrigin = origin)
                    },
                    exit = if (reduceMotion) fadeOut(tween(PICKER_OUT_MS)) else {
                        fadeOut(tween(PICKER_OUT_MS)) +
                            scaleOut(tween(PICKER_OUT_MS), targetScale = 0.96f, transformOrigin = origin)
                    }
                ) {
                    MonthPickerCard(yearMonth, today, years, onPick = { picked ->
                        haptics.tap()
                        if (picked == yearMonth) {
                            picker.targetState = false
                        } else {
                            // Gone at once: a closing popup would be dragged along
                            // with this month as it slides out.
                            picker = MutableTransitionState(false)
                            onPick(picked)
                        }
                    })
                }
            }
        }
    }
}

/**
 * The popup's card: the year strip between "‹" and "›", and that year's months, four
 * per row. Changing the year slides both sideways, so it reads as moving to another year.
 */
@Composable
private fun MonthPickerCard(
    current: YearMonth,
    today: YearMonth,
    years: IntRange,
    onPick: (YearMonth) -> Unit
) {
    val haptics = rememberHaptics()
    val reduceMotion = rememberReduceMotion()
    val colors = MaterialTheme.colorScheme
    // Starts at the viewed year each time the popup opens.
    var pickedYear by remember { mutableIntStateOf(current.year) }
    // The range moves on at New Year, also while the popup is open.
    val year = pickedYear.coerceIn(years)

    Surface(
        shape = RoundedCornerShape(16.dp),
        // Opaque (a see-through popup would show the calendar behind it).
        color = lerp(colors.surface, colors.primary, if (isSystemInDarkTheme()) 0.14f else 0.07f),
        border = BorderStroke(0.5.dp, colors.primary.copy(alpha = 0.45f)),
        modifier = Modifier.width(300.dp)
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(top = 4.dp, bottom = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                GlyphButton("‹", "이전 해", onClick = { haptics.tap(); pickedYear = year - 1 }, enabled = year - 1 in years)
                YearStrip(year, years, onYearChange = { haptics.tap(); pickedYear = it }, Modifier.weight(1f))
                GlyphButton("›", "다음 해", onClick = { haptics.tap(); pickedYear = year + 1 }, enabled = year + 1 in years)
            }

            AnimatedContent(
                targetState = year,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn() togetherWith fadeOut()
                    } else {
                        val side = if (targetState > initialState) 1 else -1
                        val slide = tween<IntOffset>(YEAR_SLIDE_MS, easing = FastOutSlowInEasing)
                        // The fades keep boards from showing through each other on quick taps.
                        val fade = tween<Float>(YEAR_SLIDE_MS)
                        (slideInHorizontally(slide) { it * side } + fadeIn(fade)) togetherWith
                            (slideOutHorizontally(slide) { -it * side } + fadeOut(fade))
                    }
                },
                label = "pickerYear"
            ) { shownYear ->
                // The side padding is inside the board, so it slides to the card's edges.
                Column(Modifier.padding(horizontal = 10.dp)) {
                    (1..12).chunked(MONTHS_PER_ROW).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { month ->
                                val cell = YearMonth.of(shownYear, month)
                                MonthCell(
                                    month = cell,
                                    isCurrent = cell == current,
                                    isToday = cell == today,
                                    // The board sliding out still takes taps: ignore them.
                                    onClick = { if (shownYear == year) onPick(cell) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * [year] in the middle with its neighbors of [years] small and faint at its sides.
 * When [year] changes, the whole strip moves over until the new year is in the middle.
 * Tapping a side year moves to it, like the arrow on that side.
 */
@Composable
private fun YearStrip(
    year: Int,
    years: IntRange,
    onYearChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnYearChange by rememberUpdatedState(onYearChange)
    val position = animateFloatAsState(
        year.toFloat(),
        if (rememberReduceMotion()) snap() else tween(YEAR_SLIDE_MS, easing = FastOutSlowInEasing),
        label = "yearStrip"
    )
    val sideAlpha = if (LocalDensity.current.fontScale <= SIDE_YEAR_MAX_FONT_SCALE) SIDE_YEAR_ALPHA else 0f
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clipToBounds()
            // Everything beside the middle year counts as the side year, since its text
            // is small. TalkBack uses the arrows instead.
            .pointerInput(year, years, sideAlpha) {
                if (sideAlpha == 0f) return@pointerInput // hidden, so nothing to tap
                detectTapGestures { tap ->
                    val fromMiddle = tap.x - size.width / 2f
                    if (abs(fromMiddle) < YEAR_FONT_SIZE.toPx() * YEAR_STEP_EM / 2) return@detectTapGestures
                    val tapped = if (fromMiddle < 0) year - 1 else year + 1
                    if (tapped in years) currentOnYearChange(tapped)
                }
            }
            // One text for TalkBack, which reads the new year after "이전 해" / "다음 해".
            .clearAndSetSemantics {
                contentDescription = "${year}년"
                liveRegion = LiveRegionMode.Polite
            }
    ) {
        years.forEach { y ->
            key(y) {
                Text(
                    if (y == year) "${y}년" else "$y",
                    fontSize = YEAR_FONT_SIZE,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.graphicsLayer {
                        // In years from the middle; read here, so only the layer updates per frame.
                        val offset = y - position.value
                        val distance = abs(offset)
                        val side = distance.coerceAtMost(1f)
                        translationX = offset * YEAR_FONT_SIZE.toPx() * YEAR_STEP_EM
                        scaleX = 1f + (SIDE_YEAR_SCALE - 1f) * side
                        scaleY = scaleX
                        // Full in the middle, faint one year away, gone at two.
                        alpha = if (distance <= 1f) 1f + (sideAlpha - 1f) * distance
                        else sideAlpha * (2f - distance).coerceAtLeast(0f)
                    }
                )
            }
        }
    }
}

/**
 * One month: filled when it is the viewed one, outlined when today is in it,
 * and filled with a dot when it is both.
 */
@Composable
private fun MonthCell(
    month: YearMonth,
    isCurrent: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(12.dp)
    val textColor = when {
        isCurrent -> colors.onPrimary
        isToday -> colors.primary
        else -> colors.onSurface
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .padding(3.dp)
            .clip(shape)
            .then(
                when {
                    isCurrent -> Modifier.background(colors.primary)
                    isToday -> Modifier.border(1.5.dp, colors.primary, shape)
                    else -> Modifier
                }
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                selected = isCurrent
                contentDescription = "${month.year}년 ${month.monthValue}월" + if (isToday) ", 이번 달" else ""
            }
            .heightIn(min = 44.dp)
    ) {
        Text(
            "${month.monthValue}월",
            fontSize = 15.sp,
            fontWeight = if (isCurrent || isToday) FontWeight.Medium else FontWeight.Normal,
            color = textColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics {}
        )
        if (isCurrent && isToday) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(4.dp)
                    .background(textColor, CircleShape)
            )
        }
    }
}

/**
 * Puts a popup just below its anchor, centered on it, moved in to stay [margin]
 * inside the screen.
 */
private class CenteredBelowAnchor(private val gap: Int, private val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val x = (anchorBounds.center.x - popupContentSize.width / 2)
            .coerceAtMost(windowSize.width - margin - popupContentSize.width)
            .coerceAtLeast(margin)
        val y = (anchorBounds.bottom + gap)
            .coerceAtMost(windowSize.height - margin - popupContentSize.height)
            .coerceAtLeast(margin)
        return IntOffset(x, y)
    }
}
