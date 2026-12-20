package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SettingsAccessibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldDim
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant

@Composable
fun TvSetupScreen(
  serviceConnected: Boolean,
  onOpenAccessibilitySettings: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Status Card
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(18.dp))
        .background(SlateSurface)
        .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
        .padding(20.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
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
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = stringResource(
              if (serviceConnected) R.string.accessibility_active else R.string.accessibility_inactive
            ),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (serviceConnected) {
              "PadBridge Input Bridge is filtering USB gamepad events & ready to dispatch gestures."
            } else {
              "Enable PadBridge Input Bridge in Android Accessibility settings."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(modifier = Modifier.width(12.dp))
      Button(
        onClick = onOpenAccessibilitySettings,
        colors = ButtonDefaults.buttonColors(
          containerColor = if (serviceConnected) SignalEmerald else ElectricCyan,
          contentColor = OnAccentDark,
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("setup_open_accessibility_btn"),
      ) {
        Text(
          text = if (serviceConnected) "Open Settings" else stringResource(R.string.open_accessibility_settings),
          style = MaterialTheme.typography.labelLarge,
        )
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
        text = "Android TV Setup Steps",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      SetupStepRow(1, "Tap 'Enable Service' above to open TV Settings → Accessibility.")
      SetupStepRow(2, "Select 'PadBridge Input Bridge' and toggle it ON.")
      SetupStepRow(3, "Plug in your USB DirectInput/HID gamepad (e.g., UCOM controller) via USB port or OTG.")
      SetupStepRow(4, "Open KeyMapper to assign buttons/axes to KeyCodes or Touch Coordinates.")
      SetupStepRow(5, "Open Phone Controller mode on your phone (same Wi-Fi) and pair with the 4-digit PIN.")
    }

    // Compatibility & Android injection note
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
        Icon(
          imageVector = Icons.Outlined.Info,
          contentDescription = null,
          tint = ElectricCyan,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "How Input Injection Works (No Root)",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = "• Touch-Coordinate Mapping (dispatchGesture): Works universally in games/apps on non-root Android TV devices to tap on-screen buttons.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "• Global System Actions: Back and Home work across all apps via AccessibilityService.performGlobalAction().",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = "• Raw KeyEvent Forwarding: Android restricts arbitrary cross-app synthetic KeyEvent injection to privileged system/shell processes (INJECT_EVENTS). Use Touch-Coordinate rules for games that ignore generic USB HID pads.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // Offline privacy & permissions card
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
        Icon(
          imageVector = Icons.Outlined.Security,
          contentDescription = null,
          tint = SignalEmerald,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "Minimal Permissions (100% Offline)",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusPill("INTERNET", ElectricCyan, ElectricCyanDim)
        StatusPill("ACCESS_WIFI_STATE", ElectricCyan, ElectricCyanDim)
        StatusPill("VIBRATE", SignalEmerald, SignalEmeraldDim)
      }
      Text(
        text = "Plus BIND_ACCESSIBILITY_SERVICE strictly on the local bridge service. Zero cloud servers, zero analytics, zero internet traffic.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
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
