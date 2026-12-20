package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.KeyMappingRule
import com.example.model.MappingTargetType
import com.example.model.TargetKeyOption
import com.example.model.keyCodeFriendlyName
import com.example.ui.components.StatusPill
import com.example.ui.components.tvFocusRing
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
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceVariant
import com.example.ui.theme.SubtleDivider

@Composable
fun TvMapperScreen(
  rules: List<KeyMappingRule>,
  editingRule: KeyMappingRule?,
  isCapturingRawInput: Boolean,
  onAddRule: () -> Unit,
  onEditRule: (KeyMappingRule) -> Unit,
  onDeleteRule: (String) -> Unit,
  onSaveRule: (KeyMappingRule) -> Unit,
  onDismissRule: () -> Unit,
  onBeginCapture: () -> Unit,
  onCancelCapture: () -> Unit,
  onResetDefaults: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.mapper_title),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = stringResource(R.string.mapper_hint),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = onResetDefaults,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("mapper_reset_btn"),
        ) {
          Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.mapper_reset_defaults), style = MaterialTheme.typography.labelLarge)
        }
        Button(
          onClick = onAddRule,
          colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccentDark),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("mapper_add_rule_btn"),
        ) {
          Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.mapper_add_rule), style = MaterialTheme.typography.labelLarge)
        }
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 16.dp),
    ) {
      items(rules, key = { it.id }) { rule ->
        MappingRuleRow(
          rule = rule,
          onEdit = { onEditRule(rule) },
          onDelete = { onDeleteRule(rule.id) },
        )
      }
    }
  }

  if (editingRule != null) {
    RuleEditorDialog(
      rule = editingRule,
      isCapturing = isCapturingRawInput,
      onBeginCapture = onBeginCapture,
      onCancelCapture = onCancelCapture,
      onSave = onSaveRule,
      onDismiss = onDismissRule,
    )
  }
}

@Composable
private fun MappingRuleRow(
  rule: KeyMappingRule,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val shape = RoundedCornerShape(14.dp)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(SlateSurface)
      .tvFocusRing(shape = shape, unfocusedColor = HairlineOutline)
      .clickable(onClick = onEdit)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = rule.label,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = rule.rawLabel,
          style = MaterialTheme.typography.labelMedium,
          color = AmberPulse,
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(AmberPulseDim)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(16.dp),
        )
        val isTouch = rule.targetType == MappingTargetType.TOUCH_POINT
        Text(
          text = rule.targetSummary(),
          style = MaterialTheme.typography.labelMedium,
          color = if (isTouch) PeriwinkleLink else SignalEmerald,
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isTouch) PeriwinkleLinkDim else SignalEmeraldDim)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }

    IconButton(onClick = onEdit) {
      Icon(
        imageVector = Icons.Outlined.Edit,
        contentDescription = "Edit rule",
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
    }
    IconButton(onClick = onDelete) {
      Icon(
        imageVector = Icons.Outlined.Delete,
        contentDescription = stringResource(R.string.mapper_delete),
        tint = CoralStrike,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun RuleEditorDialog(
  rule: KeyMappingRule,
  isCapturing: Boolean,
  onBeginCapture: () -> Unit,
  onCancelCapture: () -> Unit,
  onSave: (KeyMappingRule) -> Unit,
  onDismiss: () -> Unit,
) {
  var label by remember(rule.id) { mutableStateOf(rule.label) }
  var targetType by remember(rule.id) { mutableStateOf(rule.targetType) }
  var targetKeyCode by remember(rule.id) { mutableIntStateOf(rule.targetKeyCode) }
  var touchX by remember(rule.id) { mutableFloatStateOf(rule.touchXFraction) }
  var touchY by remember(rule.id) { mutableFloatStateOf(rule.touchYFraction) }
  var dropdownExpanded by remember { mutableStateOf(false) }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = SlateSurface,
      modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, HairlineOutline, RoundedCornerShape(20.dp)),
    ) {
      Column(
        modifier = Modifier
          .verticalScroll(rememberScrollState())
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Text(
          text = "Edit Mapping Rule",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )

        OutlinedTextField(
          value = label,
          onValueChange = { label = it },
          label = { Text("Rule Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        // Raw USB capture box
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isCapturing) AmberPulseDim else SlateSurfaceVariant)
            .border(1.dp, if (isCapturing) AmberPulse else SubtleDivider, RoundedCornerShape(12.dp))
            .padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "RAW USB INPUT",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isCapturing) {
              StatusPill("LISTENING", AmberPulse, AmberPulseDim)
            }
          }
          Text(
            text = if (isCapturing) stringResource(R.string.mapper_listening) else rule.rawLabel,
            style = MaterialTheme.typography.labelLarge,
            color = if (isCapturing) AmberPulse else ElectricCyan,
          )
          OutlinedButton(
            onClick = { if (isCapturing) onCancelCapture() else onBeginCapture() },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("mapper_capture_btn"),
          ) {
            Icon(Icons.Outlined.Gamepad, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (isCapturing) stringResource(R.string.mapper_cancel) else "Listen for USB Button / Axis",
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }

        // Target type toggle
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          TargetModeButton(
            label = "KeyCode",
            icon = Icons.Outlined.Gamepad,
            selected = targetType == MappingTargetType.KEYCODE,
            onClick = { targetType = MappingTargetType.KEYCODE },
            modifier = Modifier.weight(1f),
          )
          TargetModeButton(
            label = "Touch Tap",
            icon = Icons.Outlined.TouchApp,
            selected = targetType == MappingTargetType.TOUCH_POINT,
            onClick = { targetType = MappingTargetType.TOUCH_POINT },
            modifier = Modifier.weight(1f),
          )
        }

        if (targetType == MappingTargetType.KEYCODE) {
          Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = { dropdownExpanded = true },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            ) {
              Text(
                text = "Target: ${keyCodeFriendlyName(targetKeyCode)}",
                style = MaterialTheme.typography.labelLarge,
                color = SignalEmerald,
              )
            }
            DropdownMenu(
              expanded = dropdownExpanded,
              onDismissRequest = { dropdownExpanded = false },
              modifier = Modifier.background(SlateElevated),
            ) {
              TargetKeyOption.all.forEach { (code, name) ->
                DropdownMenuItem(
                  text = { Text(name, style = MaterialTheme.typography.labelLarge) },
                  onClick = {
                    targetKeyCode = code
                    dropdownExpanded = false
                  },
                )
              }
            }
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Tap the screen preview below to set gesture point (${(touchX * 100).toInt()}%, ${(touchY * 100).toInt()}%)",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianBg)
                .border(1.dp, PeriwinkleLink.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                  detectTapGestures { offset ->
                    touchX = (offset.x / size.width.toFloat()).coerceIn(0.02f, 0.98f)
                    touchY = (offset.y / size.height.toFloat()).coerceIn(0.02f, 0.98f)
                  }
                }
            ) {
              Canvas(modifier = Modifier.fillMaxSize()) {
                // Subtle 4x4 grid
                for (i in 1..3) {
                  drawLine(
                    color = SubtleDivider,
                    start = Offset(size.width * i / 4f, 0f),
                    end = Offset(size.width * i / 4f, size.height),
                  )
                  drawLine(
                    color = SubtleDivider,
                    start = Offset(0f, size.height * i / 4f),
                    end = Offset(size.width, size.height * i / 4f),
                  )
                }
                val center = Offset(touchX * size.width, touchY * size.height)
                drawCircle(color = PeriwinkleLink.copy(alpha = 0.3f), radius = 22.dp.toPx(), center = center)
                drawCircle(color = PeriwinkleLink, radius = 8.dp.toPx(), center = center)
                drawCircle(
                  color = ElectricCyan,
                  radius = 18.dp.toPx(),
                  center = center,
                  style = Stroke(width = 2.dp.toPx()),
                )
              }
            }
          }
        }

        HorizontalDivider(color = SubtleDivider)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp),
          ) {
            Text(stringResource(R.string.mapper_cancel))
          }
          Button(
            onClick = {
              onSave(
                rule.copy(
                  label = label.trim().ifEmpty { "Mapped Rule" },
                  targetType = targetType,
                  targetKeyCode = targetKeyCode,
                  touchXFraction = touchX,
                  touchYFraction = touchY,
                )
              )
            },
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnAccentDark),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("mapper_save_rule_btn"),
          ) {
            Text("Save Rule")
          }
        }
      }
    }
  }
}

@Composable
private fun TargetModeButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .heightIn(min = 48.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(if (selected) ElectricCyanDim else SlateSurfaceVariant)
      .border(
        1.dp,
        if (selected) ElectricCyan else SubtleDivider,
        RoundedCornerShape(10.dp),
      )
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 10.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
