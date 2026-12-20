package com.example.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.example.model.DiscoveredTvHost
import com.example.model.PadButton
import com.example.model.PhoneConnectionState
import com.example.model.UdpProtocol
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Low-latency local Wi-Fi UDP client and mDNS/NSD TV host discovery manager.
 */
class PhoneUdpClient(private val context: Context) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var socket: DatagramSocket? = null
  private var receiveJob: Job? = null
  private var pingJob: Job? = null
  private var targetAddress: InetAddress? = null
  private var targetPort: Int = UdpProtocol.DEFAULT_PORT
  private var activePin: String = ""
  private var hostName: String = "Android TV"
  private var lastAxisSentMs: Long = 0L

  private var nsdManager: NsdManager? = null
  private var discoveryListener: NsdManager.DiscoveryListener? = null

  private val _connectionState =
    MutableStateFlow<PhoneConnectionState>(PhoneConnectionState.Disconnected)
  val connectionState: StateFlow<PhoneConnectionState> = _connectionState.asStateFlow()

  private val _discoveredHosts = MutableStateFlow<List<DiscoveredTvHost>>(emptyList())
  val discoveredHosts: StateFlow<List<DiscoveredTvHost>> = _discoveredHosts.asStateFlow()

  private val _isScanning = MutableStateFlow(false)
  val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

  fun startDiscovery() {
    if (_isScanning.value) return
    _discoveredHosts.value = emptyList()
    runCatching {
      val manager = context.getSystemService(Context.NSD_SERVICE) as NsdManager
      nsdManager = manager
      val listener = object : NsdManager.DiscoveryListener {
        override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
          _isScanning.value = false
        }

        override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
          _isScanning.value = false
        }

        override fun onDiscoveryStarted(serviceType: String) {
          _isScanning.value = true
        }

        override fun onDiscoveryStopped(serviceType: String) {
          _isScanning.value = false
        }

        override fun onServiceFound(serviceInfo: NsdServiceInfo) {
          if (serviceInfo.serviceType.contains("_padbridge", ignoreCase = true)) {
            @Suppress("DEPRECATION")
            manager.resolveService(
              serviceInfo,
              object : NsdManager.ResolveListener {
                override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}

                override fun onServiceResolved(info: NsdServiceInfo) {
                  @Suppress("DEPRECATION")
                  val hostIp = info.host?.hostAddress ?: return
                  val entry = DiscoveredTvHost(
                    serviceName = info.serviceName,
                    ip = hostIp,
                    port = info.port,
                  )
                  val list = _discoveredHosts.value.toMutableList()
                  list.removeAll { it.ip == entry.ip && it.port == entry.port }
                  list.add(entry)
                  _discoveredHosts.value = list
                }
              },
            )
          }
        }

        override fun onServiceLost(serviceInfo: NsdServiceInfo) {
          _discoveredHosts.value = _discoveredHosts.value.filterNot {
            it.serviceName == serviceInfo.serviceName
          }
        }
      }
      discoveryListener = listener
      manager.discoverServices(UdpProtocol.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
    }.onFailure {
      _isScanning.value = false
    }
  }

  fun stopDiscovery() {
    val listener = discoveryListener ?: return
    discoveryListener = null
    runCatching { nsdManager?.stopServiceDiscovery(listener) }
    _isScanning.value = false
  }

  fun connect(hostIp: String, port: Int, pin: String) {
    disconnect()
    val cleanIp = hostIp.trim()
    val cleanPin = pin.trim()
    if (cleanIp.isEmpty()) {
      _connectionState.value = PhoneConnectionState.Error("Enter the TV's local IP address.")
      return
    }
    if (cleanPin.length != 4) {
      _connectionState.value = PhoneConnectionState.Error("Enter the 4-digit pairing PIN.")
      return
    }

    _connectionState.value = PhoneConnectionState.Connecting(cleanIp, port)
    activePin = cleanPin
    targetPort = port

    receiveJob = scope.launch {
      try {
        val addr = InetAddress.getByName(cleanIp)
        targetAddress = addr
        val ds = DatagramSocket()
        socket = ds

        // Send pair request
        val deviceLabel = Build.MODEL.ifBlank { "Android Phone" }
        sendRaw(UdpProtocol.pairRequest(cleanPin, deviceLabel))

        // Start heartbeat ping loop for real latency measurement
        startPingLoop()

        val buffer = ByteArray(1024)
        while (isActive && !ds.isClosed) {
          val packet = DatagramPacket(buffer, buffer.size)
          ds.receive(packet)
          val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
          handleServerPacket(text, cleanIp, port)
        }
      } catch (e: Exception) {
        if (_connectionState.value !is PhoneConnectionState.Disconnected) {
          _connectionState.value =
            PhoneConnectionState.Error(e.message ?: "Unable to reach TV host")
        }
      }
    }
  }

  private fun handleServerPacket(text: String, hostIp: String, port: Int) {
    val json = runCatching { JSONObject(text) }.getOrNull() ?: return
    when (json.optString("t")) {
      "pair_ok" -> {
        hostName = json.optString("host", "Android TV")
        _connectionState.value = PhoneConnectionState.Connected(hostIp, port, hostName, pingMs = 1)
      }
      "pair_err" -> {
        val msg = json.optString("err", "Pairing rejected. Check PIN.")
        disconnect()
        _connectionState.value = PhoneConnectionState.Error(msg)
      }
      "pong" -> {
        val sentTs = json.optLong("ts", 0L)
        if (sentTs > 0L) {
          val rtt = (System.currentTimeMillis() - sentTs).coerceIn(0L, 999L).toInt()
          _connectionState.value =
            PhoneConnectionState.Connected(hostIp, port, hostName, pingMs = rtt)
        }
      }
    }
  }

  private fun startPingLoop() {
    pingJob?.cancel()
    pingJob = scope.launch {
      delay(300L)
      while (isActive && socket != null) {
        sendRaw(UdpProtocol.ping(System.currentTimeMillis(), activePin))
        delay(2000L)
      }
    }
  }

  fun sendButton(button: PadButton, pressed: Boolean) {
    val payload = UdpProtocol.button(button.wireKey, pressed, activePin)
    scope.launch { sendRaw(payload) }
  }

  fun sendAxis(x: Float, y: Float, forceSend: Boolean = false) {
    val now = System.currentTimeMillis()
    if (!forceSend && now - lastAxisSentMs < 18L) return
    lastAxisSentMs = now
    val payload = UdpProtocol.axis(x, y, activePin)
    scope.launch { sendRaw(payload) }
  }

  fun disconnect() {
    pingJob?.cancel()
    pingJob = null
    val pin = activePin
    val ds = socket
    val addr = targetAddress
    if (ds != null && addr != null && pin.isNotEmpty() && !ds.isClosed) {
      scope.launch {
        runCatching {
          val bytes = UdpProtocol.bye(pin).toByteArray(Charsets.UTF_8)
          ds.send(DatagramPacket(bytes, bytes.size, addr, targetPort))
        }
      }
    }
    receiveJob?.cancel()
    receiveJob = null
    runCatching { socket?.close() }
    socket = null
    targetAddress = null
    _connectionState.value = PhoneConnectionState.Disconnected
  }

  private fun sendRaw(payload: String) {
    val ds = socket ?: return
    val addr = targetAddress ?: return
    if (ds.isClosed) return
    val bytes = payload.toByteArray(Charsets.UTF_8)
    runCatching { ds.send(DatagramPacket(bytes, bytes.size, addr, targetPort)) }
  }
}
