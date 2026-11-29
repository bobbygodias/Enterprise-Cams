package org.enterprisecams.app.cloud

import java.io.Closeable
import java.net.InetSocketAddress
import java.net.Socket
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/** TLS transport for the actual manufacturer relay, not an HTTP media URL.
 * The default trust manager and hostname verifier must both accept the peer.
 * A failed certificate check terminates the connection. */
internal class CloseliRelayConnection private constructor(private val socket: SSLSocket) : Closeable {
    private val input = socket.inputStream.buffered()
    private val output = socket.outputStream.buffered()

    @Synchronized fun send(packet: ByteArray) = CloseliRelayWire.write(output, packet)
    fun receive(): CloseliRelayWire.Message = CloseliRelayWire.read(input)
    override fun close() = socket.close()

    companion object {
        fun open(relay: CloseliCloudClient.Relay): CloseliRelayConnection {
            require(relay.host.isNotBlank() && relay.port in 1..65535)
            val raw = Socket()
            var secure: SSLSocket? = null
            try {
                raw.connect(InetSocketAddress(relay.host, relay.port), 10_000)
                raw.soTimeout = 15_000
                val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
                val tls = factory.createSocket(raw, relay.host, relay.port, true) as SSLSocket
                secure = tls
                tls.soTimeout = 15_000
                tls.startHandshake()
                check(HttpsURLConnection.getDefaultHostnameVerifier().verify(relay.host, tls.session)) {
                    "Certificado do relay Closeli não corresponde ao servidor."
                }
                return CloseliRelayConnection(tls)
            } catch (e: Exception) {
                runCatching { secure?.close() }
                runCatching { raw.close() }
                throw e
            }
        }
    }
}
