package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PadButton
import com.example.model.PhoneConnectionState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.AmberPulseDim
import com.example.ui.theme.CoralStrike
import com.example.ui.theme.CoralStrikeDim
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeriwinkleLink
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldDim
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SubtleDivider
import com.example.viewmodel.PadBridgeUiState
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun PhoneGamepadScreen(
  state: PadBridgeUiState,
  onButtonEvent: (PadButton, Boolean) -> Unit,
  onAnalogChange: (Float, Float, Boolean) -> Unit,
  onToggleStickMode: () -> Unit,
  onToggleHaptics: () -> Unit,
  onExit: () -> Unit,
) {
  val context = LocalContext.current
  val activity = context as? Activity

  // Lock to sensor landscape while using the virtual gamepad, restore when leaving
  DisposableEffect(activity) {
    val previous = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    onDispose {
      activity?.requestedOrientation = previous
    }
  }

  BackHandler { onExit() }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    // Top Shoulder & Control Bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      MultiTouchPadButton(
        label = "L1",
        accent = ElectricCyan,
        onPressChange = { onButtonEvent(PadButton.L1, it) },
        modifier = Modifier
          .width(108.dp)
          .height(50.dp)
          .testTag("pad_btn_l1"),
      )

      Spacer(modifier = Modifier.weight(1f))

      // Center compact status + toggles
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .background(SlateSurface)
          .border(1.dp, SubtleDivider, RoundedCornerShape(50))
          .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        IconButton(onClick = onExit) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back to connect",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        when (val conn = state.phoneConnectionState) {
          is PhoneConnectionState.Connected ->
            StatusPill("${conn.pingMs} ms", SignalEmerald, SignalEmeraldDim)
          is PhoneConnectionState.Connecting ->
            StatusPill("…", AmberPulse, AmberPulseDim)
          else ->
            StatusPill("Offline", CoralStrike, CoralStrikeDim)
        }
        IconButton(onClick = onToggleStickMode) {
          Icon(
            imageVector = Icons.Outlined.Gamepad,
            contentDescription = "Toggle D-Pad / Analog",
            tint = if (state.useAnalogStick) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onToggleHaptics) {
          Icon(
            imageVector = Icons.Outlined.Vibration,
            contentDescription = "Toggle Haptics",
            tint = if (state.hapticsEnabled) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Spacer(modifier = Modifier.weight(1f))

      MultiTouchPadButton(
        label = "R1",
        accent = ElectricCyan,
        onPressChange = { onButtonEvent(PadButton.R1, it) },
        modifier = Modifier
          .width(108.dp)
          .height(50.dp)
          .testTag("pad_btn_r1"),
      )
    }

    // Main controls area: Left D-pad/Analog | Center Select/Start | Right ABXY Diamond
    BoxWithConstraints(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .padding(top = 8.dp),
    ) {
      val controlSize = minOf(maxHeight * 0.92f, maxWidth * 0.36f, 224.dp).coerceAtLeast(140.dp)
      val faceSize = (controlSize * 0.34f).coerceIn(54.dp, 76.dp)

      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        // Left cluster: Multi-touch D-Pad OR Analog Stick
        Box(
          modifier = Modifier
            .size(controlSize)
            .padding(4.dp),
          contentAlignment = Alignment.Center,
        ) {
          if (state.useAnalogStick) {
            MultiTouchAnalogStick(
              onChange = onAnalogChange,
              modifier = Modifier
                .fillMaxSize()
                .testTag("pad_analog_stick"),
            )
          } else {
            MultiTouchDPad(
              onButtonEvent = onButtonEvent,
              modifier = Modifier
                .fillMaxSize()
                .testTag("pad_dpad"),
            )
          }
        }

        // Center Select / Start buttons
        Column(
          modifier = Modifier.fillMaxHeight(),
          verticalArrangement = Arrangement.Bottom,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(bottom = 14.dp),
          ) {
            MultiTouchPadButton(
              label = "SELECT",
              accent = MaterialTheme.colorScheme.onSurfaceVariant,
              onPressChange = { onButtonEvent(PadButton.SELECT, it) },
              modifier = Modifier
                .width(78.dp)
                .height(48.dp)
                .testTag("pad_btn_select"),
            )
            MultiTouchPadButton(
              label = "START",
              accent = ElectricCyan,
              onPressChange = { onButtonEvent(PadButton.START, it) },
              modifier = Modifier
                .width(78.dp)
                .height(48.dp)
                .testTag("pad_btn_start"),
            )
          }
        }

        // Right cluster: Multi-touch ABXY Diamond
        Box(
          modifier = Modifier.size(controlSize),
          contentAlignment = Alignment.Center,
        ) {
          ActionFaceButton(
            label = "Y",
            accent = AmberPulse,
            size = faceSize,
            onPressChange = { onButtonEvent(PadButton.Y, it) },
            modifier = Modifier
              .align(Alignment.TopCenter)
              .testTag("pad_btn_y"),
          )
          ActionFaceButton(
            label = "X",
            accent = PeriwinkleLink,
            size = faceSize,
            onPressChange = { onButtonEvent(PadButton.X, it) },
            modifier = Modifier
              .align(Alignment.CenterStart)
              .testTag("pad_btn_x"),
          )
          ActionFaceButton(
            label = "B",
            accent = CoralStrike,
            size = faceSize,
            onPressChange = { onButtonEvent(PadButton.B, it) },
            modifier = Modifier
              .align(Alignment.CenterEnd)
              .testTag("pad_btn_b"),
          )
          ActionFaceButton(
            label = "A",
            accent = SignalEmerald,
            size = faceSize,
            onPressChange = { onButtonEvent(PadButton.A, it) },
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .testTag("pad_btn_a"),
          )
        }
      }
    }
  }
}

@Composable
private fun MultiTouchPadButton(
  label: String,
  accent: Color,
  onPressChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var pressed by remember { mutableStateOf(false) }

  Box(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(if (pressed) accent else SlateElevated)
      .border(1.5.dp, if (pressed) accent else HairlineOutline, RoundedCornerShape(14.dp))
      .pointerInput(label) {
        awaitPointerEventScope {
          while (true) {
            val event = awaitPointerEvent()
            val anyDown = event.changes.any { it.pressed }
            if (anyDown != pressed) {
              pressed = anyDown
              onPressChange(anyDown)
            }
            event.changes.forEach { it.consume() }
          }
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
      color = if (pressed) ObsidianBg else accent,
    )
  }
}

@Composable
private fun ActionFaceButton(
  label: String,
  accent: Color,
  size: Dp,
  onPressChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var pressed by remember { mutableStateOf(false) }

  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .background(if (pressed) accent else SlateSurfaceVariant)
      .border(2.5.dp, if (pressed) accent else accent.copy(alpha = 0.65f), CircleShape)
      .pointerInput(label) {
        awaitPointerEventScope {
          while (true) {
            val event = awaitPointerEvent()
            val anyDown = event.changes.any { it.pressed }
            if (anyDown != pressed) {
              pressed = anyDown
              onPressChange(anyDown)
            }
            event.changes.forEach { it.consume() }
          }
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      fontSize = 20.sp,
      fontWeight = FontWeight.Bold,
      color = if (pressed) ObsidianBg else accent,
    )
  }
}

/**
 * Multi-touch 8-way D-Pad that resolves simultaneous diagonal presses cleanly
 * without interfering with right-hand action buttons.
 */
@Composable
private fun MultiTouchDPad(
  onButtonEvent: (PadButton, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeDirs by remember { mutableStateOf<Set<PadButton>>(emptySet()) }

  Box(
    modifier = modifier
      .clip(CircleShape)
      .background(SlateSurface)
      .border(1.5.dp, HairlineOutline, CircleShape)
      .pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) {
            val event = awaitPointerEvent()
            val next = mutableSetOf<PadButton>()
            val w = size.width.toFloat().coerceAtLeast(1f)
            val h = size.height.toFloat().coerceAtLeast(1f)
            val cx = w / 2f
            val cy = h / 2f
            val deadzone = minOf(w, h) * 0.14f

            event.changes.forEach { change ->
              if (change.pressed) {
                val dx = change.position.x - cx
                val dy = change.position.y - cy
                if (dx < -deadzone && abs(dx) >= abs(dy) * 0.42f) next.add(PadButton.DPAD_LEFT)
                if (dx > deadzone && abs(dx) >= abs(dy) * 0.42f) next.add(PadButton.DPAD_RIGHT)
                if (dy < -deadzone && abs(dy) >= abs(dx) * 0.42f) next.add(PadButton.DPAD_UP)
                if (dy > deadzone && abs(dy) >= abs(dx) * 0.42f) next.add(PadButton.DPAD_DOWN)
              }
              change.consume()
            }

            if (next != activeDirs) {
              (activeDirs - next).forEach { onButtonEvent(it, false) }
              (next - activeDirs).forEach { onButtonEvent(it, true) }
              activeDirs = next
            }
          }
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    val pillW = 54.dp
    val pillH = 58.dp
    // Up
    DPadSegment("▲", PadButton.DPAD_UP in activeDirs, Modifier.align(Alignment.TopCenter).padding(top = 8.dp).size(pillW, pillH))
    // Down
    DPadSegment("▼", PadButton.DPAD_DOWN in activeDirs, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp).size(pillW, pillH))
    // Left
    DPadSegment("◀", PadButton.DPAD_LEFT in activeDirs, Modifier.align(Alignment.CenterStart).padding(start = 8.dp).size(pillH, pillW))
    // Right
    DPadSegment("▶", PadButton.DPAD_RIGHT in activeDirs, Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).size(pillH, pillW))
    // Center pivot cap
    Box(
      modifier = Modifier
        .size(34.dp)
        .clip(CircleShape)
        .background(SlateElevated)
        .border(1.dp, SubtleDivider, CircleShape)
    )
  }
}

@Composable
private fun DPadSegment(
  glyph: String,
  active: Boolean,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(if (active) ElectricCyan else SlateElevated)
      .border(1.dp, if (active) ElectricCyan else HairlineOutline, RoundedCornerShape(14.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = glyph,
      fontSize = 18.sp,
      fontWeight = FontWeight.Bold,
      color = if (active) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

/**
 * Multi-touch Analog Joystick sending normalized (-1..1) X/Y axes and instant center on release.
 */
@Composable
private fun MultiTouchAnalogStick(
  onChange: (Float, Float, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var thumbOffset by remember { mutableStateOf(Offset.Zero) }
  var isEngaged by remember { mutableStateOf(false) }

  val idleDotColor = MaterialTheme.colorScheme.onSurfaceVariant
  Box(
    modifier = modifier
      .clip(CircleShape)
      .background(SlateSurface)
      .border(1.5.dp, if (isEngaged) ElectricCyan else HairlineOutline, CircleShape)
      .pointerInput(Unit) {
        awaitPointerEventScope {
          while (true) {
            val event = awaitPointerEvent()
            val pressedChange = event.changes.firstOrNull { it.pressed }
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = (minOf(size.width, size.height) * 0.34f).coerceAtLeast(1f)

            if (pressedChange != null) {
              val rawDx = pressedChange.position.x - cx
              val rawDy = pressedChange.position.y - cy
              val dist = hypot(rawDx, rawDy)
              val clampedScale = if (dist > maxR) maxR / dist else 1f
              val nx = (rawDx * clampedScale) / maxR
              val ny = (rawDy * clampedScale) / maxR
              thumbOffset = Offset(nx, ny)
              isEngaged = true
              onChange(nx, ny, false)
            } else if (isEngaged) {
              thumbOffset = Offset.Zero
              isEngaged = false
              onChange(0f, 0f, true)
            }
            event.changes.forEach { it.consume() }
          }
        }
      },
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val c = Offset(size.width / 2f, size.height / 2f)
      val maxR = minOf(size.width, size.height) * 0.34f
      drawCircle(
        color = SubtleDivider,
        radius = maxR,
        style = Stroke(width = 2.dp.toPx()),
      )
      drawLine(SubtleDivider, Offset(c.x - maxR, c.y), Offset(c.x + maxR, c.y), 1.5f)
      drawLine(SubtleDivider, Offset(c.x, c.y - maxR), Offset(c.x, c.y + maxR), 1.5f)

      val puckCenter = Offset(c.x + thumbOffset.x * maxR, c.y + thumbOffset.y * maxR)
      drawCircle(
        color = if (isEngaged) ElectricCyanDim else SlateElevated,
        radius = maxR * 0.62f,
        center = puckCenter,
      )
      drawCircle(
        color = if (isEngaged) ElectricCyan else HairlineOutline,
        radius = maxR * 0.62f,
        center = puckCenter,
        style = Stroke(width = 2.5.dp.toPx()),
      )
      drawCircle(
        color = if (isEngaged) ElectricCyan else idleDotColor,
        radius = 8.dp.toPx(),
        center = puckCenter,
      )
    }
  }
}
