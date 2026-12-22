package io.github.joako601.finanzas.nube.mercado

import io.github.joako601.finanzas.nube.catalogo.ProductoFinanciero
import io.github.joako601.finanzas.nube.catalogo.RepositorioCatalogo
import io.github.joako601.finanzas.nube.catalogo.ResultadoCatalogo
import io.github.joako601.finanzas.nube.divisas.RepositorioDivisas
import io.github.joako601.finanzas.nube.divisas.ResultadoDivisasActuales
import io.github.joako601.finanzas.nube.divisas.TipoCambio
import io.github.joako601.finanzas.nube.red.ClienteHttpBackend
import io.github.joako601.finanzas.nube.red.RespuestaHttp
import io.github.joako601.finanzas.nube.red.decodificarONulo
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import java.time.LocalDate

/**
 * Una actualización del servidor. Cada parte es `null` si esa llamada falló: el repositorio
 * conserva la parte anterior en lugar de borrarla.
 */
internal data class ParteMercado(
    val cotizaciones: List<TipoCambio>?,
    val indicadores: List<IndicadorEconomico>?,
    val productos: List<ProductoFinanciero>?,
    val diasInhabiles: List<String>?,
) {
    val vacia: Boolean get() = cotizaciones == null && indicadores == null && productos == null && diasInhabiles == null
}

internal sealed interface ResultadoFuente {
    data class Exito(val parte: ParteMercado) : ResultadoFuente
    data object SinConexion : ResultadoFuente
    data object SesionExpirada : ResultadoFuente
    data object ErrorServidor : ResultadoFuente
}

internal fun interface FuenteMercado {
    suspend fun obtener(): ResultadoFuente
}

/**
 * Arma los datos de Mercado con los endpoints que ya existen (sin endpoint agregado ni `ETag`
 * por ahora): divisas, indicadores, catálogo y días inhábiles de este año y el siguiente
 * (una fecha límite de diciembre puede caer en enero). Las llamadas van en paralelo.
 */
internal class FuenteMercadoRemota(
    private val cliente: ClienteHttpBackend,
    private val divisas: RepositorioDivisas,
    private val catalogo: RepositorioCatalogo,
    private val hoy: () -> LocalDate = LocalDate::now,
) : FuenteMercado {

    override suspend fun obtener(): ResultadoFuente = coroutineScope {
        val anio = hoy().year
        val rDivisas = async { divisas.obtenerCotizacionesPrincipales() }
        val rCatalogo = async { catalogo.obtenerProductos() }
        val rIndicadores = async { cliente.get("/api/v1/indicadores/actual") }
        val rInhabiles = listOf(anio, anio + 1).map { async { cliente.get("/api/v1/calendario/inhabiles?anio=$it") } }

        val divisas = rDivisas.await()
        val catalogo = rCatalogo.await()
        val indicadores = rIndicadores.await()
        val inhabiles = rInhabiles.map { it.await() }
        val http = listOf(indicadores) + inhabiles

        if (divisas is ResultadoDivisasActuales.SesionExpirada || catalogo is ResultadoCatalogo.SesionExpirada ||
            http.any { it is RespuestaHttp.NoAutorizado }
        ) {
            return@coroutineScope ResultadoFuente.SesionExpirada
        }

        val parte = ParteMercado(
            cotizaciones = (divisas as? ResultadoDivisasActuales.Exito)?.cotizaciones,
            indicadores = (indicadores as? RespuestaHttp.Exito)?.let { decodificarONulo<List<IndicadorEconomico>>(it.cuerpo) },
            productos = (catalogo as? ResultadoCatalogo.Exito)?.productos,
            // Los dos años o nada: con uno solo faltarían inhábiles sin avisar.
            diasInhabiles = inhabiles.map { r ->
                (r as? RespuestaHttp.Exito)?.let { decodificarONulo<List<DiaInhabil>>(it.cuerpo)?.map(DiaInhabil::fecha) }
            }.takeIf { listas -> listas.all { it != null } }?.flatMap { it!! },
        )
        val sinConexion = divisas is ResultadoDivisasActuales.SinConexion || catalogo is ResultadoCatalogo.SinConexion ||
            http.any { it is RespuestaHttp.SinConexion }
        when {
            !parte.vacia -> ResultadoFuente.Exito(parte)
            sinConexion -> ResultadoFuente.SinConexion
            else -> ResultadoFuente.ErrorServidor
        }
    }

    /** Solo lo que la app usa de `/calendario/inhabiles`. */
    @Serializable
    private class DiaInhabil(val fecha: String)
}
