package com.example.bridge

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.util.DisplayMetrics
import android.view.InputDevice
import android.view.KeyEvent
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import com.example.data.MappingRepository
import com.example.model.MappingTargetType
import com.example.model.RawCaptureEvent
import com.example.model.RawInputKind
import com.example.model.keyCodeFriendlyName

/**
 * Low-footprint AccessibilityService hardened for Android 14 (1 GB RAM) Smart TVs.
 * Every lifecycle and callback entry point is wrapped in strict try/catch guards with local
 * diagnostics so restricted ROM quirks never crash or auto-disable the service.
 */
class PadBridgeAccessibilityService : AccessibilityService(), BridgeActionInjector {

  private var repository: MappingRepository? = null

  override fun onServiceConnected() {
    try {
      super.onServiceConnected()
      repository = runCatching { MappingRepository(this) }
        .onFailure { ServiceDiagnostics.log(this, "Repository init failed", it) }
        .getOrNull()
      BridgeEventBus.serviceDelegate = this
      BridgeEventBus.setServiceConnected(true)
      ServiceDiagnostics.log(this, "AccessibilityService connected (SDK ${Build.VERSION.SDK_INT})")
      BridgeEventBus.recordEvent(
        source = "SERVICE",
        rawDescription = "AccessibilityService connected",
        mappedDescription = "Bridge ready",
        pressed = true,
      )
    } catch (t: Throwable) {
      ServiceDiagnostics.log(this, "onServiceConnected error", t)
      BridgeEventBus.setServiceConnected(false)
    }
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    try {
      // Minimal footprint: window content retrieval is disabled in accessibility_service_config.xml
      if (event == null) return
    } catch (t: Throwable) {
      ServiceDiagnostics.log(this, "onAccessibilityEvent error", t)
    }
  }

  override fun onInterrupt() {
    try {
      ServiceDiagnostics.log(this, "AccessibilityService interrupted")
    } catch (_: Throwable) {
    }
  }

  override fun onKeyEvent(event: KeyEvent): Boolean {
    return try {
      handleGamepadKeyEvent(event)
    } catch (t: Throwable) {
      ServiceDiagnostics.log(this, "onKeyEvent error", t)
      false
    }
  }

  private fun handleGamepadKeyEvent(event: KeyEvent): Boolean {
    val device = event.device
    val source = event.source
    val isGamepadOrJoystick =
      (source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
        (source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
        isGenericUsbButton(event.keyCode)

    if (!isGamepadOrJoystick) {
      return false
    }

    val pressed = event.action == KeyEvent.ACTION_DOWN
    val rawLabel = "${KeyEvent.keyCodeToString(event.keyCode)} (${event.keyCode})"
    val deviceName = device?.name ?: "USB Gamepad"

    // If user is actively capturing a button on the KeyMapper screen, emit and swallow
    if (pressed && BridgeEventBus.capturingRuleId.value != null) {
      BridgeEventBus.emitRawCapture(
        RawCaptureEvent(
          rawKind = RawInputKind.KEY,
          rawCode = event.keyCode,
          rawLabel = rawLabel,
          deviceName = deviceName,
        )
      )
      return true
    }

    val repo = repository ?: runCatching { MappingRepository(this) }.getOrNull().also {
      repository = it
    } ?: return false

    val rule = repo.findMatchForKey(event.keyCode)
    val mappedLabel = rule?.targetSummary() ?: "Unmapped"

    if (event.repeatCount == 0) {
      BridgeEventBus.recordEvent(
        source = "USB",
        rawDescription = rawLabel,
        mappedDescription = mappedLabel,
        pressed = pressed,
      )
      val visualKey = rule?.let { keyCodeFriendlyName(it.targetKeyCode).removePrefix("KEYCODE_") }
        ?: KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_")
      BridgeEventBus.setButtonActive(visualKey, pressed)
    }

    if (rule == null) {
      return false
    }

    return when (rule.targetType) {
      MappingTargetType.TOUCH_POINT -> {
        if (pressed && event.repeatCount == 0) {
          dispatchNormalizedTap(rule.touchXFraction, rule.touchYFraction)
        }
        true
      }
      MappingTargetType.KEYCODE -> {
        when (rule.targetKeyCode) {
          KeyEvent.KEYCODE_BACK -> {
            if (pressed && event.repeatCount == 0) performBack()
            true
          }
          KeyEvent.KEYCODE_HOME -> {
            if (pressed && event.repeatCount == 0) performHome()
            true
          }
          else -> false
        }
      }
    }
  }

  override fun performBack(): Boolean =
    try {
      performGlobalAction(GLOBAL_ACTION_BACK)
    } catch (t: Throwable) {
      ServiceDiagnostics.log(this, "performBack failed", t)
      false
    }

  override fun performHome(): Boolean =
    try {
      performGlobalAction(GLOBAL_ACTION_HOME)
    } catch (t: Throwable) {
      ServiceDiagnostics.log(this, "performHome failed", t)
      false
    }

  override fun performKeyFeedback(keyCode: Int): Boolean =
    keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_HOME

  override fun dispatchNormalizedTap(xFraction: Float, yFraction: Float): Boolean {
    return try {
      val (screenW, screenH) = getScreenDimensions()
      val x = (xFraction.coerceIn(0.02f, 0.98f) * screenW).coerceIn(1f, (screenW - 1).toFloat())
      val y = (yFraction.coerceIn(0.02f, 0.98f) * screenH).coerceIn(1f, (screenH - 1).toFloat())
      val path = Path().apply { moveTo(x, y) }
      val stroke = GestureDescription.StrokeDescription(path, 0L, 45L)
      val gesture = GestureDescription.Builder().addStroke(stroke).build()
      dispatchGesture(gesture, null, null)
    } catch (t: Throwable) {
      ServiceDiagnostics.log(this, "dispatchNormalizedTap failed", t)
      false
    }
  }

  private fun getScreenDimensions(): Pair<Int, Int> {
    val wm = getSystemService(WINDOW_SERVICE) as WindowManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = wm.currentWindowMetrics.bounds
      bounds.width().coerceAtLeast(1) to bounds.height().coerceAtLeast(1)
    } else {
      @Suppress("DEPRECATION")
      val metrics = DisplayMetrics().also { wm.defaultDisplay.getRealMetrics(it) }
      metrics.widthPixels.coerceAtLeast(1) to metrics.heightPixels.coerceAtLeast(1)
    }
  }

  private fun isGenericUsbButton(keyCode: Int): Boolean =
    keyCode in KeyEvent.KEYCODE_BUTTON_1..KeyEvent.KEYCODE_BUTTON_16 ||
      keyCode in KeyEvent.KEYCODE_BUTTON_A..KeyEvent.KEYCODE_BUTTON_MODE

  override fun onUnbind(intent: Intent?): Boolean {
    try {
      ServiceDiagnostics.log(this, "AccessibilityService unbound")
    } catch (_: Throwable) {
    }
    BridgeEventBus.serviceDelegate = null
    BridgeEventBus.setServiceConnected(false)
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    try {
      ServiceDiagnostics.log(this, "AccessibilityService destroyed")
    } catch (_: Throwable) {
    }
    BridgeEventBus.serviceDelegate = null
    BridgeEventBus.setServiceConnected(false)
    super.onDestroy()
  }
}
