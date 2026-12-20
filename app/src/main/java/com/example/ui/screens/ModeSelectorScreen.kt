package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppMode
import com.example.ui.components.StatusPill
import com.example.ui.components.tvFocusRing
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PeriwinkleLink
import com.example.ui.theme.PeriwinkleLinkDim
import com.example.ui.theme.SignalEmerald
import com.example.ui.theme.SignalEmeraldDim
import com.example.ui.theme.SlateSurface

@Composable
fun ModeSelectorScreen(
  isTelevisionDevice: Boolean,
  onSelectMode: (AppMode) -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(ObsidianBg)
      .drawBehind {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(ElectricCyan.copy(alpha = 0.14f), Color.Transparent),
            center = Offset(size.width * 0.2f, size.height * 0.12f),
            radius = size.maxDimension * 0.55f,
          ),
          radius = size.maxDimension * 0.55f,
          center = Offset(size.width * 0.2f, size.height * 0.12f),
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(PeriwinkleLink.copy(alpha = 0.12f), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.85f),
            radius = size.maxDimension * 0.5f,
          ),
          radius = size.maxDimension * 0.5f,
          center = Offset(size.width * 0.85f, size.height * 0.85f),
        )
      }
      .windowInsetsPadding(WindowInsets.safeDrawing)
  ) {
    val isWide = maxWidth >= 680.dp

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.padbridge_icon_1797774985200),
          contentDescription = stringResource(R.string.app_name),
          modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(16.dp)),
          contentScale = ContentScale.Crop,
        )
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(modifier = Modifier.height(18.dp))

      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StatusPill(
          label = stringResource(
            if (isTelevisionDevice) R.string.detected_tv_badge else R.string.detected_phone_badge
          ),
          accentColor = if (isTelevisionDevice) ElectricCyan else PeriwinkleLink,
          backgroundColor = if (isTelevisionDevice) ElectricCyanDim else PeriwinkleLinkDim,
        )
        StatusPill(
          label = "100% Offline LAN",
          accentColor = SignalEmerald,
          backgroundColor = SignalEmeraldDim,
        )
      }

      Spacer(modifier = Modifier.height(32.dp))

      if (isWide) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 900.dp),
          horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
          ModeChoiceCard(
            title = stringResource(R.string.mode_tv_host),
            description = stringResource(R.string.mode_tv_host_desc),
            badge = "HOST · RECEIVER",
            icon = Icons.Rounded.Tv,
            accent = ElectricCyan,
            accentContainer = ElectricCyanDim,
            onClick = { onSelectMode(AppMode.TV_HOST) },
            modifier = Modifier
              .weight(1f)
              .testTag("mode_tv_host_card"),
          )
          ModeChoiceCard(
            title = stringResource(R.string.mode_phone_controller),
            description = stringResource(R.string.mode_phone_controller_desc),
            badge = "CLIENT · GAMEPAD",
            icon = Icons.Rounded.Gamepad,
            accent = PeriwinkleLink,
            accentContainer = PeriwinkleLinkDim,
            onClick = { onSelectMode(AppMode.PHONE_CONTROLLER) },
            modifier = Modifier
              .weight(1f)
              .testTag("mode_phone_controller_card"),
          )
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          ModeChoiceCard(
            title = stringResource(R.string.mode_tv_host),
            description = stringResource(R.string.mode_tv_host_desc),
            badge = "HOST · RECEIVER",
            icon = Icons.Rounded.Tv,
            accent = ElectricCyan,
            accentContainer = ElectricCyanDim,
            onClick = { onSelectMode(AppMode.TV_HOST) },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mode_tv_host_card"),
          )
          ModeChoiceCard(
            title = stringResource(R.string.mode_phone_controller),
            description = stringResource(R.string.mode_phone_controller_desc),
            badge = "CLIENT · GAMEPAD",
            icon = Icons.Rounded.Gamepad,
            accent = PeriwinkleLink,
            accentContainer = PeriwinkleLinkDim,
            onClick = { onSelectMode(AppMode.PHONE_CONTROLLER) },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mode_phone_controller_card"),
          )
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Lock,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = "No accounts · No cloud · Local Wi-Fi UDP & USB HID only",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun ModeChoiceCard(
  title: String,
  description: String,
  badge: String,
  icon: ImageVector,
  accent: Color,
  accentContainer: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(20.dp)
  Column(
    modifier = modifier
      .clip(shape)
      .background(SlateSurface)
      .tvFocusRing(shape = shape, focusedColor = accent)
      .clickable(onClick = onClick)
      .padding(22.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(52.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(accentContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = accent,
          modifier = Modifier.size(28.dp),
        )
      }
      Text(
        text = badge,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
      )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "Launch",
        style = MaterialTheme.typography.labelLarge,
        color = accent,
      )
      Spacer(modifier = Modifier.width(2.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = null,
        tint = accent,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}
