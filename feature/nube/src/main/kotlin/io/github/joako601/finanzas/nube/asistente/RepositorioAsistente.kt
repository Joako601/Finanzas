package io.github.joako601.finanzas.nube.asistente

import io.github.joako601.finanzas.nube.red.ClienteHttpBackend
import io.github.joako601.finanzas.nube.red.JsonFormatoException
import io.github.joako601.finanzas.nube.red.JsonLector
import io.github.joako601.finanzas.nube.red.RUTA_ASISTENTE
import io.github.joako601.finanzas.nube.red.RespuestaHttp
import io.github.joako601.finanzas.nube.red.textoJson

internal sealed interface ResultadoAsistente {
    data class Exito(val respuesta: String) : ResultadoAsistente
    data object SinConexion : ResultadoAsistente
    data object SesionExpirada : ResultadoAsistente
    data object Limite : ResultadoAsistente
    data object NoDisponible : ResultadoAsistente
}

/** `POST /api/v1/asistente`: el backend le pasa el catálogo a Gemini; la llave nunca está en la app. */
internal class RepositorioAsistente(private val cliente: ClienteHttpBackend?) {

    suspend fun preguntar(pregunta: String): ResultadoAsistente {
        val texto = pregunta.trim().take(LARGO_MAXIMO)
        if (texto.isEmpty() || cliente == null) return ResultadoAsistente.NoDisponible
        return when (val r = cliente.post(RUTA_ASISTENTE, "{\"pregunta\":${textoJson(texto)}}")) {
            is RespuestaHttp.Exito -> try {
                JsonLector.analizarObjeto(r.cuerpo).textoObligatorio("respuesta")
                    .takeIf { it.isNotBlank() }
                    ?.let { ResultadoAsistente.Exito(it.trim()) }
                    ?: ResultadoAsistente.NoDisponible
            } catch (_: JsonFormatoException) {
                ResultadoAsistente.NoDisponible
            }
            RespuestaHttp.SinConexion -> ResultadoAsistente.SinConexion
            RespuestaHttp.NoAutorizado -> ResultadoAsistente.SesionExpirada
            is RespuestaHttp.ErrorServidor ->
                if (r.codigo == 429) ResultadoAsistente.Limite else ResultadoAsistente.NoDisponible
        }
    }

    companion object {
        const val LARGO_MAXIMO = 300
    }
}
