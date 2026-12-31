package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CampusTheme
import kotlin.math.roundToInt

/**
 * Flat, high-contrast circular progress ring capped at 100% fill.
 * Always displays the actual [activeMinutes] total in the center even above [goalMinutes].
 */
@Composable
fun ActiveMinutesRing(
  activeMinutes: Int,
  goalMinutes: Int,
  modifier: Modifier = Modifier,
  ringSize: Dp = 204.dp,
  strokeWidth: Dp = 18.dp,
) {
  val cappedFraction =
    if (goalMinutes <= 0) 0f else (activeMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
  val animatedSweep by animateFloatAsState(
    targetValue = cappedFraction * 360f,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
    label = "active_ring_sweep",
  )

  val rawPercent =
    if (goalMinutes <= 0) 0 else ((activeMinutes.toFloat() / goalMinutes.toFloat()) * 100f).roundToInt()
  val ringTrackColor = CampusTheme.colors.ringTrack
  val ringProgressColor = CampusTheme.colors.ringProgress
  val ringDescription = stringResource(
    R.string.today_ring_cd,
    activeMinutes,
    goalMinutes,
    rawPercent.coerceAtMost(100),
  )

  Box(
    modifier = modifier
      .size(ringSize)
      .testTag("active_minutes_ring")
      .clearAndSetSemantics { contentDescription = ringDescription },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = strokeWidth.toPx()
      val inset = strokePx / 2f
      val arcSize = Size(size.width - strokePx, size.height - strokePx)
      val topLeft = Offset(inset, inset)

      drawArc(
        color = ringTrackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = topLeft,
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )

      if (animatedSweep > 0.5f) {
        drawArc(
          color = ringProgressColor,
          startAngle = -90f,
          sweepAngle = animatedSweep,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = activeMinutes.toString(),
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("today_active_minutes_value"),
      )
      Text(
        text = stringResource(R.string.today_subtitle_active_minutes),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
