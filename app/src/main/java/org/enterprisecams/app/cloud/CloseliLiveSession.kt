package org.enterprisecams.app.cloud

import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.serialization.json.*
import kotlin.random.Random

/** Opens two authenticated channels only for a camera in the cloud inventory.
 * No local web server, manual URL, demo clip or camera credentials. */
internal class CloseliLiveSession(
    private val config: CloseliCloudClient.Config,
    private val account: CloseliCloudClient.Session,
    private val camera: CloseliCloudClient.Camera,
    private val discover: suspend () -> CloseliCloudClient.Relay,
) {
    private fun auth(control: Boolean): ByteArray = CloseliRelayWire.envelope(1, 2, CloseliRelayWire.encode {
        text(1, account.email); text(2, ""); text(3, account.installationId); text(4, account.installationId)
        text(5, if (control) "${System.currentTimeMillis()}_.raw" else "${System.currentTimeMillis()}_${camera.id}.raw")
        text(6, "ipcamcodec01"); number(7, if (control) 6 else 2); number(8, 1); text(9, "13.1")
        text(11, if (control) "websocket" else "720p")
        if (!control) text(12, camera.id)
        text(13, account.token); text(15, account.unifiedId); number(16, 4)
        if (!control) { number(18, 960); number(19, 540) }
        text(20, config.productKey)
        if (control) text(25, account.uid) else { text(21, config.productSecret); number(22, 0) }
        number(27, 0)
        if (!control) text(28, "tId=${account.installationId};nt=1;tt=1;nst=1;ver=13.1;did=${account.installationId}")
    })

    private fun command(type: Long, destination: String, json: String? = null, sequence: Long? = null): ByteArray =
        CloseliRelayWire.envelope(9, 10, CloseliRelayWire.encode {
            number(1, type); text(2, destination)
            if (json != null) text(5, json)
            if (sequence != null) number(10, sequence)
        })

    private fun serverRegistration(): ByteArray = CloseliRelayWire.envelope(11, 12, CloseliRelayWire.encode {
        number(1, 3); number(2, 1); text(3, "server"); text(4, account.installationId)
        text(5, buildJsonObject { put("serverType", 3); put("userId", config.relayRegistrationId) }.toString())
        text(6, account.unifiedId); number(7, 0)
    })

    private fun requestVideo(): ByteArray {
        val id = Random.nextLong(10000000, 100000000)
        val payload = buildJsonObject {
            put("msgSession", id); put("msgSequence", 0); put("msgCategory", "camera")
            put("msgTimeStamp", System.currentTimeMillis())
            put("msgContent", buildJsonObject {
                put("request", 1792); put("subRequest", 222); put("requestParams", buildJsonObject {})
            })
        }
        return command(33, camera.id, payload.toString(), id)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun frames(): Flow<ByteArray> = channelFlow {
        check(account.uid.isNotBlank() && account.unifiedId.isNotBlank()) { "Sessão Closeli sem identificação de vídeo." }
        check(config.relayRegistrationId.isNotBlank()) { "Configuração de relay não disponível." }
        val endpoint = discover()
        val control = CloseliRelayConnection.open(endpoint)
        try {
            control.send(auth(true))
            check(CloseliRelayWire.acknowledged(control.receive())) { "Nuvem recusou controle da câmera." }
            val data = CloseliRelayConnection.open(endpoint)
            try {
                data.send(auth(false))
                check(CloseliRelayWire.acknowledged(data.receive())) { "Nuvem recusou o vídeo." }
                data.send(serverRegistration())
                data.send(command(1, account.installationId))
                data.send(command(30, account.installationId, """{"live_count":true}"""))
                control.send(requestVideo())
                val reader = launch {
                    while (isActive) {
                        val msg = control.receive()
                        if (msg.number(1) == 5L) control.send(CloseliRelayWire.keepalive(true))
                    }
                }
                val ping = launch {
                    while (isActive) {
                        delay(10_000)
                        control.send(CloseliRelayWire.keepalive(false))
                        data.send(CloseliRelayWire.keepalive(false))
                    }
                }
                try {
                    var lastFrame = System.nanoTime()
                    while (isActive) {
                        val msg = data.receive()
                        if (msg.number(1) == 5L) data.send(CloseliRelayWire.keepalive(true))
                        CloseliRelayWire.jpeg(msg)?.let {
                            lastFrame = System.nanoTime()
                            trySend(it)
                        }
                        check(System.nanoTime() - lastFrame < 30_000_000_000L) { "Câmera não enviou imagens JPEG compatíveis." }
                    }
                } finally {
                    reader.cancel(); ping.cancel()
                    runCatching { control.close() }
                    runCatching { data.close() }
                }
            } finally { runCatching { data.close() } }
        } finally { runCatching { control.close() } }
    }.buffer(Channel.CONFLATED).flowOn(Dispatchers.IO)
}
