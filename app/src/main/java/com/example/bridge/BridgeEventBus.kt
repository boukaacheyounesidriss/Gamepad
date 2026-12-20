package com.example.bridge

import android.view.KeyEvent
import com.example.model.InputLogEntry
import com.example.model.RawCaptureEvent
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-wide reactive bus linking raw USB input capture, the local UDP receiver,
 * PadBridgeAccessibilityService, and the Jetpack Compose UI.
 */
object BridgeEventBus {
  private const val MAX_LOG_ITEMS = 40
  private val idCounter = AtomicLong(1L)

  private val _serviceConnected = MutableStateFlow(false)
  val serviceConnected: StateFlow<Boolean> = _serviceConnected.asStateFlow()

  private val _inputLogs = MutableStateFlow<List<InputLogEntry>>(emptyList())
  val inputLogs: StateFlow<List<InputLogEntry>> = _inputLogs.asStateFlow()

  private val _activeButtons = MutableStateFlow<Set<String>>(emptySet())
  val activeButtons: StateFlow<Set<String>> = _activeButtons.asStateFlow()

  private val _analogState = MutableStateFlow(0f to 0f)
  val analogState: StateFlow<Pair<Float, Float>> = _analogState.asStateFlow()

  private val _capturingRuleId = MutableStateFlow<String?>(null)
  val capturingRuleId: StateFlow<String?> = _capturingRuleId.asStateFlow()

  private val _rawCaptureEvents = MutableSharedFlow<RawCaptureEvent>(extraBufferCapacity = 16)
  val rawCaptureEvents: SharedFlow<RawCaptureEvent> = _rawCaptureEvents.asSharedFlow()

  @Volatile
  var serviceDelegate: BridgeActionInjector? = null

  fun setServiceConnected(connected: Boolean) {
    _serviceConnected.value = connected
  }

  fun startCapture(ruleId: String) {
    _capturingRuleId.value = ruleId
  }

  fun stopCapture() {
    _capturingRuleId.value = null
  }

  fun emitRawCapture(event: RawCaptureEvent) {
    _rawCaptureEvents.tryEmit(event)
  }

  fun recordEvent(
    source: String,
    rawDescription: String,
    mappedDescription: String,
    pressed: Boolean,
    axisValue: Float? = null,
  ) {
    val entry =
      InputLogEntry(
        id = idCounter.getAndIncrement(),
        timestampMs = System.currentTimeMillis(),
        source = source,
        rawDescription = rawDescription,
        mappedDescription = mappedDescription,
        pressed = pressed,
        axisValue = axisValue,
      )
    val updated = ArrayList<InputLogEntry>(MAX_LOG_ITEMS)
    updated.add(entry)
    val existing = _inputLogs.value
    for (i in 0 until minOf(existing.size, MAX_LOG_ITEMS - 1)) {
      updated.add(existing[i])
    }
    _inputLogs.value = updated
  }

  fun setButtonActive(key: String, pressed: Boolean) {
    val current = _activeButtons.value
    _activeButtons.value = if (pressed) current + key else current - key
  }

  fun updateAnalog(x: Float, y: Float) {
    _analogState.value = x.coerceIn(-1f, 1f) to y.coerceIn(-1f, 1f)
  }

  fun clearLogs() {
    _inputLogs.value = emptyList()
  }

  fun injectMappedKey(keyCode: Int, pressed: Boolean) {
    if (pressed) {
      when (keyCode) {
        KeyEvent.KEYCODE_BACK -> serviceDelegate?.performBack()
        KeyEvent.KEYCODE_HOME -> serviceDelegate?.performHome()
        else -> serviceDelegate?.performKeyFeedback(keyCode)
      }
    }
  }

  fun injectTouchFraction(xFraction: Float, yFraction: Float) {
    serviceDelegate?.dispatchNormalizedTap(xFraction, yFraction)
  }
}

interface BridgeActionInjector {
  fun performBack(): Boolean
  fun performHome(): Boolean
  fun performKeyFeedback(keyCode: Int): Boolean
  fun dispatchNormalizedTap(xFraction: Float, yFraction: Float): Boolean
}
