package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InputLogEntry
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.AmberPulseDim
import com.example.ui.theme.CoralStrike
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeriwinkleLink
import com.example.ui.theme.PeriwinkleLinkDim
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldDim
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SubtleDivider

@Composable
fun TvTesterScreen(
  activeButtons: Set<String>,
  analogX: Float,
  analogY: Float,
  logs: List<InputLogEntry>,
  usbCount: Int,
  onClearLogs: () -> Unit,
) {
  BoxWithConstraints(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp, vertical = 16.dp)
  ) {
    val isWide = maxWidth >= 700.dp
    if (isWide) {
      Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        LiveVisualizerCard(
          activeButtons = activeButtons,
          analogX = analogX,
          analogY = analogY,
          usbCount = usbCount,
          modifier = Modifier.weight(1f),
        )
        EventLogCard(
          logs = logs,
          onClearLogs = onClearLogs,
          modifier = Modifier.weight(1.1f),
        )
      }
    } else {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        LiveVisualizerCard(
          activeButtons = activeButtons,
          analogX = analogX,
          analogY = analogY,
          usbCount = usbCount,
          modifier = Modifier.fillMaxWidth(),
        )
        EventLogCard(
          logs = logs,
          onClearLogs = onClearLogs,
          modifier = Modifier.weight(1f).fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
private fun LiveVisualizerCard(
  activeButtons: Set<String>,
  analogX: Float,
  analogY: Float,
  usbCount: Int,
  modifier: Modifier = Modifier,
) {
  val isOn: (String) -> Boolean = { key ->
    activeButtons.any { it.equals(key, ignoreCase = true) || it.endsWith("_$key", ignoreCase = true) }
  }

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(SlateSurface)
      .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
      .padding(18.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Live Controller State",
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      StatusPill(
        label = "$usbCount USB",
        accentColor = if (usbCount > 0) SignalEmerald else AmberPulse,
        backgroundColor = if (usbCount > 0) SignalEmeraldDim else AmberPulseDim,
      )
    }

    // Shoulders & Select/Start
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      TestKeyCap("L1", isOn("L1"), ElectricCyan)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TestKeyCap("SEL", isOn("SELECT"), ElectricCyan)
        TestKeyCap("STR", isOn("START"), ElectricCyan)
      }
      TestKeyCap("R1", isOn("R1"), ElectricCyan)
    }

    // Center: D-pad | Analog Stick | ABXY
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // D-pad mini cross
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TestKeyCap("▲", isOn("UP"), ElectricCyan)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TestKeyCap("◀", isOn("LEFT"), ElectricCyan)
          TestKeyCap("▶", isOn("RIGHT"), ElectricCyan)
        }
        TestKeyCap("▼", isOn("DOWN"), ElectricCyan)
      }

      // Analog vector scope
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
          modifier = Modifier
            .size(104.dp)
            .clip(CircleShape)
            .background(ObsidianBg)
            .border(1.dp, HairlineOutline, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawLine(SubtleDivider, Offset(c.x, 8f), Offset(c.x, size.height - 8f), 1.5f)
            drawLine(SubtleDivider, Offset(8f, c.y), Offset(size.width - 8f, c.y), 1.5f)
            drawCircle(
              color = ElectricCyan.copy(alpha = 0.25f),
              radius = size.minDimension * 0.32f,
              style = Stroke(width = 1.5f),
            )
            val maxR = size.minDimension * 0.38f
            val dot = Offset(c.x + analogX * maxR, c.y + analogY * maxR)
            drawCircle(color = ElectricCyan, radius = 9.dp.toPx(), center = dot)
          }
        }
        Text(
          text = "X ${"%.2f".format(analogX)}  Y ${"%.2f".format(analogY)}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      // ABXY diamond
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TestKeyCap("Y", isOn("Y"), AmberPulse)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          TestKeyCap("X", isOn("X"), PeriwinkleLink)
          TestKeyCap("B", isOn("B"), CoralStrike)
        }
        TestKeyCap("A", isOn("A"), SignalEmerald)
      }
    }
  }
}

@Composable
private fun TestKeyCap(
  label: String,
  active: Boolean,
  accent: Color,
) {
  Box(
    modifier = Modifier
      .size(38.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(if (active) accent else SlateElevated)
      .border(1.dp, if (active) accent else HairlineOutline, RoundedCornerShape(10.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      fontWeight = FontWeight.Bold,
      color = if (active) ObsidianBg else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun EventLogCard(
  logs: List<InputLogEntry>,
  onClearLogs: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(SlateSurface)
      .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.tester_title),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      OutlinedButton(
        onClick = onClearLogs,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("tester_clear_log_btn"),
      ) {
        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.tester_clear), style = MaterialTheme.typography.labelMedium)
      }
    }

    if (logs.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .clip(RoundedCornerShape(12.dp))
          .background(SlateSurfaceVariant)
          .padding(20.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = stringResource(R.string.tester_waiting),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
      ) {
        items(logs, key = { it.id }) { entry ->
          val srcColor = when (entry.source) {
            "WIFI" -> PeriwinkleLink
            "SERVICE" -> SignalEmerald
            else -> AmberPulse
          }
          val srcBg = when (entry.source) {
            "WIFI" -> PeriwinkleLinkDim
            "SERVICE" -> SignalEmeraldDim
            else -> AmberPulseDim
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(SlateSurfaceVariant)
              .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = entry.source,
              style = MaterialTheme.typography.labelSmall,
              color = srcColor,
              modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(srcBg)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            )
            Text(
              text = entry.rawDescription,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
              maxLines = 1,
            )
            Text(
              text = "→ ${entry.mappedDescription}",
              style = MaterialTheme.typography.labelMedium,
              color = if (entry.pressed) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}
