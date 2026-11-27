package io.github.joako601.finanzas.nube.catalogo

import io.github.joako601.finanzas.nube.red.ClienteHttpBackend
import io.github.joako601.finanzas.nube.red.ResultadoTransporte
import io.github.joako601.finanzas.nube.red.TransporteHttp
import io.github.joako601.finanzas.nube.sesion.EstadoSesion
import io.github.joako601.finanzas.nube.sesion.RepositorioSesionFalso
import io.github.joako601.finanzas.nube.sesion.UsuarioSesion
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositorioAdminCatalogoTest {

    private class Llamada(val metodo: String, val url: String, val cuerpo: String?)

    private fun TestScope.repo(codigo: Int, cuerpo: String = "", llamadas: MutableList<Llamada> = mutableListOf()) =
        RepositorioAdminCatalogo(
            ClienteHttpBackend(
                baseUrl = "http://localhost:8090",
                repositorioSesion = RepositorioSesionFalso(
                    estadoInicial = EstadoSesion.Autenticado(UsuarioSesion("u1", "ana@ejemplo.com")),
                ),
                permitirHttpLocal = true,
                transporte = object : TransporteHttp {
                    override fun ejecutarGet(urlCompleta: String, tokenBearer: String) =
                        ejecutar("GET", urlCompleta, tokenBearer, null)

                    override fun ejecutar(metodo: String, urlCompleta: String, tokenBearer: String, cuerpoJson: String?) =
                        ResultadoTransporte.Respuesta(codigo, cuerpo).also { llamadas += Llamada(metodo, urlCompleta, cuerpoJson) }
                },
                despachadorIo = UnconfinedTestDispatcher(testScheduler),
            ),
        )

    private val borrador = BorradorProducto(
        nombre = "Azul", entidad = "BBVA", categoria = "Tarjeta de crédito", costo = "748",
        periodicidad = "Anual", detalle = "d", fuente = "f",
    )

    @Test
    fun rolAdminSoloSiElPerfilLoDice() = runTest {
        assertTrue(repo(200, """{"uid":"u1","rol":"ADMIN"}""").esAdmin())
        assertFalse(repo(200, """{"uid":"u1","rol":"USER"}""").esAdmin())
        assertFalse(repo(200, "no es json").esAdmin())
        assertFalse(repo(500).esAdmin())
        assertFalse(RepositorioAdminCatalogo(null).esAdmin())
    }

    @Test
    fun crearEditarYBorrarUsanLaRutaYElMetodo() = runTest {
        val llamadas = mutableListOf<Llamada>()
        val r = repo(201, llamadas = llamadas)
        assertEquals(ResultadoAdmin.Exito, r.crear(borrador))
        assertEquals(ResultadoAdmin.Exito, r.actualizar(7, borrador))
        assertEquals(ResultadoAdmin.Exito, r.eliminar(7))
        assertEquals(listOf("POST", "PUT", "DELETE"), llamadas.map { it.metodo })
        assertEquals(
            listOf("/api/v1/admin/productos", "/api/v1/admin/productos/7", "/api/v1/admin/productos/7"),
            llamadas.map { it.url.removePrefix("http://localhost:8090") },
        )
        assertEquals(borrador.aJson(), llamadas[0].cuerpo)
        assertEquals(null, llamadas[2].cuerpo)
    }

    @Test
    fun codigosDeError() = runTest {
        assertEquals(ResultadoAdmin.Invalido, repo(400).crear(borrador))
        assertEquals(ResultadoAdmin.SinPermiso, repo(403).crear(borrador))
        assertEquals(ResultadoAdmin.NoExiste, repo(404).eliminar(1))
        assertEquals(ResultadoAdmin.ErrorServidor, repo(500).eliminar(1))
        assertEquals(ResultadoAdmin.ErrorServidor, RepositorioAdminCatalogo(null).eliminar(1))
    }
}
