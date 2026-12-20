package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.view.KeyEvent
import android.view.MotionEvent
import com.example.model.KeyMappingRule
import com.example.model.MappingTargetType
import com.example.model.RawInputKind
import com.example.model.UdpProtocol
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray

class MappingRepository(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _rules = MutableStateFlow(loadRules())
  val rules: StateFlow<List<KeyMappingRule>> = _rules.asStateFlow()

  private fun loadRules(): List<KeyMappingRule> {
    val raw = prefs.getString(KEY_RULES, null) ?: return defaultRules()
    return runCatching {
      val array = JSONArray(raw)
      buildList {
        for (i in 0 until array.length()) {
          add(KeyMappingRule.fromJson(array.getJSONObject(i)))
        }
      }.ifEmpty { defaultRules() }
    }.getOrDefault(defaultRules())
  }

  private fun saveRules(list: List<KeyMappingRule>) {
    val array = JSONArray()
    list.forEach { array.put(it.toJson()) }
    prefs.edit().putString(KEY_RULES, array.toString()).apply()
    _rules.value = list
  }

  fun upsertRule(rule: KeyMappingRule) {
    val current = _rules.value.toMutableList()
    val index = current.indexOfFirst { it.id == rule.id }
    if (index >= 0) {
      current[index] = rule
    } else {
      current.add(rule)
    }
    saveRules(current)
  }

  fun deleteRule(ruleId: String) {
    saveRules(_rules.value.filterNot { it.id == ruleId })
  }

  fun resetDefaults() {
    saveRules(defaultRules())
  }

  fun findMatchForKey(keyCode: Int): KeyMappingRule? =
    _rules.value.firstOrNull { it.rawKind == RawInputKind.KEY && it.rawCode == keyCode }

  fun findMatchForAxis(axis: Int, positive: Boolean): KeyMappingRule? {
    val kind = if (positive) RawInputKind.AXIS_POS else RawInputKind.AXIS_NEG
    return _rules.value.firstOrNull { it.rawKind == kind && it.rawCode == axis }
  }

  fun getLastHostIp(): String = prefs.getString(KEY_LAST_IP, "") ?: ""
  fun getLastHostPort(): Int = prefs.getInt(KEY_LAST_PORT, UdpProtocol.DEFAULT_PORT)
  fun getLastPin(): String = prefs.getString(KEY_LAST_PIN, "") ?: ""
  fun getHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS, true)
  fun getUseAnalogStick(): Boolean = prefs.getBoolean(KEY_ANALOG, false)
  fun getFallbackModeEnabled(): Boolean = prefs.getBoolean(KEY_FALLBACK_MODE, true)
  fun getStreamHostIp(): String = prefs.getString(KEY_STREAM_HOST_IP, "") ?: ""
  fun getStreamRtspUrl(): String = prefs.getString(KEY_STREAM_RTSP_URL, "") ?: ""
  fun getStreamDirectLaptopController(): Boolean =
    prefs.getBoolean(KEY_STREAM_DIRECT_CONTROLLER, true)

  fun saveConnectionParams(ip: String, port: Int, pin: String) {
    prefs.edit()
      .putString(KEY_LAST_IP, ip)
      .putInt(KEY_LAST_PORT, port)
      .putString(KEY_LAST_PIN, pin)
      .apply()
  }

  fun saveHapticsEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_HAPTICS, enabled).apply()
  }

  fun saveUseAnalogStick(analog: Boolean) {
    prefs.edit().putBoolean(KEY_ANALOG, analog).apply()
  }

  fun saveFallbackModeEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_FALLBACK_MODE, enabled).apply()
  }

  fun saveStreamConfig(hostIp: String, rtspUrl: String, directLaptopController: Boolean) {
    prefs.edit()
      .putString(KEY_STREAM_HOST_IP, hostIp.trim())
      .putString(KEY_STREAM_RTSP_URL, rtspUrl.trim())
      .putBoolean(KEY_STREAM_DIRECT_CONTROLLER, directLaptopController)
      .apply()
  }

  fun createEmptyRule(): KeyMappingRule =
    KeyMappingRule(
      id = UUID.randomUUID().toString(),
      label = "Custom Rule",
      rawKind = RawInputKind.KEY,
      rawCode = KeyEvent.KEYCODE_BUTTON_1,
      rawLabel = "BUTTON_1 (188)",
      targetType = MappingTargetType.KEYCODE,
      targetKeyCode = KeyEvent.KEYCODE_BUTTON_A,
    )

  companion object {
    private const val PREFS_NAME = "padbridge_prefs"
    private const val KEY_RULES = "mapping_rules_v1"
    private const val KEY_LAST_IP = "last_host_ip"
    private const val KEY_LAST_PORT = "last_host_port"
    private const val KEY_LAST_PIN = "last_pin"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_ANALOG = "use_analog_stick"
    private const val KEY_FALLBACK_MODE = "fallback_no_accessibility"
    private const val KEY_STREAM_HOST_IP = "stream_host_ip"
    private const val KEY_STREAM_RTSP_URL = "stream_rtsp_url"
    private const val KEY_STREAM_DIRECT_CONTROLLER = "stream_direct_controller"

    /**
     * Common presets for generic USB DirectInput / HID gamepads (such as UCOM twin/single pads)
     * whose buttons arrive as KEYCODE_BUTTON_1..10 and axes arrive as AXIS_X/Y/HAT.
     */
    fun defaultRules(): List<KeyMappingRule> = listOf(
      KeyMappingRule(
        id = "preset_btn_1",
        label = "Triangle / Button 1",
        rawKind = RawInputKind.KEY,
        rawCode = KeyEvent.KEYCODE_BUTTON_1,
        rawLabel = "BUTTON_1 (188)",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_BUTTON_Y,
      ),
      KeyMappingRule(
        id = "preset_btn_2",
        label = "Circle / Button 2",
        rawKind = RawInputKind.KEY,
        rawCode = KeyEvent.KEYCODE_BUTTON_2,
        rawLabel = "BUTTON_2 (189)",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_BUTTON_B,
      ),
      KeyMappingRule(
        id = "preset_btn_3",
        label = "Cross / Button 3",
        rawKind = RawInputKind.KEY,
        rawCode = KeyEvent.KEYCODE_BUTTON_3,
        rawLabel = "BUTTON_3 (190)",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_BUTTON_A,
      ),
      KeyMappingRule(
        id = "preset_btn_4",
        label = "Square / Button 4",
        rawKind = RawInputKind.KEY,
        rawCode = KeyEvent.KEYCODE_BUTTON_4,
        rawLabel = "BUTTON_4 (191)",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_BUTTON_X,
      ),
      KeyMappingRule(
        id = "preset_l1",
        label = "Left Shoulder (L1)",
        rawKind = RawInputKind.KEY,
        rawCode = KeyEvent.KEYCODE_BUTTON_5,
        rawLabel = "BUTTON_5 (192)",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_BUTTON_L1,
      ),
      KeyMappingRule(
        id = "preset_r1",
        label = "Right Shoulder (R1)",
        rawKind = RawInputKind.KEY,
        rawCode = KeyEvent.KEYCODE_BUTTON_6,
        rawLabel = "BUTTON_6 (193)",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_BUTTON_R1,
      ),
      KeyMappingRule(
        id = "preset_select",
        label = "Select / Coin",
        rawKind = RawInputKind.KEY,
        rawCode = KeyEvent.KEYCODE_BUTTON_9,
        rawLabel = "BUTTON_9 (196)",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_BUTTON_SELECT,
      ),
      KeyMappingRule(
        id = "preset_start",
        label = "Start / Pause",
        rawKind = RawInputKind.KEY,
        rawCode = KeyEvent.KEYCODE_BUTTON_10,
        rawLabel = "BUTTON_10 (197)",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_BUTTON_START,
      ),
      KeyMappingRule(
        id = "preset_hat_left",
        label = "D-Pad Left (Hat X-)",
        rawKind = RawInputKind.AXIS_NEG,
        rawCode = MotionEvent.AXIS_HAT_X,
        rawLabel = "AXIS_HAT_X -",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_DPAD_LEFT,
      ),
      KeyMappingRule(
        id = "preset_hat_right",
        label = "D-Pad Right (Hat X+)",
        rawKind = RawInputKind.AXIS_POS,
        rawCode = MotionEvent.AXIS_HAT_X,
        rawLabel = "AXIS_HAT_X +",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
      ),
      KeyMappingRule(
        id = "preset_hat_up",
        label = "D-Pad Up (Hat Y-)",
        rawKind = RawInputKind.AXIS_NEG,
        rawCode = MotionEvent.AXIS_HAT_Y,
        rawLabel = "AXIS_HAT_Y -",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_DPAD_UP,
      ),
      KeyMappingRule(
        id = "preset_hat_down",
        label = "D-Pad Down (Hat Y+)",
        rawKind = RawInputKind.AXIS_POS,
        rawCode = MotionEvent.AXIS_HAT_Y,
        rawLabel = "AXIS_HAT_Y +",
        targetType = MappingTargetType.KEYCODE,
        targetKeyCode = KeyEvent.KEYCODE_DPAD_DOWN,
      ),
    )
  }
}
