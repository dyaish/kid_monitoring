package com.kidmonitor.app.network

import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import java.net.URI
import java.nio.ByteBuffer
import java.util.Base64

class NetworkManager(
    private val serverUrl: String,
    private val isParent: Boolean
) {
    private var webSocketClient: RelayWebSocketClient? = null
    private var audioDataCallback: ((ByteArray) -> Unit)? = null
    private var connectionStatusCallback: ((Boolean, String) -> Unit)? = null
    private var pairingCode: String? = null

    fun setAudioDataCallback(callback: (ByteArray) -> Unit) {
        audioDataCallback = callback
    }

    fun setConnectionStatusCallback(callback: (Boolean, String) -> Unit) {
        connectionStatusCallback = callback
    }

    fun isConnected(): Boolean {
        return webSocketClient?.isOpen == true
    }

    suspend fun connectAsChild(roomCode: String) {
        pairingCode = roomCode
        val uri = URI(serverUrl)
        webSocketClient = RelayWebSocketClient(uri, roomCode, isParent = false)
        webSocketClient?.connectBlocking()
    }

    suspend fun connectAsParent(roomCode: String) {
        pairingCode = roomCode
        val uri = URI(serverUrl)
        webSocketClient = RelayWebSocketClient(uri, roomCode, isParent = true)
        webSocketClient?.connectBlocking()
    }

    fun sendAudioData(audioData: ByteArray) {
        try {
            // Encode audio data as Base64 for JSON transmission
            val base64Audio = Base64.getEncoder().encodeToString(audioData)
            val message = JSONObject().apply {
                put("type", "audio")
                put("room", pairingCode)
                put("data", base64Audio)
            }
            webSocketClient?.send(message.toString())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun disconnect() {
        try {
            val message = JSONObject().apply {
                put("type", "leave")
                put("room", pairingCode)
            }
            webSocketClient?.send(message.toString())
            webSocketClient?.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private inner class RelayWebSocketClient(
        serverUri: URI,
        private val roomCode: String,
        private val isParent: Boolean
    ) : WebSocketClient(serverUri) {

        override fun onOpen(handshakedata: ServerHandshake?) {
            println("Connected to relay server")

            // Register with the relay server
            val message = JSONObject().apply {
                put("type", "join")
                put("room", roomCode)
                put("role", if (isParent) "parent" else "child")
            }
            send(message.toString())

            connectionStatusCallback?.invoke(true, "Connected to server")
        }

        override fun onMessage(message: String?) {
            try {
                message?.let {
                    val json = JSONObject(it)
                    when (json.getString("type")) {
                        "audio" -> {
                            // Decode Base64 audio data
                            val base64Audio = json.getString("data")
                            val audioData = Base64.getDecoder().decode(base64Audio)
                            audioDataCallback?.invoke(audioData)
                        }
                        "joined" -> {
                            val role = json.getString("role")
                            connectionStatusCallback?.invoke(true, "$role joined the room")
                        }
                        "left" -> {
                            val role = json.getString("role")
                            connectionStatusCallback?.invoke(false, "$role left the room")
                        }
                        "error" -> {
                            val errorMsg = json.getString("message")
                            connectionStatusCallback?.invoke(false, "Error: $errorMsg")
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        override fun onMessage(bytes: ByteBuffer?) {
            // Binary messages not used in this version
        }

        override fun onClose(code: Int, reason: String?, remote: Boolean) {
            println("Disconnected from relay server: $reason")
            connectionStatusCallback?.invoke(false, "Disconnected: $reason")
        }

        override fun onError(ex: Exception?) {
            ex?.printStackTrace()
            connectionStatusCallback?.invoke(false, "Error: ${ex?.message}")
        }
    }

    companion object {
        // Default relay server URL - update this with your deployed server
        const val DEFAULT_RELAY_SERVER = "ws://your-server-url.com:3000"

        // For testing locally, use:
        // const val DEFAULT_RELAY_SERVER = "ws://10.0.2.2:3000"  // Android emulator
        // const val DEFAULT_RELAY_SERVER = "ws://192.168.1.XXX:3000"  // Local network
    }
}
