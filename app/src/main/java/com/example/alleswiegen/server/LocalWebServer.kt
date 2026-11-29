package com.example.alleswiegen.server

import android.content.Context
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class LocalWebServer {

    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO)
    private val activeClients = ConcurrentHashMap.newKeySet<Socket>()
    private var lastBroadcastJson: String? = null

    @Volatile
    var isRunning: Boolean = false
        private set

    private var currentVideoUri: Uri? = null
    private var currentAudioUri: Uri? = null
    private var appContext: Context? = null

    fun setBagelMedia(videoUri: Uri, audioUri: Uri, context: Context) {
        currentVideoUri = videoUri
        currentAudioUri = audioUri
    }

    fun clearBagelMedia() {
        currentVideoUri = null
        currentAudioUri = null
    }

    fun start(context: Context, port: Int = 8080, onClientConnected: (() -> Unit)? = null) {
        if (isRunning) return
        appContext = context.applicationContext

        val htmlContent = try {
            context.assets.open("index.html").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            e.printStackTrace()
            "<!DOCTYPE html><html><body><h1>index.html nicht gefunden</h1></body></html>"
        }

        isRunning = true
        serverJob = scope.launch {
            try {
                serverSocket = ServerSocket(port)
                println("LocalWebServer gestartet auf Port $port")

                while (isRunning) {
                    val socket = serverSocket?.accept() ?: break
                    scope.launch {
                        handleClient(socket, htmlContent, onClientConnected)
                    }
                }
            } catch (e: Exception) {
                if (isRunning) {
                    e.printStackTrace()
                }
            } finally {
                stop()
            }
        }
    }

    private fun handleClient(socket: Socket, htmlContent: String, onClientConnected: (() -> Unit)?) {
        try {
            val inputStream = socket.getInputStream()
            val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))

            val requestLine = reader.readLine() ?: run {
                socket.close()
                return
            }

            val headers = mutableMapOf<String, String>()
            var line: String?
            while (reader.readLine().also { line = it } != null && line!!.isNotBlank()) {
                val parts = line!!.split(":", limit = 2)
                if (parts.size == 2) {
                    headers[parts[0].trim().lowercase()] = parts[1].trim()
                }
            }

            if (requestLine.startsWith("GET /ws") && headers["upgrade"]?.lowercase() == "websocket") {
                // Handle WebSocket Handshake
                val webSocketKey = headers["sec-websocket-key"]
                if (webSocketKey != null) {
                    performWebSocketHandshake(socket.getOutputStream(), webSocketKey)
                    activeClients.add(socket)
                    println("WebSocket Client verbunden: ${socket.remoteSocketAddress}")

                    // Send latest state if available
                    lastBroadcastJson?.let { sendFrame(socket.getOutputStream(), it) }
                    onClientConnected?.invoke()

                    // Listen for WebSocket frames (read until close or error)
                    listenToWebSocket(socket)
                } else {
                    socket.close()
                }
            } else {
                // Serve HTTP GET index.html or 404
                val outputStream = socket.getOutputStream()
                if (requestLine.startsWith("GET / ") || requestLine.startsWith("GET /index.html") || requestLine == "GET /") {
                    val bytes = htmlContent.toByteArray(Charsets.UTF_8)
                    val response = "HTTP/1.1 200 OK\r\n" +
                            "Content-Type: text/html; charset=utf-8\r\n" +
                            "Content-Length: ${bytes.size}\r\n" +
                            "Connection: close\r\n\r\n"
                    outputStream.write(response.toByteArray(Charsets.UTF_8))
                    outputStream.write(bytes)
                    outputStream.flush()
                } else if (requestLine.startsWith("GET /bagel-video") && currentVideoUri != null) {
                    serveMedia(outputStream, currentVideoUri!!, headers, "video/mp4")
                } else if (requestLine.startsWith("GET /bagel-audio") && currentAudioUri != null) {
                    serveMedia(outputStream, currentAudioUri!!, headers, "audio/mpeg")
                } else {
                    val notFound = "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                    outputStream.write(notFound.toByteArray(Charsets.UTF_8))
                    outputStream.flush()
                }
                socket.close()
            }
        } catch (e: Exception) {
            activeClients.remove(socket)
            try { socket.close() } catch (_: Exception) {}
        }
    }

    private fun serveMedia(outputStream: OutputStream, uri: Uri, headers: Map<String, String>, fallbackMimeType: String) {
        val context = appContext ?: return
        var fd: android.content.res.AssetFileDescriptor? = null
        var inputStream: java.io.InputStream? = null
        try {
            fd = context.contentResolver.openAssetFileDescriptor(uri, "r") ?: return
            val length = if (fd.declaredLength > 0) fd.declaredLength else fd.length
            
            val mimeType = context.contentResolver.getType(uri) ?: fallbackMimeType
            
            val rangeHeader = headers["range"]
            if (rangeHeader != null && rangeHeader.startsWith("bytes=") && length > 0) {
                val rangeStr = rangeHeader.substring(6)
                val parts = rangeStr.split("-")
                val start = parts[0].toLongOrNull() ?: 0L
                val end = if (parts.size > 1 && parts[1].isNotEmpty()) parts[1].toLongOrNull() ?: (length - 1) else (length - 1)
                
                val contentLength = end - start + 1
                val header = "HTTP/1.1 206 Partial Content\r\n" +
                        "Content-Type: $mimeType\r\n" +
                        "Content-Length: $contentLength\r\n" +
                        "Content-Range: bytes $start-$end/$length\r\n" +
                        "Accept-Ranges: bytes\r\n" +
                        "Connection: close\r\n\r\n"
                outputStream.write(header.toByteArray(Charsets.UTF_8))
                
                inputStream = fd.createInputStream()
                var skipped = 0L
                val skipBuffer = ByteArray(65536)
                while (skipped < start) {
                    val toSkip = minOf(start - skipped, skipBuffer.size.toLong()).toInt()
                    val bytesRead = inputStream.read(skipBuffer, 0, toSkip)
                    if (bytesRead == -1) break
                    skipped += bytesRead
                }
                
                val buffer = ByteArray(65536)
                var bytesRemaining = contentLength
                while (bytesRemaining > 0) {
                    val toRead = minOf(buffer.size.toLong(), bytesRemaining).toInt()
                    val bytesRead = inputStream.read(buffer, 0, toRead)
                    if (bytesRead == -1) break
                    outputStream.write(buffer, 0, bytesRead)
                    bytesRemaining -= bytesRead
                }
            } else {
                val header = "HTTP/1.1 200 OK\r\n" +
                        (if (length > 0) "Content-Length: $length\r\n" else "") +
                        "Content-Type: $mimeType\r\n" +
                        "Accept-Ranges: bytes\r\n" +
                        "Connection: close\r\n\r\n"
                outputStream.write(header.toByteArray(Charsets.UTF_8))
                
                inputStream = fd.createInputStream()
                val buffer = ByteArray(65536)
                var bytesRead: Int
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    outputStream.write(buffer, 0, bytesRead)
                }
            }
            outputStream.flush()
        } catch (e: Exception) {
            // Ignoriere typische Broken Pipe Exceptions (Browser hat Stream abgebrochen)
        } finally {
            try { inputStream?.close() } catch (e: Exception) {}
            try { fd?.close() } catch (e: Exception) {}
        }
    }

    private fun performWebSocketHandshake(outputStream: OutputStream, clientKey: String) {
        val magicKey = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11"
        val acceptKey = Base64.encodeToString(
            MessageDigest.getInstance("SHA-1").digest((clientKey + magicKey).toByteArray(Charsets.UTF_8)),
            Base64.NO_WRAP
        )
        val response = "HTTP/1.1 101 Switching Protocols\r\n" +
                "Upgrade: websocket\r\n" +
                "Connection: Upgrade\r\n" +
                "Sec-WebSocket-Accept: $acceptKey\r\n\r\n"
        outputStream.write(response.toByteArray(Charsets.UTF_8))
        outputStream.flush()
    }

    private fun listenToWebSocket(socket: Socket) {
        try {
            val input = socket.getInputStream()
            while (isRunning && !socket.isClosed) {
                val b1 = input.read()
                if (b1 == -1) break
                val opcode = b1 and 0x0F

                val b2 = input.read()
                if (b2 == -1) break
                val isMasked = (b2 and 0x80) != 0
                var payloadLen = (b2 and 0x7F).toLong()

                if (payloadLen == 126L) {
                    val b3 = input.read()
                    val b4 = input.read()
                    if (b3 == -1 || b4 == -1) break
                    payloadLen = ((b3 and 0xFF) shl 8 or (b4 and 0xFF)).toLong()
                } else if (payloadLen == 127L) {
                    var len: Long = 0
                    for (i in 0 until 8) {
                        val b = input.read()
                        if (b == -1) break
                        len = (len shl 8) or (b and 0xFF).toLong()
                    }
                    payloadLen = len
                }

                val maskingKey = ByteArray(4)
                if (isMasked) {
                    if (input.read(maskingKey) != 4) break
                }

                // Read payload bytes
                val payload = ByteArray(payloadLen.toInt())
                var bytesRead = 0
                while (bytesRead < payloadLen) {
                    val r = input.read(payload, bytesRead, payloadLen.toInt() - bytesRead)
                    if (r == -1) break
                    bytesRead += r
                }

                if (opcode == 0x8) { // Close frame
                    break
                }
            }
        } catch (_: Exception) {
        } finally {
            activeClients.remove(socket)
            try { socket.close() } catch (_: Exception) {}
        }
    }

    fun broadcastJson(json: String) {
        lastBroadcastJson = json
        val frame = encodeWebSocketTextFrame(json)
        val iterator = activeClients.iterator()
        while (iterator.hasNext()) {
            val client = iterator.next()
            try {
                if (client.isClosed || !client.isConnected) {
                    iterator.remove()
                    continue
                }
                sendFrame(client.getOutputStream(), frame)
            } catch (e: Exception) {
                iterator.remove()
                try { client.close() } catch (_: Exception) {}
            }
        }
    }

    private fun sendFrame(outputStream: OutputStream, frame: ByteArray) {
        synchronized(outputStream) {
            outputStream.write(frame)
            outputStream.flush()
        }
    }

    private fun sendFrame(outputStream: OutputStream, message: String) {
        val frame = encodeWebSocketTextFrame(message)
        sendFrame(outputStream, frame)
    }

    private fun encodeWebSocketTextFrame(text: String): ByteArray {
        val payload = text.toByteArray(Charsets.UTF_8)
        val length = payload.size
        val out = ByteArrayOutputStream()
        out.write(0x81) // FIN=1, Opcode=1 (Text)
        when {
            length <= 125 -> {
                out.write(length)
            }
            length <= 65535 -> {
                out.write(126)
                out.write((length shr 8) and 0xFF)
                out.write(length and 0xFF)
            }
            else -> {
                out.write(127)
                for (i in 7 downTo 0) {
                    out.write(((length.toLong() shr (i * 8)) and 0xFF).toInt())
                }
            }
        }
        out.write(payload)
        return out.toByteArray()
    }

    fun stop() {
        isRunning = false
        for (client in activeClients) {
            try { client.close() } catch (_: Exception) {}
        }
        activeClients.clear()
        try {
            serverSocket?.close()
        } catch (_: Exception) {}
        serverSocket = null
        serverJob?.cancel()
        serverJob = null
    }
}
