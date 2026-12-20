package com.example.bridge

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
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
 * AccessibilityService that intercepts generic USB gamepad KeyEvents, applies user mappings,
 * dispatches touch-coordinate gestures (for games without native HID support), and executes
 * global actions (Back/Home) for both USB gamepads and the Wi-Fi Phone Controller.
 */
class PadBridgeAccessibilityService : AccessibilityService(), BridgeActionInjector {

  private lateinit var repository: MappingRepository

  override fun onServiceConnected() {
    super.onServiceConnected()
    repository = MappingRepository(this)
    BridgeEventBus.serviceDelegate = this
    BridgeEventBus.setServiceConnected(true)
    BridgeEventBus.recordEvent(
      source = "SERVICE",
      rawDescription = "AccessibilityService connected",
      mappedDescription = "Bridge ready",
      pressed = true,
    )
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    // Minimal overhead: window event reading is disabled in accessibility_service_config.xml
  }

  override fun onInterrupt() {
    // No persistent speech/audio feedback to interrupt
  }

  override fun onKeyEvent(event: KeyEvent): Boolean {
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

    if (!::repository.isInitialized) {
      repository = MappingRepository(this)
    }

    val rule = repository.findMatchForKey(event.keyCode)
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
          else -> false // Let mapped system-supported keycodes continue to the active game/window
        }
      }
    }
  }

  override fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

  override fun performHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

  override fun performKeyFeedback(keyCode: Int): Boolean {
    // Non-root Android prohibits cross-app KeyEvent injection without INJECT_EVENTS permission.
    // Global actions & touch gestures work universally; log key events cleanly inside the bridge.
    return keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_HOME
  }

  override fun dispatchNormalizedTap(xFraction: Float, yFraction: Float): Boolean {
    val (screenW, screenH) = getScreenDimensions()
    val x = (xFraction.coerceIn(0.02f, 0.98f) * screenW).coerceIn(1f, (screenW - 1).toFloat())
    val y = (yFraction.coerceIn(0.02f, 0.98f) * screenH).coerceIn(1f, (screenH - 1).toFloat())
    val path = Path().apply { moveTo(x, y) }
    val stroke = GestureDescription.StrokeDescription(path, 0L, 45L)
    val gesture = GestureDescription.Builder().addStroke(stroke).build()
    return dispatchGesture(gesture, null, null)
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

  override fun onUnbind(intent: android.content.Intent?): Boolean {
    BridgeEventBus.serviceDelegate = null
    BridgeEventBus.setServiceConnected(false)
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    BridgeEventBus.serviceDelegate = null
    BridgeEventBus.setServiceConnected(false)
    super.onDestroy()
  }
}
