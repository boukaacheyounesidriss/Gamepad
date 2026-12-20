package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.example.bridge.BridgeEventBus
import com.example.model.ConnectedClientInfo
import com.example.model.PadButton
import com.example.model.UdpProtocol
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Lightweight offline UDP receiver hosted on Android TV.
 * Advertises itself on the local Wi-Fi network via mDNS/NSD (_padbridge._udp.).
 */
class TvUdpServer(private val context: Context) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var receiveJob: Job? = null
  private var socket: DatagramSocket? = null
  private var nsdManager: NsdManager? = null
  private var registrationListener: NsdManager.RegistrationListener? = null
  private val clientMap = ConcurrentHashMap<String, ConnectedClientInfo>()

  @Volatile
  private var currentPin: String = "0000"

  private val _isRunning = MutableStateFlow(false)
  val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

  private val _nsdRegistered = MutableStateFlow(false)
  val nsdRegistered: StateFlow<Boolean> = _nsdRegistered.asStateFlow()

  private val _port = MutableStateFlow(UdpProtocol.DEFAULT_PORT)
  val port: StateFlow<Int> = _port.asStateFlow()

  private val _clients = MutableStateFlow<List<ConnectedClientInfo>>(emptyList())
  val clients: StateFlow<List<ConnectedClientInfo>> = _clients.asStateFlow()

  private val _totalPackets = MutableStateFlow(0L)
  val totalPackets: StateFlow<Long> = _totalPackets.asStateFlow()

  private val _lastError = MutableStateFlow<String?>(null)
  val lastError: StateFlow<String?> = _lastError.asStateFlow()

  fun updatePin(pin: String) {
    currentPin = pin
    clientMap.clear()
    _clients.value = emptyList()
  }

  fun start(pin: String, listenPort: Int = UdpProtocol.DEFAULT_PORT) {
    if (_isRunning.value) return
    currentPin = pin
    _port.value = listenPort
    _lastError.value = null

    receiveJob = scope.launch {
      try {
        val ds = DatagramSocket(null).apply {
          reuseAddress = true
          bind(InetSocketAddress(listenPort))
        }
        socket = ds
        _isRunning.value = true
        registerNsd(listenPort)

        val buffer = ByteArray(1024)
        while (isActive && !ds.isClosed) {
          val packet = DatagramPacket(buffer, buffer.size)
          ds.receive(packet)
          val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
          handlePacket(ds, packet, text)
        }
      } catch (e: Exception) {
        if (_isRunning.value) {
          _lastError.value = e.message ?: "UDP socket stopped"
        }
      } finally {
        stopInternal()
      }
    }
  }

  fun stop() {
    receiveJob?.cancel()
    receiveJob = null
    stopInternal()
  }

  private fun stopInternal() {
    unregisterNsd()
    runCatching { socket?.close() }
    socket = null
    _isRunning.value = false
    _nsdRegistered.value = false
  }

  private fun handlePacket(ds: DatagramSocket, packet: DatagramPacket, text: String) {
    val json = runCatching { JSONObject(text) }.getOrNull() ?: return
    val type = json.optString("t")
    val senderIp = packet.address.hostAddress ?: "unknown"
    val senderPort = packet.port
    val addrKey = "$senderIp:$senderPort"
    val hostName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()

    when (type) {
      "pair" -> {
        val pin = json.optString("pin")
        val dev = json.optString("dev", "Phone Controller")
        if (pin == currentPin) {
          val info = ConnectedClientInfo(
            addressKey = addrKey,
            ip = senderIp,
            port = senderPort,
            deviceName = dev,
            lastSeenMs = System.currentTimeMillis(),
            packetCount = 1L,
          )
          clientMap[addrKey] = info
          _clients.value = clientMap.values.sortedByDescending { it.lastSeenMs }
          sendReply(ds, packet, UdpProtocol.pairResponse(ok = true, hostName = hostName))
          BridgeEventBus.recordEvent(
            source = "WIFI",
            rawDescription = "$dev ($senderIp)",
            mappedDescription = "Paired OK",
            pressed = true,
          )
        } else {
          sendReply(
            ds,
            packet,
            UdpProtocol.pairResponse(ok = false, hostName = hostName, error = "Invalid PIN"),
          )
        }
      }

      "ping" -> {
        val ts = json.optLong("ts", 0L)
        touchClient(addrKey, senderIp, senderPort)
        sendReply(ds, packet, UdpProtocol.pong(ts))
      }

      "btn" -> {
        if (json.optString("pin") != currentPin) return
        val wireKey = json.optString("k")
        val pressed = json.optInt("d", 0) == 1
        touchClient(addrKey, senderIp, senderPort)
        _totalPackets.value += 1L

        val padButton = PadButton.fromWireKey(wireKey)
        val mapped = padButton?.let { "KEYCODE_${it.name}" } ?: wireKey
        BridgeEventBus.setButtonActive(wireKey, pressed)
        BridgeEventBus.recordEvent(
          source = "WIFI",
          rawDescription = "PAD $wireKey ${if (pressed) "DOWN" else "UP"}",
          mappedDescription = mapped,
          pressed = pressed,
        )
        if (padButton != null) {
          BridgeEventBus.injectMappedKey(padButton.keyCode, pressed)
        }
      }

      "axis" -> {
        if (json.optString("pin") != currentPin) return
        val x = json.optDouble("x", 0.0).toFloat()
        val y = json.optDouble("y", 0.0).toFloat()
        touchClient(addrKey, senderIp, senderPort)
        _totalPackets.value += 1L
        BridgeEventBus.updateAnalog(x, y)
      }

      "bye" -> {
        clientMap.remove(addrKey)
        _clients.value = clientMap.values.sortedByDescending { it.lastSeenMs }
      }
    }
  }

  private fun touchClient(addrKey: String, ip: String, port: Int) {
    val existing = clientMap[addrKey]
    val updated = if (existing != null) {
      existing.copy(lastSeenMs = System.currentTimeMillis(), packetCount = existing.packetCount + 1L)
    } else {
      ConnectedClientInfo(
        addressKey = addrKey,
        ip = ip,
        port = port,
        deviceName = "Controller",
        lastSeenMs = System.currentTimeMillis(),
        packetCount = 1L,
      )
    }
    clientMap[addrKey] = updated
    _clients.value = clientMap.values.sortedByDescending { it.lastSeenMs }
  }

  private fun sendReply(ds: DatagramSocket, incoming: DatagramPacket, payload: String) {
    val bytes = payload.toByteArray(Charsets.UTF_8)
    val reply = DatagramPacket(bytes, bytes.size, incoming.address, incoming.port)
    runCatching { ds.send(reply) }
  }

  private fun registerNsd(listenPort: Int) {
    runCatching {
      val manager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
      nsdManager = manager
      val serviceInfo = NsdServiceInfo().apply {
        serviceName = "${UdpProtocol.NSD_SERVICE_PREFIX}-${Build.MODEL.take(10)}"
        serviceType = UdpProtocol.NSD_SERVICE_TYPE
        port = listenPort
      }
      val listener = object : NsdManager.RegistrationListener {
        override fun onServiceRegistered(info: NsdServiceInfo) {
          _nsdRegistered.value = true
        }

        override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
          _nsdRegistered.value = false
        }

        override fun onServiceUnregistered(info: NsdServiceInfo) {
          _nsdRegistered.value = false
        }

        override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {
          _nsdRegistered.value = false
        }
      }
      registrationListener = listener
      manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
    }
  }

  private fun unregisterNsd() {
    val listener = registrationListener ?: return
    registrationListener = null
    runCatching { nsdManager?.unregisterService(listener) }
  }
}
