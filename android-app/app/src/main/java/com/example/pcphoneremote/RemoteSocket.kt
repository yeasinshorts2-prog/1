package com.example.pcphoneremote

import android.util.Log
import okhttp3.*
import okio.ByteString
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class RemoteSocket(private val host: String, private val token: String) {
    private val client = OkHttpClient.Builder().readTimeout(0, TimeUnit.MILLISECONDS).build()
    private var ws: WebSocket? = null

    fun connect() {
        val request = Request.Builder().url("ws://$host:8765").build()
        ws = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(JSONObject().put("type", "hello").put("token", token).toString())
            }
            override fun onMessage(webSocket: WebSocket, text: String) {
                try { RemoteAccessibilityService.handleRemoteMessage(JSONObject(text)) }
                catch (e: Exception) { Log.e("RemoteSocket", "Bad command", e) }
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e("RemoteSocket", "Connection failed", t)
            }
        })
    }

    fun sendFrame(bytes: ByteArray) { ws?.send(ByteString.of(*bytes)) }
    fun close() { ws?.close(1000, "Stopped"); client.dispatcher.executorService.shutdown() }
}
