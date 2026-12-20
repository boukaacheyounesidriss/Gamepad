package com.example.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberPulse
import com.example.ui.theme.AmberPulseDim
import com.example.ui.theme.CoralStrike
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.HairlineOutline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAccentDark
import com.example.ui.theme.PeriwinkleLink
import com.example.ui.theme.PeriwinkleLinkDim
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldDim
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SubtleDivider

@Composable
fun TvStreamScreen(
  hostIp: String,
  rtspUrl: String,
  directLaptopController: Boolean,
  moonlightInstalled: Boolean,
  onHostIpChange: (String) -> Unit,
  onRtspUrlChange: (String) -> Unit,
  onToggleDirectController: () -> Unit,
  onSaveStreamConfig: () -> Unit,
  onRefreshMoonlightStatus: () -> Unit,
  onLaunchMoonlight: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboardManager = LocalClipboardManager.current
  var showRtspViewer by remember { mutableStateOf(false) }
  var rtspError by remember { mutableStateOf<String?>(null) }
  var copiedNotice by remember { mutableStateOf(false) }

  val cleanIp = hostIp.trim().ifEmpty { "192.168.1.50" }
  val resolvedRtsp = rtspUrl.trim().ifEmpty { "rtsp://$cleanIp:8554/stream" }
  val presetConfig = remember(cleanIp, directLaptopController) {
    buildString {
      appendLine("# PadBridge Low-Latency Preset (1 GB RAM Android 14 TV)")
      appendLine("host_ip=$cleanIp")
      appendLine("sunshine_webui=https://$cleanIp:47990")
      appendLine("resolution=1280x720")
      appendLine("fps=60")
      appendLine("bitrate_kbps=12000   # 10-15 Mbps range")
      appendLine("codec=h264           # Prefer hardware H.264 decoder")
      appendLine("frame_pacing=lowest_latency")
      appendLine("audio=stereo")
      appendLine("controller_routing=${if (directLaptopController) "direct_to_linux_laptop" else "tv_bridge"}")
    }
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWide = maxWidth >= 700.dp

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      if (isWide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1.1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StreamHostCard(
              hostIp = hostIp,
              rtspUrl = rtspUrl,
              moonlightInstalled = moonlightInstalled,
              directLaptopController = directLaptopController,
              onHostIpChange = onHostIpChange,
              onRtspUrlChange = onRtspUrlChange,
              onToggleDirectController = onToggleDirectController,
              onSaveConfig = onSaveStreamConfig,
              onRefreshStatus = onRefreshMoonlightStatus,
              onLaunchMoonlight = onLaunchMoonlight,
              onToggleRtspViewer = {
                rtspError = null
                showRtspViewer = !showRtspViewer
              },
              showRtspViewer = showRtspViewer,
            )
            if (showRtspViewer) {
              RtspPreviewCard(
                streamUrl = resolvedRtsp,
                error = rtspError,
                onError = { rtspError = it },
                onClose = { showRtspViewer = false },
              )
            }
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StreamPresetCard(
              presetConfig = presetConfig,
              cleanIp = cleanIp,
              copied = copiedNotice,
              onCopy = {
                clipboardManager.setText(AnnotatedString(presetConfig))
                copiedNotice = true
              },
            )
          }
        }
      } else {
        StreamHostCard(
          hostIp = hostIp,
          rtspUrl = rtspUrl,
          moonlightInstalled = moonlightInstalled,
          directLaptopController = directLaptopController,
          onHostIpChange = onHostIpChange,
          onRtspUrlChange = onRtspUrlChange,
          onToggleDirectController = onToggleDirectController,
          onSaveConfig = onSaveStreamConfig,
          onRefreshStatus = onRefreshMoonlightStatus,
          onLaunchMoonlight = onLaunchMoonlight,
          onToggleRtspViewer = {
            rtspError = null
            showRtspViewer = !showRtspViewer
          },
          showRtspViewer = showRtspViewer,
        )
        if (showRtspViewer) {
          RtspPreviewCard(
            streamUrl = resolvedRtsp,
            error = rtspError,
            onError = { rtspError = it },
            onClose = { showRtspViewer = false },
          )
        }
        StreamPresetCard(
          presetConfig = presetConfig,
          cleanIp = cleanIp,
          copied = copiedNotice,
          onCopy = {
            clipboardManager.setText(AnnotatedString(presetConfig))
            copiedNotice = true
          },
        )
      }
    }
  }
}

@Composable
private fun StreamHostCard(
  hostIp: String,
  rtspUrl: String,
  moonlightInstalled: Boolean,
  directLaptopController: Boolean,
  onHostIpChange: (String) -> Unit,
  onRtspUrlChange: (String) -> Unit,
  onToggleDirectController: () -> Unit,
  onSaveConfig: () -> Unit,
  onRefreshStatus: () -> Unit,
  onLaunchMoonlight: () -> Unit,
  onToggleRtspViewer: () -> Unit,
  showRtspViewer: Boolean,
) {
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
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(Icons.Outlined.Cast, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
        Column {
          Text(
            text = "Stream Mode (Moonlight + Sunshine)",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Zero AccessibilityService required · Best for locked Android 14 TVs",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      StatusPill(
        label = if (moonlightInstalled) "Moonlight Ready" else "Moonlight Missing",
        accentColor = if (moonlightInstalled) SignalEmerald else AmberPulse,
        backgroundColor = if (moonlightInstalled) SignalEmeraldDim else AmberPulseDim,
      )
    }

    OutlinedTextField(
      value = hostIp,
      onValueChange = onHostIpChange,
      label = { Text("Linux Laptop LAN IP (Sunshine Host)") },
      placeholder = { Text("192.168.1.50") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("stream_host_ip_input"),
    )

    OutlinedTextField(
      value = rtspUrl,
      onValueChange = onRtspUrlChange,
      label = { Text("Fallback RTSP / H.264 URL (optional)") },
      placeholder = { Text("rtsp://${hostIp.trim().ifEmpty { "192.168.1.50" }}:8554/stream") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("stream_rtsp_url_input"),
    )

    // Optional controller handover toggle
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .background(SlateSurfaceVariant)
        .clickable(onClick = onToggleDirectController)
        .padding(horizontal = 14.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(Icons.Outlined.Gamepad, contentDescription = null, tint = PeriwinkleLink, modifier = Modifier.size(20.dp))
        Column {
          Text(
            text = "Controller Connected to Linux Laptop",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Bypass TV input handling when UCOM / Logitech F310 plugs directly into the host PC.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(modifier = Modifier.width(10.dp))
      Switch(
        checked = directLaptopController,
        onCheckedChange = { onToggleDirectController() },
        modifier = Modifier.testTag("stream_direct_controller_switch"),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Button(
        onClick = {
          onSaveConfig()
          onLaunchMoonlight()
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = if (moonlightInstalled) SignalEmerald else ElectricCyan,
          contentColor = OnAccentDark,
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .weight(1.3f)
          .heightIn(min = 48.dp)
          .testTag("stream_launch_moonlight_btn"),
      ) {
        Icon(Icons.Outlined.PlayCircle, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = if (moonlightInstalled) "Launch Moonlight" else "Get / Open Moonlight",
          style = MaterialTheme.typography.labelLarge,
        )
      }

      OutlinedButton(
        onClick = onSaveConfig,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("stream_save_btn"),
      ) {
        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Save", style = MaterialTheme.typography.labelLarge)
      }

      OutlinedButton(
        onClick = onRefreshStatus,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("stream_refresh_btn"),
      ) {
        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Moonlight status", modifier = Modifier.size(18.dp))
      }
    }

    OutlinedButton(
      onClick = {
        onSaveConfig()
        onToggleRtspViewer()
      },
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag("stream_rtsp_fallback_btn"),
    ) {
      Icon(
        imageVector = if (showRtspViewer) Icons.Outlined.StopCircle else Icons.Outlined.Tv,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = if (showRtspViewer) "Close Built-in RTSP Viewer" else "Open Built-in RTSP / H.264 Viewer (Fallback)",
        style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}

@Composable
private fun RtspPreviewCard(
  streamUrl: String,
  error: String?,
  onError: (String) -> Unit,
  onClose: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(SlateSurface)
      .border(1.dp, PeriwinkleLink.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Lightweight RTSP Viewer",
        style = MaterialTheme.typography.titleMedium,
        color = PeriwinkleLink,
      )
      OutlinedButton(onClick = onClose, modifier = Modifier.heightIn(min = 48.dp)) {
        Text("Stop", style = MaterialTheme.typography.labelMedium)
      }
    }
    Text(
      text = streamUrl,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(190.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(ObsidianBg)
        .border(1.dp, SubtleDivider, RoundedCornerShape(12.dp)),
      contentAlignment = Alignment.Center,
    ) {
      if (error != null) {
        Column(
          modifier = Modifier.padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = error,
            style = MaterialTheme.typography.bodyMedium,
            color = CoralStrike,
          )
          Text(
            text = "For full Sunshine game streaming, install Moonlight (com.limelight) on the TV.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        AndroidView(
          factory = { ctx ->
            VideoView(ctx).apply {
              setOnErrorListener { _, what, extra ->
                onError("Stream unavailable (code $what/$extra). Verify host IP & RTSP server.")
                true
              }
              runCatching {
                setVideoURI(Uri.parse(streamUrl))
                start()
              }.onFailure {
                onError("Could not start viewer: ${it.message}")
              }
            }
          },
          update = { vv ->
            runCatching {
              vv.setVideoURI(Uri.parse(streamUrl))
              vv.start()
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@Composable
private fun StreamPresetCard(
  presetConfig: String,
  cleanIp: String,
  copied: Boolean,
  onCopy: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(SlateSurface)
      .border(1.dp, HairlineOutline, RoundedCornerShape(18.dp))
      .padding(20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Icon(Icons.Outlined.Speed, contentDescription = null, tint = SignalEmerald, modifier = Modifier.size(20.dp))
      Text(
        text = "1 GB RAM TV Low-Latency Preset",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      PresetChip("720p", "Resolution", Modifier.weight(1f))
      PresetChip("60 fps", "Frame Rate", Modifier.weight(1f))
      PresetChip("10–15 Mbps", "Bitrate", Modifier.weight(1f))
      PresetChip("H.264", "Codec", Modifier.weight(1f))
    }

    HorizontalDivider(color = SubtleDivider)

    Text(
      text = "Quick Pairing Checklist",
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = "1. Run PadBridge Linux Host on your Mint/Kali laptop and start Sunshine.\n" +
        "2. Open https://$cleanIp:47990 on your laptop to set Sunshine PIN & launch apps.\n" +
        "3. Open Moonlight on the TV, enter $cleanIp, and enter the 4-digit PIN.\n" +
        "4. Plug your UCOM / Logitech F310 directly into the laptop (no TV Accessibility needed).",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Text(
      text = presetConfig.trim(),
      style = MaterialTheme.typography.labelSmall,
      color = ElectricCyan,
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(ObsidianBg)
        .border(1.dp, SubtleDivider, RoundedCornerShape(10.dp))
        .padding(12.dp),
    )

    OutlinedButton(
      onClick = onCopy,
      shape = RoundedCornerShape(12.dp),
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag("stream_copy_preset_btn"),
    ) {
      Icon(
        imageVector = if (copied) Icons.Outlined.CheckCircle else Icons.Outlined.ContentCopy,
        contentDescription = null,
        tint = if (copied) SignalEmerald else ElectricCyan,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = if (copied) "Preset Copied" else "Copy Config Preset",
        style = MaterialTheme.typography.labelLarge,
        color = if (copied) SignalEmerald else ElectricCyan,
      )
    }
  }
}

@Composable
private fun PresetChip(value: String, label: String, modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .background(ElectricCyanDim)
      .border(1.dp, ElectricCyan.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
      .padding(vertical = 8.dp, horizontal = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      color = ElectricCyan,
      maxLines = 1,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}
