package io.github.joako601.finanzas.nube.catalogo

import io.github.joako601.finanzas.nube.red.ClienteHttpBackend
import io.github.joako601.finanzas.nube.red.JsonFormatoException
import io.github.joako601.finanzas.nube.red.JsonLector
import io.github.joako601.finanzas.nube.red.RespuestaHttp

/** Resultado de un alta, edición o borrado en el catálogo. */
internal sealed interface ResultadoAdmin {
    data object Exito : ResultadoAdmin

    /** El servidor rechazó los datos (400) aunque pasaron la validación local. */
    data object Invalido : ResultadoAdmin

    /** La cuenta ya no tiene rol ADMIN (403). */
    data object SinPermiso : ResultadoAdmin

    /** El producto ya no existe o lo borró otro administrador (404). */
    data object NoExiste : ResultadoAdmin
    data object SinConexion : ResultadoAdmin
    data object SesionExpirada : ResultadoAdmin
    data object ErrorServidor : ResultadoAdmin
}

/**
 * Gestión del catálogo para administradores: `GET /api/v1/usuarios/me` para saber el rol y
 * `POST/PUT/DELETE /api/v1/admin/productos`. Sin backend configurado ([cliente] `null`)
 * nadie es administrador.
 */
internal class RepositorioAdminCatalogo(private val cliente: ClienteHttpBackend?) {

    /** `true` si el backend dice que la cuenta es ADMIN; `false` ante cualquier duda. */
    suspend fun esAdmin(): Boolean {
        val respuesta = cliente?.get(RUTA_PERFIL) as? RespuestaHttp.Exito ?: return false
        return try {
            JsonLector.analizarObjeto(respuesta.cuerpo).textoOpcional("rol").equals("ADMIN", ignoreCase = true)
        } catch (_: JsonFormatoException) {
            false
        }
    }

    suspend fun crear(borrador: BorradorProducto): ResultadoAdmin =
        mapear(cliente?.post(RUTA_ADMIN, borrador.aJson()))

    suspend fun actualizar(id: Long, borrador: BorradorProducto): ResultadoAdmin =
        mapear(cliente?.put("$RUTA_ADMIN/$id", borrador.aJson()))

    /** Marca o quita "verificado" sin tocar lo demás. */
    suspend fun cambiarVerificado(producto: ProductoFinanciero, verificado: Boolean): ResultadoAdmin =
        actualizar(producto.id, BorradorProducto.desde(producto).copy(verificado = verificado))

    /** Borrado lógico en el backend: deja de salir en el catálogo para todos. */
    suspend fun eliminar(id: Long): ResultadoAdmin = mapear(cliente?.delete("$RUTA_ADMIN/$id"))

    private fun mapear(respuesta: RespuestaHttp?): ResultadoAdmin = when (respuesta) {
        null -> ResultadoAdmin.ErrorServidor
        is RespuestaHttp.Exito -> ResultadoAdmin.Exito
        RespuestaHttp.NoAutorizado -> ResultadoAdmin.SesionExpirada
        RespuestaHttp.SinConexion -> ResultadoAdmin.SinConexion
        is RespuestaHttp.ErrorServidor -> when (respuesta.codigo) {
            400 -> ResultadoAdmin.Invalido
            403 -> ResultadoAdmin.SinPermiso
            404 -> ResultadoAdmin.NoExiste
            else -> ResultadoAdmin.ErrorServidor
        }
    }

    private companion object {
        const val RUTA_PERFIL = "/api/v1/usuarios/me"
        const val RUTA_ADMIN = "/api/v1/admin/productos"
    }
}
