package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AppSettingsAlt
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SettingsAccessibility
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.AmberPulseDim
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PeriwinkleLink
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldDim
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SubtleDivider

@Composable
fun TvSetupScreen(
  serviceConnected: Boolean,
  fallbackModeEnabled: Boolean,
  diagnosticLogs: List<String>,
  onToggleFallbackMode: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenAppDetailsSettings: () -> Unit,
  onRefreshDiagnostics: () -> Unit,
  onClearDiagnostics: () -> Unit,
  onOpenStreamTab: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Status & direct Intent Launcher card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(SlateSurface)
        .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Box(
          modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (serviceConnected) SignalEmeraldDim else AmberPulseDim),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (serviceConnected) Icons.Outlined.CheckCircle else Icons.Outlined.SettingsAccessibility,
            contentDescription = null,
            tint = if (serviceConnected) SignalEmerald else AmberPulse,
            modifier = Modifier.size(26.dp),
          )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = stringResource(
              if (serviceConnected) R.string.accessibility_active else R.string.accessibility_inactive
            ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (serviceConnected) {
              "PadBridge Input Bridge is active with minimal memory footprint."
            } else {
              "On stripped Android 14 TV ROMs, use the direct Intent buttons below to bypass hidden launcher menus."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onOpenAccessibilitySettings,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (serviceConnected) SignalEmerald else ElectricCyan,
            contentColor = OnAccentDark,
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("setup_open_accessibility_btn"),
        ) {
          Icon(Icons.Outlined.SettingsAccessibility, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "Accessibility Settings",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
          )
        }
        OutlinedButton(
          onClick = onOpenAppDetailsSettings,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("setup_open_app_details_btn"),
        ) {
          Icon(Icons.Outlined.AppSettingsAlt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "App Info / Restricted",
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
          )
        }
      }
    }

    // ADB/Shizuku-free fallback mode card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(SlateSurface)
        .border(1.dp, if (fallbackModeEnabled) PeriwinkleLink.copy(alpha = 0.5f) else HairlineOutline, RoundedCornerShape(18.dp))
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(onClick = onToggleFallbackMode),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(Icons.Outlined.Shield, contentDescription = null, tint = PeriwinkleLink, modifier = Modifier.size(22.dp))
          Column {
            Text(
              text = "ADB / Shizuku-Free Fallback Mode",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Keeps USB tester, KeyMapper capture, Wi-Fi UDP receiver, and Moonlight Stream Mode working even if Android 14 locks AccessibilityService.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
          checked = fallbackModeEnabled,
          onCheckedChange = { onToggleFallbackMode() },
          modifier = Modifier.testTag("setup_fallback_switch"),
        )
      }
      OutlinedButton(
        onClick = onOpenStreamTab,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .testTag("setup_go_stream_btn"),
      ) {
        Text("Open Stream Mode (Moonlight + Sunshine)", style = MaterialTheme.typography.labelLarge)
      }
    }

    // Diagnostic Log viewer
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(SlateSurface)
        .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
        .padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Outlined.BugReport, contentDescription = null, tint = AmberPulse, modifier = Modifier.size(20.dp))
          Text(
            text = "Service Diagnostics (padbridge_service.log)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Row {
          IconButton(onClick = onRefreshDiagnostics) {
            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh logs", modifier = Modifier.size(20.dp))
          }
          IconButton(onClick = onClearDiagnostics) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Clear logs", modifier = Modifier.size(20.dp))
          }
        }
      }

      if (diagnosticLogs.isEmpty()) {
        Text(
          text = "No service lifecycle entries yet. Toggle the Accessibility Service to log status here.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SlateSurfaceVariant)
            .padding(12.dp),
        )
      } else {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ObsidianBg)
            .border(1.dp, SubtleDivider, RoundedCornerShape(10.dp))
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          diagnosticLogs.take(10).forEach { line ->
            Text(
              text = line,
              style = MaterialTheme.typography.labelSmall,
              color = ElectricCyan,
            )
          }
        }
      }
    }

    // Step by step guide
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(SlateSurface)
        .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Android 14 Smart TV Setup Steps",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      SetupStepRow(1, "Tap 'App Info / Restricted' → ⋮ menu → 'Allow restricted settings' (if shown).")
      SetupStepRow(2, "Tap 'Accessibility Settings' → enable 'PadBridge Input Bridge'.")
      SetupStepRow(3, "If your stripped TV ROM hides Accessibility or turns it off on low RAM, switch to the Stream tab and use Moonlight + Sunshine with your controller plugged directly into the Linux laptop.")
    }

    // Offline privacy & memory card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(SlateSurface)
        .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Outlined.Security, contentDescription = null, tint = SignalEmerald, modifier = Modifier.size(20.dp))
        Text(
          text = "1 GB RAM Profile & Minimal Permissions",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusPill("INTERNET", ElectricCyan, ElectricCyanDim)
        StatusPill("ACCESS_WIFI_STATE", ElectricCyan, ElectricCyanDim)
        StatusPill("VIBRATE", SignalEmerald, SignalEmeraldDim)
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(Icons.Outlined.Info, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
        Text(
          text = "largeHeap=false · No background polling threads · Minimal window flags · Zero cloud traffic.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun SetupStepRow(number: Int, text: String) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(SlateSurfaceVariant)
      .padding(12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .size(28.dp)
        .clip(CircleShape)
        .background(ElectricCyanDim),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = number.toString(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = ElectricCyan,
      )
    }
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
  }
}
