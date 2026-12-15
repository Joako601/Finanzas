package io.github.joako601.finanzas.nube.catalogo

import io.github.joako601.finanzas.nube.red.ClienteHttpBackend
import io.github.joako601.finanzas.nube.red.RespuestaHttp
import io.github.joako601.finanzas.nube.red.decodificarONulo

/**
 * Implementación remota de [RepositorioCatalogo] que consume `GET /api/v1/productos`
 * del backend Spring Boot autenticado con Firebase ID Token.
 */
internal class RepositorioCatalogoRemoto(
    private val clienteHttp: ClienteHttpBackend,
) : RepositorioCatalogo {

    override suspend fun obtenerProductos(): ResultadoCatalogo = when (val respuesta = clienteHttp.get(RUTA_PRODUCTOS)) {
        is RespuestaHttp.Exito ->
            decodificarONulo<List<ProductoFinanciero>>(respuesta.cuerpo)?.let(ResultadoCatalogo::Exito)
                ?: ResultadoCatalogo.ErrorServidor

        RespuestaHttp.SinConexion -> ResultadoCatalogo.SinConexion
        RespuestaHttp.NoAutorizado -> ResultadoCatalogo.SesionExpirada
        is RespuestaHttp.ErrorServidor -> ResultadoCatalogo.ErrorServidor
    }

    private companion object {
        const val RUTA_PRODUCTOS = "/api/v1/productos"
    }
}
