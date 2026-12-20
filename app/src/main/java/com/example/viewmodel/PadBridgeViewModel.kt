package com.example.viewmodel

import android.app.Application
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.hardware.input.InputManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bridge.BridgeEventBus
import com.example.bridge.ServiceDiagnostics
import com.example.data.MappingRepository
import com.example.model.AppMode
import com.example.model.ConnectedClientInfo
import com.example.model.DiscoveredTvHost
import com.example.model.InputLogEntry
import com.example.model.KeyMappingRule
import com.example.model.MappingTargetType
import com.example.model.PadButton
import com.example.model.PhoneConnectionState
import com.example.model.RawCaptureEvent
import com.example.model.RawInputKind
import com.example.model.TvTab
import com.example.model.UdpProtocol
import com.example.model.UsbDeviceInfo
import com.example.model.keyCodeFriendlyName
import com.example.network.NetworkUtils
import com.example.network.PhoneUdpClient
import com.example.network.TvUdpServer
import kotlin.math.abs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PadBridgeUiState(
  val appMode: AppMode = AppMode.SELECTOR,
  val isTelevisionDevice: Boolean = false,
  val tvTab: TvTab = TvTab.RECEIVER,
  val localIp: String = "127.0.0.1",
  val pairingPin: String = "4821",
  val serverRunning: Boolean = false,
  val serverPort: Int = UdpProtocol.DEFAULT_PORT,
  val nsdRegistered: Boolean = false,
  val serverError: String? = null,
  val totalPackets: Long = 0L,
  val connectedClients: List<ConnectedClientInfo> = emptyList(),
  val usbDevices: List<UsbDeviceInfo> = emptyList(),
  val mappingRules: List<KeyMappingRule> = emptyList(),
  val editingRule: KeyMappingRule? = null,
  val isCapturingRawInput: Boolean = false,
  val serviceConnected: Boolean = false,
  val inputLogs: List<InputLogEntry> = emptyList(),
  val activeButtons: Set<String> = emptySet(),
  val analogX: Float = 0f,
  val analogY: Float = 0f,
  // Phone controller state
  val phoneConnectionState: PhoneConnectionState = PhoneConnectionState.Disconnected,
  val discoveredHosts: List<DiscoveredTvHost> = emptyList(),
  val isScanningWifi: Boolean = false,
  val targetIpInput: String = "",
  val targetPortInput: String = UdpProtocol.DEFAULT_PORT.toString(),
  val targetPinInput: String = "",
  val qrUriInput: String = "",
  val hapticsEnabled: Boolean = true,
  val useAnalogStick: Boolean = false,
  val showGamepadScreen: Boolean = false,
  // Android 14 TV hardening & Moonlight/Sunshine Stream Mode
  val fallbackModeEnabled: Boolean = true,
  val diagnosticLogs: List<String> = emptyList(),
  val streamHostIp: String = "",
  val streamRtspUrl: String = "",
  val streamDirectLaptopController: Boolean = true,
  val moonlightInstalled: Boolean = false,
)

class PadBridgeViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = MappingRepository(application)
  private val tvServer = TvUdpServer(application)
  private val phoneClient = PhoneUdpClient(application)
  private val inputManager =
    application.getSystemService(Context.INPUT_SERVICE) as InputManager

  private val isTv: Boolean = run {
    val uiModeManager = application.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
  }

  private val _uiState = MutableStateFlow(
    PadBridgeUiState(
      appMode = if (isTv) AppMode.TV_HOST else AppMode.SELECTOR,
      isTelevisionDevice = isTv,
      localIp = NetworkUtils.getLocalIpv4Address(application),
      pairingPin = NetworkUtils.generatePairingPin(),
      targetIpInput = repository.getLastHostIp(),
      targetPortInput = repository.getLastHostPort().toString(),
      targetPinInput = repository.getLastPin(),
      hapticsEnabled = repository.getHapticsEnabled(),
      useAnalogStick = repository.getUseAnalogStick(),
      fallbackModeEnabled = repository.getFallbackModeEnabled(),
      diagnosticLogs = ServiceDiagnostics.readRecent(application),
      streamHostIp = repository.getStreamHostIp(),
      streamRtspUrl = repository.getStreamRtspUrl(),
      streamDirectLaptopController = repository.getStreamDirectLaptopController(),
      moonlightInstalled = checkMoonlightInstalled(application),
      mappingRules = repository.rules.value,
      usbDevices = scanUsbGamepads(),
    )
  )
  val uiState: StateFlow<PadBridgeUiState> = _uiState.asStateFlow()

  private var lastAxisMask: Map<Int, Int> = emptyMap()

  private val deviceListener = object : InputManager.InputDeviceListener {
    override fun onInputDeviceAdded(deviceId: Int) = refreshUsbDevices()
    override fun onInputDeviceRemoved(deviceId: Int) = refreshUsbDevices()
    override fun onInputDeviceChanged(deviceId: Int) = refreshUsbDevices()
  }

  init {
    inputManager.registerInputDeviceListener(deviceListener, null)
    observeFlows()
    if (isTv) {
      startTvServer()
    }
  }

  private fun observeFlows() {
    viewModelScope.launch {
      repository.rules.collect { rules ->
        _uiState.update { it.copy(mappingRules = rules) }
      }
    }
    viewModelScope.launch {
      BridgeEventBus.serviceConnected.collect { connected ->
        _uiState.update { it.copy(serviceConnected = connected) }
      }
    }
    viewModelScope.launch {
      BridgeEventBus.inputLogs.collect { logs ->
        _uiState.update { it.copy(inputLogs = logs) }
      }
    }
    viewModelScope.launch {
      BridgeEventBus.activeButtons.collect { active ->
        _uiState.update { it.copy(activeButtons = active) }
      }
    }
    viewModelScope.launch {
      BridgeEventBus.analogState.collect { (x, y) ->
        _uiState.update { it.copy(analogX = x, analogY = y) }
      }
    }
    viewModelScope.launch {
      BridgeEventBus.rawCaptureEvents.collect { capture ->
        applyCapturedRawInput(capture)
      }
    }
    viewModelScope.launch {
      tvServer.isRunning.collect { running ->
        _uiState.update { it.copy(serverRunning = running) }
      }
    }
    viewModelScope.launch {
      tvServer.nsdRegistered.collect { registered ->
        _uiState.update { it.copy(nsdRegistered = registered) }
      }
    }
    viewModelScope.launch {
      tvServer.port.collect { port ->
        _uiState.update { it.copy(serverPort = port) }
      }
    }
    viewModelScope.launch {
      tvServer.clients.collect { clients ->
        _uiState.update { it.copy(connectedClients = clients) }
      }
    }
    viewModelScope.launch {
      tvServer.totalPackets.collect { count ->
        _uiState.update { it.copy(totalPackets = count) }
      }
    }
    viewModelScope.launch {
      tvServer.lastError.collect { err ->
        _uiState.update { it.copy(serverError = err) }
      }
    }
    viewModelScope.launch {
      phoneClient.connectionState.collect { state ->
        _uiState.update { it.copy(phoneConnectionState = state) }
      }
    }
    viewModelScope.launch {
      phoneClient.discoveredHosts.collect { hosts ->
        _uiState.update { it.copy(discoveredHosts = hosts) }
      }
    }
    viewModelScope.launch {
      phoneClient.isScanning.collect { scanning ->
        _uiState.update { it.copy(isScanningWifi = scanning) }
      }
    }
  }

  // region Mode & Navigation
  fun selectMode(mode: AppMode) {
    _uiState.update {
      it.copy(
        appMode = mode,
        localIp = NetworkUtils.getLocalIpv4Address(getApplication()),
      )
    }
    when (mode) {
      AppMode.TV_HOST -> {
        phoneClient.stopDiscovery()
        phoneClient.disconnect()
        refreshUsbDevices()
        if (!tvServer.isRunning.value) startTvServer()
      }
      AppMode.PHONE_CONTROLLER -> {
        tvServer.stop()
        phoneClient.startDiscovery()
      }
      AppMode.SELECTOR -> {
        phoneClient.stopDiscovery()
      }
    }
  }

  fun selectTvTab(tab: TvTab) {
    _uiState.update { it.copy(tvTab = tab) }
    if (tab == TvTab.RECEIVER) {
      refreshUsbDevices()
      refreshLocalIp()
    }
  }

  fun setShowGamepadScreen(show: Boolean) {
    _uiState.update { it.copy(showGamepadScreen = show) }
  }
  // endregion

  // region TV Host Controls
  fun refreshLocalIp() {
    _uiState.update { it.copy(localIp = NetworkUtils.getLocalIpv4Address(getApplication())) }
  }

  fun startTvServer() {
    refreshLocalIp()
    tvServer.start(_uiState.value.pairingPin, UdpProtocol.DEFAULT_PORT)
  }

  fun stopTvServer() {
    tvServer.stop()
  }

  fun regeneratePin() {
    val newPin = NetworkUtils.generatePairingPin()
    _uiState.update { it.copy(pairingPin = newPin) }
    tvServer.updatePin(newPin)
  }

  fun refreshUsbDevices() {
    _uiState.update { it.copy(usbDevices = scanUsbGamepads()) }
  }

  private fun scanUsbGamepads(): List<UsbDeviceInfo> =
    inputManager.inputDeviceIds.toList().mapNotNull { id ->
      val dev = inputManager.getInputDevice(id) ?: return@mapNotNull null
      val isGamepad = (dev.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
      val isJoystick = (dev.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
      val isExternal = dev.isExternal
      if (!isGamepad && !isJoystick && !isExternal) return@mapNotNull null
      UsbDeviceInfo(
        deviceId = dev.id,
        name = dev.name ?: "Generic USB Device",
        vendorId = dev.vendorId,
        productId = dev.productId,
        sources = dev.sources,
        isGamepad = isGamepad,
        isJoystick = isJoystick,
      )
    }

  fun startEditingNewRule() {
    _uiState.update { it.copy(editingRule = repository.createEmptyRule()) }
  }

  fun startEditingRule(rule: KeyMappingRule) {
    _uiState.update { it.copy(editingRule = rule) }
  }

  fun dismissEditingRule() {
    BridgeEventBus.stopCapture()
    _uiState.update { it.copy(editingRule = null, isCapturingRawInput = false) }
  }

  fun beginRawCapture() {
    val ruleId = _uiState.value.editingRule?.id ?: return
    BridgeEventBus.startCapture(ruleId)
    _uiState.update { it.copy(isCapturingRawInput = true) }
  }

  fun cancelRawCapture() {
    BridgeEventBus.stopCapture()
    _uiState.update { it.copy(isCapturingRawInput = false) }
  }

  private fun applyCapturedRawInput(capture: RawCaptureEvent) {
    val current = _uiState.value.editingRule ?: return
    BridgeEventBus.stopCapture()
    _uiState.update {
      it.copy(
        editingRule = current.copy(
          rawKind = capture.rawKind,
          rawCode = capture.rawCode,
          rawLabel = capture.rawLabel,
        ),
        isCapturingRawInput = false,
      )
    }
  }

  fun saveRule(rule: KeyMappingRule) {
    repository.upsertRule(rule)
    BridgeEventBus.stopCapture()
    _uiState.update { it.copy(editingRule = null, isCapturingRawInput = false) }
  }

  fun deleteRule(ruleId: String) {
    repository.deleteRule(ruleId)
  }

  fun resetDefaultRules() {
    repository.resetDefaults()
  }

  fun clearTesterLogs() {
    BridgeEventBus.clearLogs()
  }

  /**
   * Called from MainActivity.dispatchKeyEvent so USB gamepads and TV remotes are captured
   * directly inside the Mapper & Tester screens even before AccessibilityService is enabled.
   */
  fun onActivityKeyEvent(event: KeyEvent): Boolean {
    if (_uiState.value.appMode != AppMode.TV_HOST) return false
    val source = event.source
    val isGamepad =
      (source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
        (source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
        event.keyCode in KeyEvent.KEYCODE_BUTTON_1..KeyEvent.KEYCODE_BUTTON_16 ||
        event.keyCode in KeyEvent.KEYCODE_BUTTON_A..KeyEvent.KEYCODE_BUTTON_MODE

    val pressed = event.action == KeyEvent.ACTION_DOWN
    val rawName = "${KeyEvent.keyCodeToString(event.keyCode)} (${event.keyCode})"

    // Capture mode accepts any USB gamepad button (or non-confirm keys)
    if (pressed && _uiState.value.isCapturingRawInput && isGamepad) {
      applyCapturedRawInput(
        RawCaptureEvent(
          rawKind = RawInputKind.KEY,
          rawCode = event.keyCode,
          rawLabel = rawName,
          deviceName = event.device?.name ?: "USB Gamepad",
        )
      )
      return true
    }

    if (event.repeatCount == 0 && (isGamepad || _uiState.value.tvTab == TvTab.TESTER)) {
      val rule = repository.findMatchForKey(event.keyCode)
      val mapped = rule?.targetSummary() ?: if (isGamepad) "Unmapped" else keyCodeFriendlyName(event.keyCode)
      val sourceLabel = if (isGamepad) "USB" else "REMOTE"
      BridgeEventBus.recordEvent(sourceLabel, rawName, mapped, pressed)

      val visualKey = rule?.let {
        keyCodeFriendlyName(it.targetKeyCode).removePrefix("KEYCODE_")
      } ?: KeyEvent.keyCodeToString(event.keyCode).removePrefix("KEYCODE_")
      BridgeEventBus.setButtonActive(visualKey, pressed)

      // Execute touch gesture fallback only when not on Mapper UI
      if (pressed && rule != null && _uiState.value.tvTab != TvTab.MAPPER) {
        if (rule.targetType == MappingTargetType.TOUCH_POINT) {
          BridgeEventBus.injectTouchFraction(rule.touchXFraction, rule.touchYFraction)
        }
      }
    }
    return false
  }

  /**
   * Called from MainActivity.dispatchGenericMotionEvent to decode USB joystick and hat axes.
   */
  fun onActivityMotionEvent(event: MotionEvent): Boolean {
    if (_uiState.value.appMode != AppMode.TV_HOST) return false
    if ((event.source and InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK &&
      (event.source and InputDevice.SOURCE_CLASS_JOYSTICK) == 0
    ) {
      return false
    }

    val x = event.getAxisValue(MotionEvent.AXIS_X)
    val y = event.getAxisValue(MotionEvent.AXIS_Y)
    val hatX = event.getAxisValue(MotionEvent.AXIS_HAT_X)
    val hatY = event.getAxisValue(MotionEvent.AXIS_HAT_Y)

    BridgeEventBus.updateAnalog(
      if (abs(hatX) > 0.2f) hatX else x,
      if (abs(hatY) > 0.2f) hatY else y,
    )

    val axes = listOf(
      MotionEvent.AXIS_HAT_X to hatX,
      MotionEvent.AXIS_HAT_Y to hatY,
      MotionEvent.AXIS_X to x,
      MotionEvent.AXIS_Y to y,
      MotionEvent.AXIS_Z to event.getAxisValue(MotionEvent.AXIS_Z),
      MotionEvent.AXIS_RZ to event.getAxisValue(MotionEvent.AXIS_RZ),
    )

    val updatedMask = lastAxisMask.toMutableMap()
    for ((axis, value) in axes) {
      val dir = when {
        value > 0.6f -> 1
        value < -0.6f -> -1
        else -> 0
      }
      val prev = lastAxisMask[axis] ?: 0
      if (dir != prev) {
        updatedMask[axis] = dir
        val axisName = MotionEvent.axisToString(axis)
        if (dir != 0 && _uiState.value.isCapturingRawInput) {
          applyCapturedRawInput(
            RawCaptureEvent(
              rawKind = if (dir > 0) RawInputKind.AXIS_POS else RawInputKind.AXIS_NEG,
              rawCode = axis,
              rawLabel = "$axisName ${if (dir > 0) "+" else "-"}",
              deviceName = event.device?.name ?: "USB Joystick",
            )
          )
          lastAxisMask = updatedMask
          return true
        }
        val activeDir = if (dir != 0) dir else prev
        val rule = repository.findMatchForAxis(axis, positive = activeDir > 0)
        val pressed = dir != 0
        if (axis == MotionEvent.AXIS_HAT_X || axis == MotionEvent.AXIS_HAT_Y || rule != null) {
          BridgeEventBus.recordEvent(
            source = "USB-AXIS",
            rawDescription = "$axisName ${if (activeDir > 0) "+" else "-"} (${"%.2f".format(value)})",
            mappedDescription = rule?.targetSummary() ?: "Analog",
            pressed = pressed,
            axisValue = value,
          )
          if (rule != null) {
            val visualKey = keyCodeFriendlyName(rule.targetKeyCode).removePrefix("KEYCODE_")
            BridgeEventBus.setButtonActive(visualKey, pressed)
          }
        }
      }
    }
    lastAxisMask = updatedMask
    return false
  }
  // endregion

  // region Phone Controller Controls
  fun updateTargetIp(ip: String) {
    _uiState.update { it.copy(targetIpInput = ip) }
  }

  fun updateTargetPort(port: String) {
    _uiState.update { it.copy(targetPortInput = port.filter(Char::isDigit).take(5)) }
  }

  fun updateTargetPin(pin: String) {
    _uiState.update { it.copy(targetPinInput = pin.filter(Char::isDigit).take(4)) }
  }

  fun applyQrPayloadInput(raw: String) {
    _uiState.update { it.copy(qrUriInput = raw) }
    val parsed = UdpProtocol.parseQrPayload(raw) ?: return
    _uiState.update {
      it.copy(
        targetIpInput = parsed.ip,
        targetPortInput = parsed.port.toString(),
        targetPinInput = parsed.pin.take(4),
      )
    }
  }

  fun selectDiscoveredHost(host: DiscoveredTvHost) {
    _uiState.update {
      it.copy(
        targetIpInput = host.ip,
        targetPortInput = host.port.toString(),
      )
    }
  }

  fun rescanWifi() {
    phoneClient.stopDiscovery()
    phoneClient.startDiscovery()
  }

  fun connectToTv() {
    val state = _uiState.value
    val ip = state.targetIpInput.trim()
    val port = state.targetPortInput.toIntOrNull() ?: UdpProtocol.DEFAULT_PORT
    val pin = state.targetPinInput.trim()
    repository.saveConnectionParams(ip, port, pin)
    phoneClient.connect(ip, port, pin)
    if (ip.isNotEmpty() && pin.length == 4) {
      _uiState.update { it.copy(showGamepadScreen = true) }
    }
  }

  fun disconnectFromTv() {
    phoneClient.disconnect()
    _uiState.update { it.copy(showGamepadScreen = false) }
  }

  fun toggleHaptics() {
    val next = !_uiState.value.hapticsEnabled
    repository.saveHapticsEnabled(next)
    _uiState.update { it.copy(hapticsEnabled = next) }
  }

  fun toggleStickMode() {
    val next = !_uiState.value.useAnalogStick
    repository.saveUseAnalogStick(next)
    _uiState.update { it.copy(useAnalogStick = next) }
  }

  fun onPadButtonEvent(button: PadButton, pressed: Boolean) {
    if (pressed && _uiState.value.hapticsEnabled) {
      triggerHapticTick()
    }
    phoneClient.sendButton(button, pressed)
  }

  fun onAnalogStickChanged(x: Float, y: Float, forceSend: Boolean = false) {
    phoneClient.sendAxis(x, y, forceSend)
  }

  private fun triggerHapticTick() {
    val app = getApplication<Application>()
    runCatching {
      val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = app.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vm.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        app.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
      }
      if (vibrator.hasVibrator()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vibrator.vibrate(VibrationEffect.createOneShot(14L, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
          @Suppress("DEPRECATION")
          vibrator.vibrate(14L)
        }
      }
    }
  }
  // endregion

  // region Android 14 TV Fallback, Diagnostics & Stream Mode
  fun toggleFallbackMode() {
    val next = !_uiState.value.fallbackModeEnabled
    repository.saveFallbackModeEnabled(next)
    _uiState.update { it.copy(fallbackModeEnabled = next) }
  }

  fun refreshDiagnostics() {
    _uiState.update { it.copy(diagnosticLogs = ServiceDiagnostics.readRecent(getApplication())) }
  }

  fun clearDiagnostics() {
    ServiceDiagnostics.clear(getApplication())
    _uiState.update { it.copy(diagnosticLogs = emptyList()) }
  }

  fun updateStreamHostIp(ip: String) {
    _uiState.update { it.copy(streamHostIp = ip) }
  }

  fun updateStreamRtspUrl(url: String) {
    _uiState.update { it.copy(streamRtspUrl = url) }
  }

  fun toggleStreamDirectController() {
    val next = !_uiState.value.streamDirectLaptopController
    _uiState.update { it.copy(streamDirectLaptopController = next) }
    saveStreamConfig()
  }

  fun saveStreamConfig() {
    val s = _uiState.value
    repository.saveStreamConfig(s.streamHostIp, s.streamRtspUrl, s.streamDirectLaptopController)
  }

  fun refreshMoonlightStatus() {
    _uiState.update { it.copy(moonlightInstalled = checkMoonlightInstalled(getApplication())) }
  }

  private fun checkMoonlightInstalled(context: Context): Boolean =
    runCatching {
      val pm = context.packageManager
      pm.getLaunchIntentForPackage("com.limelight") != null ||
        pm.getLaunchIntentForPackage("com.limelight.noir") != null
    }.getOrDefault(false)
  // endregion

  override fun onCleared() {
    inputManager.unregisterInputDeviceListener(deviceListener)
    tvServer.stop()
    phoneClient.stopDiscovery()
    phoneClient.disconnect()
    super.onCleared()
  }
}
