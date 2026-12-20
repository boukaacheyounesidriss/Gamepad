package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DiscoveredTvHost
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
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PeriwinkleLink
import com.example.ui.theme.PeriwinkleLinkDim
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldDim
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SubtleDivider
import com.example.viewmodel.PadBridgeUiState

@Composable
fun PhoneConnectScreen(
  state: PadBridgeUiState,
  onSwitchMode: () -> Unit,
  onRescanWifi: () -> Unit,
  onSelectHost: (DiscoveredTvHost) -> Unit,
  onIpChange: (String) -> Unit,
  onPortChange: (String) -> Unit,
  onPinChange: (String) -> Unit,
  onQrUriChange: (String) -> Unit,
  onConnect: () -> Unit,
  onDisconnect: () -> Unit,
  onOpenGamepad: () -> Unit,
  onToggleHaptics: () -> Unit,
  onToggleStickMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onSwitchMode() }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    // Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(SlateSurface)
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Phone Controller",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        ConnectionStatusPill(state.phoneConnectionState)
      }
      OutlinedButton(
        onClick = onSwitchMode,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("phone_switch_mode_btn"),
      ) {
        Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(stringResource(R.string.switch_mode), style = MaterialTheme.typography.labelLarge)
      }
    }

    HorizontalDivider(color = SubtleDivider)

    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 600.dp)
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        // Connected summary banner
        if (state.phoneConnectionState is PhoneConnectionState.Connected) {
          val conn = state.phoneConnectionState
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(SignalEmeraldDim)
              .border(1.dp, SignalEmerald.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
              .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Connected to ${conn.hostName}",
                style = MaterialTheme.typography.titleMedium,
                color = SignalEmerald,
              )
              Text(
                text = "${conn.hostIp}:${conn.port} · ${conn.pingMs} ms RTT",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = onDisconnect,
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Text(stringResource(R.string.disconnect_button))
              }
              Button(
                onClick = onOpenGamepad,
                colors = ButtonDefaults.buttonColors(
                  containerColor = SignalEmerald,
                  contentColor = OnAccentDark,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Text("Play")
              }
            }
          }
        }

        if (state.phoneConnectionState is PhoneConnectionState.Error) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(CoralStrikeDim)
              .border(1.dp, CoralStrike.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
              .padding(12.dp),
          ) {
            Text(
              text = state.phoneConnectionState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = CoralStrike,
            )
          }
        }

        // Discovered TVs card (mDNS/NSD)
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SlateSurface)
            .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.WifiFind,
                contentDescription = null,
                tint = PeriwinkleLink,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = stringResource(R.string.discovered_tvs),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            OutlinedButton(
              onClick = onRescanWifi,
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("phone_rescan_btn"),
            ) {
              if (state.isScanningWifi) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = PeriwinkleLink,
                )
              } else {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.rescan_button), style = MaterialTheme.typography.labelMedium)
            }
          }

          if (state.discoveredHosts.isEmpty()) {
            Text(
              text = stringResource(R.string.no_tvs_found),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SlateSurfaceVariant)
                .padding(14.dp),
            )
          } else {
            state.discoveredHosts.forEach { host ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(SlateElevated)
                  .clickable { onSelectHost(host) }
                  .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(Icons.Outlined.Tv, contentDescription = null, tint = ElectricCyan)
                  Column {
                    Text(
                      text = host.serviceName,
                      style = MaterialTheme.typography.bodyLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "${host.ip}:${host.port}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Text(
                  text = "Use",
                  style = MaterialTheme.typography.labelLarge,
                  color = PeriwinkleLink,
                )
              }
            }
          }
        }

        // Manual / QR Link card
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SlateSurface)
            .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = stringResource(R.string.manual_connect),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          OutlinedTextField(
            value = state.qrUriInput,
            onValueChange = onQrUriChange,
            label = { Text(stringResource(R.string.qr_payload_label)) },
            leadingIcon = { Icon(Icons.Outlined.QrCode2, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("phone_qr_uri_input"),
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            OutlinedTextField(
              value = state.targetIpInput,
              onValueChange = onIpChange,
              label = { Text(stringResource(R.string.host_ip_label)) },
              placeholder = { Text("192.168.1.20") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
              modifier = Modifier
                .weight(1.7f)
                .testTag("phone_ip_input"),
            )
            OutlinedTextField(
              value = state.targetPortInput,
              onValueChange = onPortChange,
              label = { Text(stringResource(R.string.host_port_label)) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier
                .weight(0.9f)
                .testTag("phone_port_input"),
            )
          }

          OutlinedTextField(
            value = state.targetPinInput,
            onValueChange = onPinChange,
            label = { Text(stringResource(R.string.pin_input_label)) },
            placeholder = { Text("4821") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("phone_pin_input"),
          )

          // Controller preferences
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            PreferenceToggleChip(
              label = if (state.useAnalogStick) stringResource(R.string.stick_mode_analog) else stringResource(R.string.stick_mode_dpad),
              icon = Icons.Outlined.Gamepad,
              active = true,
              onClick = onToggleStickMode,
              modifier = Modifier.weight(1f),
            )
            PreferenceToggleChip(
              label = if (state.hapticsEnabled) "Haptics ON" else "Haptics OFF",
              icon = Icons.Outlined.Vibration,
              active = state.hapticsEnabled,
              onClick = onToggleHaptics,
              modifier = Modifier.weight(1f),
            )
          }

          Spacer(modifier = Modifier.height(2.dp))

          Button(
            onClick = onConnect,
            colors = ButtonDefaults.buttonColors(
              containerColor = PeriwinkleLink,
              contentColor = OnAccentDark,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 52.dp)
              .testTag("phone_connect_btn"),
          ) {
            Icon(Icons.Outlined.Gamepad, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.connect_button),
              style = MaterialTheme.typography.titleMedium,
            )
          }

          OutlinedButton(
            onClick = onOpenGamepad,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("phone_preview_gamepad_btn"),
          ) {
            Text("Open Gamepad Layout")
          }
        }
      }
    }
  }
}

@Composable
private fun ConnectionStatusPill(status: PhoneConnectionState) {
  when (status) {
    PhoneConnectionState.Disconnected ->
      StatusPill("Disconnected", CoralStrike, CoralStrikeDim)
    is PhoneConnectionState.Connecting ->
      StatusPill("Connecting…", AmberPulse, AmberPulseDim)
    is PhoneConnectionState.Connected ->
      StatusPill("Connected · ${status.pingMs} ms", SignalEmerald, SignalEmeraldDim)
    is PhoneConnectionState.Error ->
      StatusPill("Connection Error", CoralStrike, CoralStrikeDim)
  }
}

@Composable
private fun PreferenceToggleChip(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  active: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(if (active) ElectricCyanDim else SlateSurfaceVariant)
      .border(
        1.dp,
        if (active) ElectricCyan.copy(alpha = 0.5f) else SubtleDivider,
        RoundedCornerShape(12.dp),
      )
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (active) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (active) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}
