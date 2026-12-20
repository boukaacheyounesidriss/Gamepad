package com.example.model

import android.view.KeyEvent
import org.json.JSONObject

enum class AppMode {
  SELECTOR,
  TV_HOST,
  PHONE_CONTROLLER,
}

enum class TvTab {
  RECEIVER,
  MAPPER,
  TESTER,
  STREAM,
  SETUP,
}

enum class RawInputKind {
  KEY,
  AXIS_POS,
  AXIS_NEG,
}

enum class MappingTargetType {
  KEYCODE,
  TOUCH_POINT,
}

enum class PadButton(
  val wireKey: String,
  val label: String,
  val keyCode: Int,
) {
  DPAD_UP("UP", "D-Up", KeyEvent.KEYCODE_DPAD_UP),
  DPAD_DOWN("DOWN", "D-Down", KeyEvent.KEYCODE_DPAD_DOWN),
  DPAD_LEFT("LEFT", "D-Left", KeyEvent.KEYCODE_DPAD_LEFT),
  DPAD_RIGHT("RIGHT", "D-Right", KeyEvent.KEYCODE_DPAD_RIGHT),
  A("A", "A", KeyEvent.KEYCODE_BUTTON_A),
  B("B", "B", KeyEvent.KEYCODE_BUTTON_B),
  X("X", "X", KeyEvent.KEYCODE_BUTTON_X),
  Y("Y", "Y", KeyEvent.KEYCODE_BUTTON_Y),
  L1("L1", "L1", KeyEvent.KEYCODE_BUTTON_L1),
  R1("R1", "R1", KeyEvent.KEYCODE_BUTTON_R1),
  SELECT("SELECT", "Select", KeyEvent.KEYCODE_BUTTON_SELECT),
  START("START", "Start", KeyEvent.KEYCODE_BUTTON_START),
  ;

  companion object {
    fun fromWireKey(key: String): PadButton? = entries.firstOrNull { it.wireKey == key }
  }
}

data class KeyMappingRule(
  val id: String,
  val label: String,
  val rawKind: RawInputKind,
  val rawCode: Int,
  val rawLabel: String,
  val targetType: MappingTargetType = MappingTargetType.KEYCODE,
  val targetKeyCode: Int = KeyEvent.KEYCODE_BUTTON_A,
  val touchXFraction: Float = 0.5f,
  val touchYFraction: Float = 0.5f,
) {
  fun toJson(): JSONObject =
    JSONObject()
      .put("id", id)
      .put("label", label)
      .put("rawKind", rawKind.name)
      .put("rawCode", rawCode)
      .put("rawLabel", rawLabel)
      .put("targetType", targetType.name)
      .put("targetKeyCode", targetKeyCode)
      .put("touchX", touchXFraction.toDouble())
      .put("touchY", touchYFraction.toDouble())

  fun targetSummary(): String =
    when (targetType) {
      MappingTargetType.KEYCODE -> keyCodeFriendlyName(targetKeyCode)
      MappingTargetType.TOUCH_POINT -> {
        val px = (touchXFraction * 100f).toInt()
        val py = (touchYFraction * 100f).toInt()
        "TAP ($px%, $py%)"
      }
    }

  companion object {
    fun fromJson(obj: JSONObject): KeyMappingRule =
      KeyMappingRule(
        id = obj.getString("id"),
        label = obj.getString("label"),
        rawKind = runCatching { RawInputKind.valueOf(obj.getString("rawKind")) }
          .getOrDefault(RawInputKind.KEY),
        rawCode = obj.getInt("rawCode"),
        rawLabel = obj.optString("rawLabel", "Code ${obj.getInt("rawCode")}"),
        targetType = runCatching { MappingTargetType.valueOf(obj.getString("targetType")) }
          .getOrDefault(MappingTargetType.KEYCODE),
        targetKeyCode = obj.optInt("targetKeyCode", KeyEvent.KEYCODE_BUTTON_A),
        touchXFraction = obj.optDouble("touchX", 0.5).toFloat().coerceIn(0f, 1f),
        touchYFraction = obj.optDouble("touchY", 0.5).toFloat().coerceIn(0f, 1f),
      )
  }
}

data class UsbDeviceInfo(
  val deviceId: Int,
  val name: String,
  val vendorId: Int,
  val productId: Int,
  val sources: Int,
  val isGamepad: Boolean,
  val isJoystick: Boolean,
) {
  val vidPidHex: String
    get() = "%04X:%04X".format(vendorId and 0xFFFF, productId and 0xFFFF)
}

data class RawCaptureEvent(
  val rawKind: RawInputKind,
  val rawCode: Int,
  val rawLabel: String,
  val deviceName: String,
)

data class InputLogEntry(
  val id: Long,
  val timestampMs: Long,
  val source: String,
  val rawDescription: String,
  val mappedDescription: String,
  val pressed: Boolean,
  val axisValue: Float? = null,
)

data class DiscoveredTvHost(
  val serviceName: String,
  val ip: String,
  val port: Int,
)

data class ConnectedClientInfo(
  val addressKey: String,
  val ip: String,
  val port: Int,
  val deviceName: String,
  val lastSeenMs: Long,
  val packetCount: Long,
)

sealed interface PhoneConnectionState {
  data object Disconnected : PhoneConnectionState
  data class Connecting(val hostIp: String, val port: Int) : PhoneConnectionState
  data class Connected(val hostIp: String, val port: Int, val hostName: String, val pingMs: Int) :
    PhoneConnectionState
  data class Error(val message: String) : PhoneConnectionState
}

object TargetKeyOption {
  val all: List<Pair<Int, String>> = listOf(
    KeyEvent.KEYCODE_BUTTON_A to "KEYCODE_BUTTON_A",
    KeyEvent.KEYCODE_BUTTON_B to "KEYCODE_BUTTON_B",
    KeyEvent.KEYCODE_BUTTON_X to "KEYCODE_BUTTON_X",
    KeyEvent.KEYCODE_BUTTON_Y to "KEYCODE_BUTTON_Y",
    KeyEvent.KEYCODE_BUTTON_L1 to "KEYCODE_BUTTON_L1",
    KeyEvent.KEYCODE_BUTTON_R1 to "KEYCODE_BUTTON_R1",
    KeyEvent.KEYCODE_BUTTON_L2 to "KEYCODE_BUTTON_L2",
    KeyEvent.KEYCODE_BUTTON_R2 to "KEYCODE_BUTTON_R2",
    KeyEvent.KEYCODE_BUTTON_SELECT to "KEYCODE_BUTTON_SELECT",
    KeyEvent.KEYCODE_BUTTON_START to "KEYCODE_BUTTON_START",
    KeyEvent.KEYCODE_BUTTON_THUMBL to "KEYCODE_BUTTON_THUMBL",
    KeyEvent.KEYCODE_BUTTON_THUMBR to "KEYCODE_BUTTON_THUMBR",
    KeyEvent.KEYCODE_DPAD_UP to "KEYCODE_DPAD_UP",
    KeyEvent.KEYCODE_DPAD_DOWN to "KEYCODE_DPAD_DOWN",
    KeyEvent.KEYCODE_DPAD_LEFT to "KEYCODE_DPAD_LEFT",
    KeyEvent.KEYCODE_DPAD_RIGHT to "KEYCODE_DPAD_RIGHT",
    KeyEvent.KEYCODE_DPAD_CENTER to "KEYCODE_DPAD_CENTER",
    KeyEvent.KEYCODE_BACK to "KEYCODE_BACK",
    KeyEvent.KEYCODE_HOME to "KEYCODE_HOME",
  )
}

fun keyCodeFriendlyName(keyCode: Int): String =
  TargetKeyOption.all.firstOrNull { it.first == keyCode }?.second
    ?: KeyEvent.keyCodeToString(keyCode).ifBlank { "KEY_$keyCode" }

object UdpProtocol {
  const val DEFAULT_PORT = 8989
  const val NSD_SERVICE_TYPE = "_padbridge._udp."
  const val NSD_SERVICE_PREFIX = "PadBridgeTV"

  fun pairRequest(pin: String, deviceName: String): String =
    JSONObject()
      .put("t", "pair")
      .put("pin", pin)
      .put("dev", deviceName.take(24))
      .toString()

  fun pairResponse(ok: Boolean, hostName: String, error: String? = null): String =
    JSONObject()
      .put("t", if (ok) "pair_ok" else "pair_err")
      .put("host", hostName)
      .apply { if (error != null) put("err", error) }
      .toString()

  fun ping(timestampMs: Long, pin: String): String =
    JSONObject().put("t", "ping").put("ts", timestampMs).put("pin", pin).toString()

  fun pong(timestampMs: Long): String =
    JSONObject().put("t", "pong").put("ts", timestampMs).toString()

  fun button(wireKey: String, pressed: Boolean, pin: String): String =
    JSONObject()
      .put("t", "btn")
      .put("k", wireKey)
      .put("d", if (pressed) 1 else 0)
      .put("pin", pin)
      .toString()

  fun axis(x: Float, y: Float, pin: String): String =
    JSONObject()
      .put("t", "axis")
      .put("x", "%.3f".format(java.util.Locale.US, x.coerceIn(-1f, 1f)).toDouble())
      .put("y", "%.3f".format(java.util.Locale.US, y.coerceIn(-1f, 1f)).toDouble())
      .put("pin", pin)
      .toString()

  fun bye(pin: String): String =
    JSONObject().put("t", "bye").put("pin", pin).toString()

  fun buildQrPayload(ip: String, port: Int, pin: String): String =
    "padbridge://$ip:$port?p=$pin"

  data class ParsedQrPayload(val ip: String, val port: Int, val pin: String)

  fun parseQrPayload(raw: String): ParsedQrPayload? {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("padbridge://", ignoreCase = true)) return null
    val withoutScheme = trimmed.substringAfter("://")
    val hostPort = withoutScheme.substringBefore("?")
    val query = withoutScheme.substringAfter("?", "")
    val ip = hostPort.substringBefore(":").trim()
    if (ip.isEmpty()) return null
    val port = hostPort.substringAfter(":", DEFAULT_PORT.toString()).toIntOrNull() ?: DEFAULT_PORT
    val params =
      query.split("&").mapNotNull { pair ->
        val idx = pair.indexOf('=')
        if (idx <= 0) null else pair.substring(0, idx) to pair.substring(idx + 1)
      }.toMap()
    val pin = params["p"] ?: params["pin"] ?: ""
    return ParsedQrPayload(ip = ip, port = port, pin = pin)
  }
}
