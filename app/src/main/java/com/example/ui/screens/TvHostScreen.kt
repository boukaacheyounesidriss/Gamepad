package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.DevicesOther
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SettingsAccessibility
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Usb
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConnectedClientInfo
import com.example.model.KeyMappingRule
import com.example.model.TvTab
import com.example.model.UdpProtocol
import com.example.model.UsbDeviceInfo
import com.example.ui.components.QrCodeView
import com.example.ui.components.StatusPill
import com.example.ui.components.tvFocusRing
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.AmberPulseDim
import com.example.ui.theme.CoralStrike
import com.example.ui.theme.CoralStrikeDim
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldDim
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SubtleDivider
import com.example.viewmodel.PadBridgeUiState

@Composable
fun TvHostScreen(
  state: PadBridgeUiState,
  onSelectTab: (TvTab) -> Unit,
  onSwitchMode: () -> Unit,
  onStartServer: () -> Unit,
  onStopServer: () -> Unit,
  onRegeneratePin: () -> Unit,
  onRefreshUsb: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
  onOpenAppDetailsSettings: () -> Unit,
  onToggleFallbackMode: () -> Unit,
  onRefreshDiagnostics: () -> Unit,
  onClearDiagnostics: () -> Unit,
  onStreamHostIpChange: (String) -> Unit,
  onStreamRtspUrlChange: (String) -> Unit,
  onToggleStreamDirectController: () -> Unit,
  onSaveStreamConfig: () -> Unit,
  onRefreshMoonlightStatus: () -> Unit,
  onLaunchMoonlight: () -> Unit,
  onAddRule: () -> Unit,
  onEditRule: (KeyMappingRule) -> Unit,
  onDeleteRule: (String) -> Unit,
  onSaveRule: (KeyMappingRule) -> Unit,
  onDismissRule: () -> Unit,
  onBeginCapture: () -> Unit,
  onCancelCapture: () -> Unit,
  onResetDefaultRules: () -> Unit,
  onClearLogs: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler {
    if (state.tvTab != TvTab.RECEIVER) {
      onSelectTab(TvTab.RECEIVER)
    } else {
      onSwitchMode()
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    // Top Header Bar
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
          text = "PadBridge TV Host v1.1",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          StatusPill(
            label = if (state.serviceConnected) "Bridge ON" else "Bridge OFF",
            accentColor = if (state.serviceConnected) SignalEmerald else AmberPulse,
            backgroundColor = if (state.serviceConnected) SignalEmeraldDim else AmberPulseDim,
          )
          StatusPill(
            label = if (state.serverRunning) "UDP :${state.serverPort}" else "Server Off",
            accentColor = if (state.serverRunning) ElectricCyan else CoralStrike,
            backgroundColor = if (state.serverRunning) ElectricCyanDim else CoralStrikeDim,
          )
        }
      }

      OutlinedButton(
        onClick = onSwitchMode,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("tv_switch_mode_button"),
        shape = RoundedCornerShape(12.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.SwapHoriz,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.switch_mode),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }

    HorizontalDivider(color = SubtleDivider)

    // D-pad friendly horizontal tab strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(SlateSurface)
        .padding(horizontal = 16.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      TvTabChip(
        label = stringResource(R.string.tab_overview),
        icon = Icons.Outlined.Wifi,
        selected = state.tvTab == TvTab.RECEIVER,
        onClick = { onSelectTab(TvTab.RECEIVER) },
        modifier = Modifier
          .weight(1f)
          .testTag("tv_tab_receiver"),
      )
      TvTabChip(
        label = stringResource(R.string.tab_mapper),
        icon = Icons.Outlined.Tune,
        selected = state.tvTab == TvTab.MAPPER,
        onClick = { onSelectTab(TvTab.MAPPER) },
        modifier = Modifier
          .weight(1f)
          .testTag("tv_tab_mapper"),
      )
      TvTabChip(
        label = stringResource(R.string.tab_tester),
        icon = Icons.Rounded.Speed,
        selected = state.tvTab == TvTab.TESTER,
        onClick = { onSelectTab(TvTab.TESTER) },
        modifier = Modifier
          .weight(1f)
          .testTag("tv_tab_tester"),
      )
      TvTabChip(
        label = stringResource(R.string.tab_stream),
        icon = Icons.Outlined.Cast,
        selected = state.tvTab == TvTab.STREAM,
        onClick = { onSelectTab(TvTab.STREAM) },
        modifier = Modifier
          .weight(1f)
          .testTag("tv_tab_stream"),
      )
      TvTabChip(
        label = stringResource(R.string.tab_accessibility),
        icon = Icons.Outlined.SettingsAccessibility,
        selected = state.tvTab == TvTab.SETUP,
        onClick = { onSelectTab(TvTab.SETUP) },
        modifier = Modifier
          .weight(1f)
          .testTag("tv_tab_setup"),
      )
    }

    HorizontalDivider(color = SubtleDivider)

    // Main tab content
    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
      when (state.tvTab) {
        TvTab.RECEIVER -> TvReceiverTab(
          state = state,
          onStartServer = onStartServer,
          onStopServer = onStopServer,
          onRegeneratePin = onRegeneratePin,
          onRefreshUsb = onRefreshUsb,
          onOpenSetup = { onSelectTab(TvTab.SETUP) },
          onOpenAccessibilitySettings = onOpenAccessibilitySettings,
        )
        TvTab.MAPPER -> TvMapperScreen(
          rules = state.mappingRules,
          editingRule = state.editingRule,
          isCapturingRawInput = state.isCapturingRawInput,
          onAddRule = onAddRule,
          onEditRule = onEditRule,
          onDeleteRule = onDeleteRule,
          onSaveRule = onSaveRule,
          onDismissRule = onDismissRule,
          onBeginCapture = onBeginCapture,
          onCancelCapture = onCancelCapture,
          onResetDefaults = onResetDefaultRules,
        )
        TvTab.TESTER -> TvTesterScreen(
          activeButtons = state.activeButtons,
          analogX = state.analogX,
          analogY = state.analogY,
          logs = state.inputLogs,
          usbCount = state.usbDevices.size,
          onClearLogs = onClearLogs,
        )
        TvTab.STREAM -> TvStreamScreen(
          hostIp = state.streamHostIp,
          rtspUrl = state.streamRtspUrl,
          directLaptopController = state.streamDirectLaptopController,
          moonlightInstalled = state.moonlightInstalled,
          onHostIpChange = onStreamHostIpChange,
          onRtspUrlChange = onStreamRtspUrlChange,
          onToggleDirectController = onToggleStreamDirectController,
          onSaveStreamConfig = onSaveStreamConfig,
          onRefreshMoonlightStatus = onRefreshMoonlightStatus,
          onLaunchMoonlight = onLaunchMoonlight,
        )
        TvTab.SETUP -> TvSetupScreen(
          serviceConnected = state.serviceConnected,
          fallbackModeEnabled = state.fallbackModeEnabled,
          diagnosticLogs = state.diagnosticLogs,
          onToggleFallbackMode = onToggleFallbackMode,
          onOpenAccessibilitySettings = onOpenAccessibilitySettings,
          onOpenAppDetailsSettings = onOpenAppDetailsSettings,
          onRefreshDiagnostics = onRefreshDiagnostics,
          onClearDiagnostics = onClearDiagnostics,
          onOpenStreamTab = { onSelectTab(TvTab.STREAM) },
        )
      }
    }
  }
}

@Composable
private fun TvTabChip(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(12.dp)
  val bg = if (selected) ElectricCyanDim else SlateSurfaceVariant
  val fg = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
  Row(
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(shape)
      .background(bg)
      .tvFocusRing(
        shape = shape,
        focusedColor = ElectricCyan,
        unfocusedColor = if (selected) ElectricCyan.copy(alpha = 0.6f) else SubtleDivider,
      )
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = fg,
      maxLines = 1,
    )
  }
}

@Composable
private fun TvReceiverTab(
  state: PadBridgeUiState,
  onStartServer: () -> Unit,
  onStopServer: () -> Unit,
  onRegeneratePin: () -> Unit,
  onRefreshUsb: () -> Unit,
  onOpenSetup: () -> Unit,
  onOpenAccessibilitySettings: () -> Unit,
) {
  val qrPayload = UdpProtocol.buildQrPayload(state.localIp, state.serverPort, state.pairingPin)

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isWide = maxWidth >= 700.dp

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      if (!state.serviceConnected) {
        AccessibilityWarningBanner(
          onOpenSetup = onOpenSetup,
          onOpenSettings = onOpenAccessibilitySettings,
        )
      }

      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.Top,
        ) {
          PairingHeroCard(
            qrPayload = qrPayload,
            state = state,
            onStartServer = onStartServer,
            onStopServer = onStopServer,
            onRegeneratePin = onRegeneratePin,
            modifier = Modifier.weight(1.15f),
          )
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            UsbDevicesCard(
              devices = state.usbDevices,
              onRefresh = onRefreshUsb,
            )
            ConnectedClientsCard(
              clients = state.connectedClients,
              totalPackets = state.totalPackets,
            )
          }
        }
      } else {
        PairingHeroCard(
          qrPayload = qrPayload,
          state = state,
          onStartServer = onStartServer,
          onStopServer = onStopServer,
          onRegeneratePin = onRegeneratePin,
          modifier = Modifier.fillMaxWidth(),
        )
        UsbDevicesCard(
          devices = state.usbDevices,
          onRefresh = onRefreshUsb,
        )
        ConnectedClientsCard(
          clients = state.connectedClients,
          totalPackets = state.totalPackets,
        )
      }
    }
  }
}

@Composable
private fun AccessibilityWarningBanner(
  onOpenSetup: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(AmberPulseDim)
      .border(1.dp, AmberPulse.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
      .padding(14.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = "Enable Accessibility Bridge Service",
        style = MaterialTheme.typography.titleMedium,
        color = AmberPulse,
      )
      Text(
        text = "Required for injecting mapped USB gestures & remote actions into games.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      OutlinedButton(
        onClick = onOpenSetup,
        modifier = Modifier.heightIn(min = 48.dp),
      ) {
        Text("Guide", style = MaterialTheme.typography.labelLarge)
      }
      Button(
        onClick = onOpenSettings,
        colors = ButtonDefaults.buttonColors(containerColor = AmberPulse, contentColor = OnAccentDark),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("tv_enable_service_banner_btn"),
      ) {
        Text(stringResource(R.string.open_accessibility_settings), style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@Composable
private fun PairingHeroCard(
  qrPayload: String,
  state: PadBridgeUiState,
  onStartServer: () -> Unit,
  onStopServer: () -> Unit,
  onRegeneratePin: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(18.dp))
      .background(SlateSurface)
      .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = "Phone Controller Receiver",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = if (state.nsdRegistered) "Broadcasting via mDNS (_padbridge._udp.)" else "Local Wi-Fi UDP server",
          style = MaterialTheme.typography.labelMedium,
          color = if (state.nsdRegistered) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      StatusPill(
        label = if (state.serverRunning) "LIVE" else "STOPPED",
        accentColor = if (state.serverRunning) SignalEmerald else CoralStrike,
        backgroundColor = if (state.serverRunning) SignalEmeraldDim else CoralStrikeDim,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(20.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      QrCodeView(payload = qrPayload, size = 160.dp)

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.pairing_pin_label).uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = state.pairingPin.toCharArray().joinToString(" "),
          style = MaterialTheme.typography.displayMedium,
          color = ElectricCyan,
          fontWeight = FontWeight.Bold,
        )
        HorizontalDivider(color = SubtleDivider)
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
          Column {
            Text(
              text = stringResource(R.string.local_ip_label).uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = state.localIp,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Column {
            Text(
              text = stringResource(R.string.udp_port_label).uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = state.serverPort.toString(),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }

    Text(
      text = qrPayload,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .background(SlateSurfaceVariant)
        .padding(horizontal = 12.dp, vertical = 8.dp),
    )

    state.serverError?.let { err ->
      Text(
        text = err,
        style = MaterialTheme.typography.bodyMedium,
        color = CoralStrike,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = { if (state.serverRunning) onStopServer() else onStartServer() },
        colors = ButtonDefaults.buttonColors(
          containerColor = if (state.serverRunning) CoralStrike else ElectricCyan,
          contentColor = OnAccentDark,
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .testTag("tv_toggle_server_btn"),
      ) {
        Icon(
          imageVector = if (state.serverRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(if (state.serverRunning) R.string.stop_server else R.string.start_server),
          style = MaterialTheme.typography.labelLarge,
        )
      }
      OutlinedButton(
        onClick = onRegeneratePin,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("tv_regen_pin_btn"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.regenerate_pin),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun UsbDevicesCard(
  devices: List<UsbDeviceInfo>,
  onRefresh: () -> Unit,
) {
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
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
          imageVector = Icons.Outlined.Usb,
          contentDescription = null,
          tint = ElectricCyan,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "${stringResource(R.string.usb_devices)} (${devices.size})",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      IconButton(
        onClick = onRefresh,
        modifier = Modifier.testTag("tv_refresh_usb_btn"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Refresh,
          contentDescription = "Refresh USB devices",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    if (devices.isEmpty()) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(SlateSurfaceVariant)
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = stringResource(R.string.no_usb_detected),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(R.string.no_usb_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      devices.forEach { dev ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SlateElevated)
            .padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = dev.name,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "VID:PID ${dev.vidPidHex} · ID #${dev.deviceId}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          StatusPill(
            label = when {
              dev.isGamepad -> "GAMEPAD"
              dev.isJoystick -> "JOYSTICK"
              else -> "HID"
            },
            accentColor = SignalEmerald,
            backgroundColor = SignalEmeraldDim,
          )
        }
      }
    }
  }
}

@Composable
private fun ConnectedClientsCard(
  clients: List<ConnectedClientInfo>,
  totalPackets: Long,
) {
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
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
          imageVector = Icons.Outlined.DevicesOther,
          contentDescription = null,
          tint = SignalEmerald,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "${stringResource(R.string.connected_clients)} (${clients.size})",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = "$totalPackets pkts",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    if (clients.isEmpty()) {
      Text(
        text = "Waiting for Phone Controller to pair with PIN…",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(SlateSurfaceVariant)
          .padding(14.dp),
      )
    } else {
      clients.forEach { client ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SlateElevated)
            .padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = client.deviceName,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${client.ip}:${client.port}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = "${client.packetCount} pkts",
            style = MaterialTheme.typography.labelMedium,
            color = SignalEmerald,
          )
        }
      }
    }
  }
}
