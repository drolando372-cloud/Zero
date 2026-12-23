package com.example.core

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Log
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Transporte LAN real sobre el router Wi-Fi local:
 * - Descubrimiento automático vía Android NsdManager (`_zeroepoch._tcp.`) sin permisos de ubicación.
 * - Fallback por IP directa del anfitrión.
 * - Servidor TCP autoritativo en el puerto 47812 con mensajes JSON delimitados por salto de línea.
 */
class LanMultiplayerManager(
    context: Context,
    private val onRoomsChanged: (List<LanDiscoveredRoom>) -> Unit,
    private val onMessage: (senderId: String, type: String, payload: Map<String, Any?>) -> Unit,
    private val onClientDisconnected: (playerId: String) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onError: (String) -> Unit
) {
    companion object {
        private const val TAG = "LanMultiplayer"
        const val SERVICE_TYPE = "_zeroepoch._tcp."
        const val DEFAULT_PORT = 47812
    }

    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private var multicastLock: WifiManager.MulticastLock? = null

    private val executor = Executors.newCachedThreadPool()
    private val running = AtomicBoolean(false)

    // Host
    private var serverSocket: ServerSocket? = null
    private val clientWriters = ConcurrentHashMap<String, BufferedWriter>()
    private val clientSockets = ConcurrentHashMap<String, Socket>()

    // Client
    private var clientSocket: Socket? = null
    private var clientWriter: BufferedWriter? = null

    // NSD
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val discoveredMap = ConcurrentHashMap<String, LanDiscoveredRoom>()

    fun getLocalWifiIp(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                            return ip
                        }
                    }
                }
            }
            "127.0.0.1"
        } catch (_: Exception) {
            "127.0.0.1"
        }
    }

    fun startHost(roomLabel: String, port: Int = DEFAULT_PORT): Boolean {
        stopAll()
        return try {
            val ss = ServerSocket(port)
            serverSocket = ss
            running.set(true)
            acquireMulticastLock()
            registerNsdService(roomLabel, ss.localPort)
            onStatus("Sala activa en ${getLocalWifiIp()}:${ss.localPort}")
            executor.execute { acceptLoop(ss) }
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error iniciando host", e)
            onError("No se pudo abrir la sala Wi-Fi: ${e.message ?: "puerto ocupado"}")
            false
        }
    }

    private fun acceptLoop(ss: ServerSocket) {
        while (running.get() && !ss.isClosed) {
            try {
                val sock = ss.accept()
                sock.tcpNoDelay = true
                executor.execute { handleHostClientSocket(sock) }
            } catch (_: Exception) {
                if (running.get()) {
                    onError("Se interrumpió la escucha de conexiones.")
                }
                break
            }
        }
    }

    private fun handleHostClientSocket(sock: Socket) {
        var assignedId = ""
        try {
            val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
            while (running.get() && !sock.isClosed) {
                val line = reader.readLine() ?: break
                if (line.isBlank()) continue
                val map = runCatching { JsonCodec.parseObject(line) }.getOrNull() ?: continue
                val type = map["type"]?.toString() ?: continue
                val senderId = map["sender_id"]?.toString().orEmpty()
                if (type == "JOIN" && senderId.isNotBlank()) {
                    if (clientSockets.size >= 3 && !clientSockets.containsKey(senderId)) {
                        writeLine(writer, mapOf("type" to "ERROR", "message" to "La sala está llena (máx. 4 jugadores)."))
                        break
                    }
                    assignedId = senderId
                    clientSockets[senderId] = sock
                    clientWriters[senderId] = writer
                }
                onMessage(senderId.ifBlank { assignedId }, type, map)
            }
        } catch (_: Exception) {
            // desconexión normal o pérdida Wi-Fi
        } finally {
            if (assignedId.isNotBlank()) {
                clientSockets.remove(assignedId)
                clientWriters.remove(assignedId)
                onClientDisconnected(assignedId)
            }
            runCatching { sock.close() }
        }
    }

    fun connectToHost(hostIp: String, port: Int = DEFAULT_PORT, joinPayload: Map<String, Any?>) {
        stopAll()
        val cleanIp = hostIp.trim()
        if (cleanIp.isEmpty()) {
            onError("Ingresa una dirección IP válida.")
            return
        }
        onStatus("Conectando a $cleanIp:$port...")
        running.set(true)
        executor.execute {
            try {
                val sock = Socket(cleanIp, port)
                sock.tcpNoDelay = true
                clientSocket = sock
                val writer = BufferedWriter(OutputStreamWriter(sock.getOutputStream(), Charsets.UTF_8))
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                clientWriter = writer
                writeLine(writer, joinPayload)
                onStatus("Conectado a la sala $cleanIp")
                while (running.get() && !sock.isClosed) {
                    val line = reader.readLine() ?: break
                    if (line.isBlank()) continue
                    val map = runCatching { JsonCodec.parseObject(line) }.getOrNull() ?: continue
                    val type = map["type"]?.toString() ?: continue
                    val senderId = map["sender_id"]?.toString().orEmpty()
                    onMessage(senderId, type, map)
                }
            } catch (e: Exception) {
                if (running.get()) {
                    Log.e(TAG, "Error conectando al host", e)
                    onError("No se pudo conectar a $cleanIp:$port. Verifica que estén en el mismo Wi-Fi.")
                }
            } finally {
                val wasRunning = running.getAndSet(false)
                runCatching { clientSocket?.close() }
                clientSocket = null
                clientWriter = null
                if (wasRunning) {
                    onClientDisconnected("HOST")
                }
            }
        }
    }

    fun broadcastFromHost(payload: Map<String, Any?>) {
        if (clientWriters.isEmpty()) return
        val json = JsonCodec.encodeCompact(payload)
        executor.execute {
            clientWriters.entries.forEach { (id, writer) ->
                try {
                    synchronized(writer) {
                        writer.write(json)
                        writer.newLine()
                        writer.flush()
                    }
                } catch (_: Exception) {
                    clientWriters.remove(id)
                    clientSockets.remove(id)?.let { runCatching { it.close() } }
                    onClientDisconnected(id)
                }
            }
        }
    }

    fun sendToHost(payload: Map<String, Any?>) {
        val writer = clientWriter ?: return
        val json = JsonCodec.encodeCompact(payload)
        executor.execute {
            try {
                synchronized(writer) {
                    writer.write(json)
                    writer.newLine()
                    writer.flush()
                }
            } catch (_: Exception) {
                onError("Se perdió la conexión con el anfitrión.")
            }
        }
    }

    private fun writeLine(writer: BufferedWriter, payload: Map<String, Any?>) {
        val json = JsonCodec.encodeCompact(payload)
        synchronized(writer) {
            writer.write(json)
            writer.newLine()
            writer.flush()
        }
    }

    fun startDiscovery() {
        stopDiscovery()
        discoveredMap.clear()
        onRoomsChanged(emptyList())
        acquireMulticastLock()
        val mgr = nsdManager ?: return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                onStatus("Buscando partidas en tu Wi-Fi...")
            }

            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType != SERVICE_TYPE && !service.serviceType.startsWith("_zeroepoch")) return
                runCatching {
                    mgr.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(info: NsdServiceInfo) {
                            val ip = info.host?.hostAddress ?: return
                            val port = info.port.takeIf { it > 0 } ?: DEFAULT_PORT
                            val key = "$ip:$port"
                            discoveredMap[key] = LanDiscoveredRoom(
                                serviceName = info.serviceName,
                                hostIp = ip,
                                port = port,
                                roomLabel = info.serviceName.replace("ZeroEpoch-", "Sala ")
                            )
                            onRoomsChanged(discoveredMap.values.toList())
                        }
                    })
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                discoveredMap.entries.removeIf { it.value.serviceName == service.serviceName }
                onRoomsChanged(discoveredMap.values.toList())
            }

            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                onStatus("Búsqueda automática no disponible. Usa la IP manual.")
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
        discoveryListener = listener
        runCatching {
            mgr.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure {
            onStatus("Usa la IP manual del anfitrión para unirte.")
        }
    }

    private fun registerNsdService(roomLabel: String, port: Int) {
        val mgr = nsdManager ?: return
        val info = NsdServiceInfo().apply {
            serviceName = "ZeroEpoch-$roomLabel"
            serviceType = SERVICE_TYPE
            this.port = port
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) {}
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        registrationListener = listener
        runCatching { mgr.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    fun stopDiscovery() {
        val mgr = nsdManager
        discoveryListener?.let { l ->
            runCatching { mgr?.stopServiceDiscovery(l) }
        }
        discoveryListener = null
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("zeroepoch_nsd")?.apply {
                    setReferenceCounted(false)
                }
            }
            multicastLock?.acquire()
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
    }

    fun stopAll() {
        running.set(false)
        stopDiscovery()
        registrationListener?.let { l ->
            runCatching { nsdManager?.unregisterService(l) }
        }
        registrationListener = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        clientSockets.values.forEach { runCatching { it.close() } }
        clientSockets.clear()
        clientWriters.clear()
        runCatching { clientSocket?.close() }
        clientSocket = null
        clientWriter = null
        releaseMulticastLock()
    }
}
