package io.github.joako601.finanzas.nube.divisas

import io.github.joako601.finanzas.nube.mercado.MONEDAS_CONVERSOR
import io.github.joako601.finanzas.nube.red.ClienteHttpBackend
import io.github.joako601.finanzas.nube.red.RespuestaHttp
import io.github.joako601.finanzas.nube.red.decodificarONulo
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Cliente remoto de divisas que consume `/api/v1/divisas/actual` del backend Spring Boot.
 */
internal class RepositorioDivisasRemoto(
    private val clienteHttp: ClienteHttpBackend,
) : RepositorioDivisas {

    override suspend fun obtenerCotizacionesPrincipales(): ResultadoDivisasActuales = coroutineScope {
        val respuestas = MONEDAS_PRINCIPALES.map { base ->
            async {
                clienteHttp.get("/api/v1/divisas/actual?base=$base&destino=$MONEDA_DESTINO")
            }
        }.awaitAll()

        if (respuestas.any { it is RespuestaHttp.NoAutorizado }) {
            return@coroutineScope ResultadoDivisasActuales.SesionExpirada
        }

        val exitosas = respuestas.mapNotNull { respuesta ->
            if (respuesta is RespuestaHttp.Exito) decodificarONulo<TipoCambio>(respuesta.cuerpo) else null
        }

        when {
            exitosas.isNotEmpty() -> ResultadoDivisasActuales.Exito(exitosas)
            respuestas.any { it is RespuestaHttp.SinConexion } -> ResultadoDivisasActuales.SinConexion
            else -> ResultadoDivisasActuales.ErrorServidor
        }
    }

    private companion object {
        const val MONEDA_DESTINO = "MXN"
        // Las mismas que ofrece el conversor: si se agrega una allá, también se descarga.
        val MONEDAS_PRINCIPALES = MONEDAS_CONVERSOR - MONEDA_DESTINO
    }
}
