package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineOutline
import com.example.util.QrCodeEncoder

/**
 * Adds a crisp high-contrast Electric Cyan focus ring when navigated via an Android TV D-pad remote.
 */
fun Modifier.tvFocusRing(
  shape: RoundedCornerShape = RoundedCornerShape(14.dp),
  focusedColor: Color = ElectricCyan,
  unfocusedColor: Color = HairlineOutline,
): Modifier = composed {
  var isFocused by remember { mutableStateOf(false) }
  this
    .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
    .border(
      width = if (isFocused) 2.5.dp else 1.dp,
      color = if (isFocused) focusedColor else unfocusedColor,
      shape = shape,
    )
    .focusable()
}

@Composable
fun StatusPill(
  label: String,
  accentColor: Color,
  backgroundColor: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(backgroundColor)
      .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(50))
      .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier
        .size(7.dp)
        .clip(CircleShape)
        .background(accentColor)
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = accentColor,
      maxLines = 1,
    )
  }
}

/**
 * Renders a crisp, scannable ISO/IEC 18004 QR Code with white quiet zone directly on Compose Canvas.
 */
@Composable
fun QrCodeView(
  payload: String,
  modifier: Modifier = Modifier,
  size: Dp = 176.dp,
) {
  val matrix = remember(payload) { QrCodeEncoder.encode(payload) }
  Box(
    modifier = modifier
      .size(size)
      .clip(RoundedCornerShape(14.dp))
      .background(Color.White)
      .padding(12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(size - 24.dp)) {
      val count = matrix.size
      val cell = this.size.width / count.toFloat()
      val dark = Color(0xFF0A0E14)
      for (y in 0 until count) {
        for (x in 0 until count) {
          if (matrix[y][x]) {
            drawRect(
              color = dark,
              topLeft = Offset(x * cell, y * cell),
              size = Size(cell + 0.5f, cell + 0.5f),
            )
          }
        }
      }
    }
  }
}
