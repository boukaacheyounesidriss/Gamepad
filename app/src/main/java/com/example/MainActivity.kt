package com.example

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppMode
import com.example.ui.screens.ModeSelectorScreen
import com.example.ui.screens.PhoneConnectScreen
import com.example.ui.screens.PhoneGamepadScreen
import com.example.ui.screens.TvHostScreen
import com.example.ui.theme.PadBridgeTheme
import com.example.viewmodel.PadBridgeViewModel

class MainActivity : ComponentActivity() {

  private val viewModel: PadBridgeViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      PadBridgeTheme {
        val state by viewModel.uiState.collectAsStateWithLifecycle()

        when (state.appMode) {
          AppMode.SELECTOR -> ModeSelectorScreen(
            isTelevisionDevice = state.isTelevisionDevice,
            onSelectMode = viewModel::selectMode,
          )

          AppMode.TV_HOST -> TvHostScreen(
            state = state,
            onSelectTab = viewModel::selectTvTab,
            onSwitchMode = { viewModel.selectMode(AppMode.SELECTOR) },
            onStartServer = viewModel::startTvServer,
            onStopServer = viewModel::stopTvServer,
            onRegeneratePin = viewModel::regeneratePin,
            onRefreshUsb = viewModel::refreshUsbDevices,
            onOpenAccessibilitySettings = ::openAccessibilitySettings,
            onOpenAppDetailsSettings = ::openAppDetailsSettings,
            onToggleFallbackMode = viewModel::toggleFallbackMode,
            onRefreshDiagnostics = viewModel::refreshDiagnostics,
            onClearDiagnostics = viewModel::clearDiagnostics,
            onStreamHostIpChange = viewModel::updateStreamHostIp,
            onStreamRtspUrlChange = viewModel::updateStreamRtspUrl,
            onToggleStreamDirectController = viewModel::toggleStreamDirectController,
            onSaveStreamConfig = viewModel::saveStreamConfig,
            onRefreshMoonlightStatus = viewModel::refreshMoonlightStatus,
            onLaunchMoonlight = ::launchMoonlight,
            onAddRule = viewModel::startEditingNewRule,
            onEditRule = viewModel::startEditingRule,
            onDeleteRule = viewModel::deleteRule,
            onSaveRule = viewModel::saveRule,
            onDismissRule = viewModel::dismissEditingRule,
            onBeginCapture = viewModel::beginRawCapture,
            onCancelCapture = viewModel::cancelRawCapture,
            onResetDefaultRules = viewModel::resetDefaultRules,
            onClearLogs = viewModel::clearTesterLogs,
          )

          AppMode.PHONE_CONTROLLER -> {
            if (state.showGamepadScreen) {
              PhoneGamepadScreen(
                state = state,
                onButtonEvent = viewModel::onPadButtonEvent,
                onAnalogChange = viewModel::onAnalogStickChanged,
                onToggleStickMode = viewModel::toggleStickMode,
                onToggleHaptics = viewModel::toggleHaptics,
                onExit = { viewModel.setShowGamepadScreen(false) },
              )
            } else {
              PhoneConnectScreen(
                state = state,
                onSwitchMode = { viewModel.selectMode(AppMode.SELECTOR) },
                onRescanWifi = viewModel::rescanWifi,
                onSelectHost = viewModel::selectDiscoveredHost,
                onIpChange = viewModel::updateTargetIp,
                onPortChange = viewModel::updateTargetPort,
                onPinChange = viewModel::updateTargetPin,
                onQrUriChange = viewModel::applyQrPayloadInput,
                onConnect = viewModel::connectToTv,
                onDisconnect = viewModel::disconnectFromTv,
                onOpenGamepad = { viewModel.setShowGamepadScreen(true) },
                onToggleHaptics = viewModel::toggleHaptics,
                onToggleStickMode = viewModel::toggleStickMode,
              )
            }
          }
        }
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshUsbDevices()
    viewModel.refreshLocalIp()
    viewModel.refreshDiagnostics()
    viewModel.refreshMoonlightStatus()
  }

  @SuppressLint("RestrictedApi")
  override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    if (viewModel.onActivityKeyEvent(event)) {
      return true
    }
    return super.dispatchKeyEvent(event)
  }

  override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
    if (viewModel.onActivityMotionEvent(ev)) {
      return true
    }
    return super.dispatchGenericMotionEvent(ev)
  }

  private fun openAccessibilitySettings() {
    val candidates = listOf(
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),
      Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
      val ok = runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
      }.isSuccess
      if (ok) return
    }
  }

  private fun openAppDetailsSettings() {
    val candidates = listOf(
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
      },
      Intent(Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS),
      Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
      val ok = runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
      }.isSuccess
      if (ok) return
    }
  }

  private fun launchMoonlight() {
    val pm = packageManager
    val launchIntent = pm.getLaunchIntentForPackage("com.limelight")
      ?: pm.getLaunchIntentForPackage("com.limelight.noir")
    if (launchIntent != null) {
      launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      runCatching { startActivity(launchIntent) }
      return
    }
    // Fallback to Play Store or GitHub releases if Moonlight isn't installed yet
    val storeCandidates = listOf(
      Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=com.limelight")),
      Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/moonlight-stream/moonlight-android/releases")),
    )
    for (intent in storeCandidates) {
      val ok = runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
      }.isSuccess
      if (ok) return
    }
  }
}
