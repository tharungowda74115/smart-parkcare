package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.InstrumentSansFontFamily
import com.example.ui.theme.MonoTextStyle
import com.example.ui.theme.ParkTheme
import kotlin.math.roundToInt

@Composable
fun InteractiveParkMap(
  pinXFraction: Float,
  pinYFraction: Float,
  onPinMoved: (Float, Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MaterialTheme.colorScheme
  val statusColors = ParkTheme.status
  val textMeasurer = rememberTextMeasurer()

  val labelStyle =
    MaterialTheme.typography.bodySmall.copy(
      fontFamily = InstrumentSansFontFamily,
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
    )

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxWidth()
        .height(192.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(statusColors.mapGrass)
        .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
        .semantics { contentDescription = "Interactive park map for adjusting complaint pin" }
        .testTag("interactive_park_map")
        .pointerInput(Unit) {
          detectTapGestures { offset ->
            val xFrac = (offset.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
            val yFrac = (offset.y / size.height.toFloat()).coerceIn(0.22f, 0.92f)
            onPinMoved(xFrac, yFrac)
          }
        }
        .pointerInput(Unit) {
          detectDragGestures { change, _ ->
            change.consume()
            val xFrac = (change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
            val yFrac = (change.position.y / size.height.toFloat()).coerceIn(0.22f, 0.92f)
            onPinMoved(xFrac, yFrac)
          }
        },
  ) {
    val widthPx = constraints.maxWidth.toFloat()
    val heightPx = constraints.maxHeight.toFloat()

    // Park pathways, pond, trees, and labels matching Stitch SVG (360x192 viewBox)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val sx = size.width / 360f
      val sy = size.height / 192f

      // Lawn background
      drawRect(color = statusColors.mapGrass)

      // Horizontal curved main trail
      val mainTrail =
        Path().apply {
          moveTo(0f, 110f * sy)
          quadraticTo(110f * sx, 85f * sy, 190f * sx, 120f * sy)
          quadraticTo(270f * sx, 155f * sy, 360f * sx, 95f * sy)
        }
      drawPath(
        path = mainTrail,
        color = Color.White,
        style = Stroke(width = 10f * sx, cap = StrokeCap.Round),
      )

      // Vertical curved cross path
      val crossPath =
        Path().apply {
          moveTo(140f * sx, 0f)
          quadraticTo(160f * sx, 95f * sy, 145f * sx, 192f * sy)
        }
      drawPath(
        path = crossPath,
        color = Color.White,
        style = Stroke(width = 8f * sx, cap = StrokeCap.Round),
      )

      // Pond ellipse
      drawOval(
        color = statusColors.infoContainer,
        topLeft = Offset((265f - 44f) * sx, (54f - 26f) * sy),
        size = Size(88f * sx, 52f * sy),
      )
      drawOval(
        color = colors.inversePrimary,
        topLeft = Offset((265f - 44f) * sx, (54f - 26f) * sy),
        size = Size(88f * sx, 52f * sy),
        style = Stroke(width = 1.5f * sx),
      )

      // Tree clusters
      drawCircle(
        color = colors.secondaryContainer,
        radius = 24f * sx,
        center = Offset(72f * sx, 52f * sy),
      )
      drawCircle(
        color = colors.secondaryContainer,
        radius = 18f * sx,
        center = Offset(98f * sx, 64f * sy),
      )
      drawCircle(
        color = colors.secondaryContainer,
        radius = 28f * sx,
        center = Offset(290f * sx, 146f * sy),
      )

      // Labels
      val pondLayout = textMeasurer.measure("Pond", labelStyle.copy(color = statusColors.info))
      drawText(
        textLayoutResult = pondLayout,
        topLeft = Offset(265f * sx - pondLayout.size.width / 2f, 54f * sy - pondLayout.size.height / 2f),
      )

      val trailLayout =
        textMeasurer.measure("Main Trail", labelStyle.copy(color = colors.secondary))
      drawText(
        textLayoutResult = trailLayout,
        topLeft =
          Offset(195f * sx - trailLayout.size.width / 2f, 138f * sy - trailLayout.size.height / 2f),
      )

      val gateLayout =
        textMeasurer.measure("North Gate", labelStyle.copy(color = colors.secondary))
      drawText(
        textLayoutResult = gateLayout,
        topLeft =
          Offset(68f * sx - gateLayout.size.width / 2f, 158f * sy - gateLayout.size.height / 2f),
      )
    }

    // Movable Issue Pin overlay
    val pinOffsetX = (pinXFraction * widthPx).roundToInt()
    val pinOffsetY = (pinYFraction * heightPx).roundToInt()
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier =
        Modifier
          .offset { IntOffset(pinOffsetX - 36.dp.roundToPx(), pinOffsetY - 56.dp.roundToPx()) },
    ) {
      Surface(
        color = colors.inverseSurface,
        shape = RoundedCornerShape(999.dp),
        shadowElevation = 2.dp,
      ) {
        Text(
          text = stringResource(R.string.issue_pin_label),
          style = MonoTextStyle.copy(fontSize = 11.sp),
          color = colors.inverseOnSurface,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          maxLines = 1,
        )
      }
      Icon(
        imageVector = Icons.Filled.LocationOn,
        contentDescription = stringResource(R.string.issue_pin_label),
        tint = colors.primary,
        modifier = Modifier.size(34.dp),
      )
    }
  }
}
