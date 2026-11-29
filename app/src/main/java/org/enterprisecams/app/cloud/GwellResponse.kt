package org.enterprisecams.app.cloud

import kotlinx.serialization.json.*

internal class GwellSession(val accessId: String, val token: String) {
    override fun toString() = "GwellSession(redacted)"
}
internal data class GwellCamera(val id: String, val name: String) {
    override fun toString() = "GwellCamera(redacted)"
}

internal object GwellResponse {
    private fun data(response: JsonObject): JsonObject {
        val code = response["code"]?.jsonPrimitive?.contentOrNull
        require(code == null || code == "0") { "Operação recusada pelo fabricante." }
        return response["data"]?.jsonObject ?: error("Resposta Gwell sem dados.")
    }
    fun session(response: JsonObject): GwellSession {
        val data = data(response)
        val id = data["accessId"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val token = data["accessToken"]?.jsonPrimitive?.contentOrNull.orEmpty()
        require(id.toLongOrNull() != null && token.isNotBlank()) { "O fabricante não emitiu uma sessão válida." }
        return GwellSession(id, token)
    }
    fun cameras(response: JsonObject): List<GwellCamera> {
        val data = data(response)
        val entries = data["deviceList"]?.jsonArray ?: error("Inventário ausente na resposta.")
        val result = entries.map { entry ->
            val item = entry.jsonObject
            val id = item["devId"]?.jsonPrimitive?.contentOrNull.orEmpty()
            require(id.isNotBlank() && id.length <= 256) { "Identificador de câmera inválido." }
            val name = item["remarkName"]?.jsonPrimitive?.contentOrNull.orEmpty().take(256).ifBlank { "Câmera" }
            GwellCamera(id, name)
        }
        require(result.map { it.id }.distinct().size == result.size) { "Inventário contém IDs duplicados." }
        return result
    }
}
