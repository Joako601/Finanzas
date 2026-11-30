package io.github.joako601.finanzas.nube.asistente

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
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositorioAsistenteTest {

    private class Llamada(val metodo: String, val url: String, val cuerpo: String?)

    private fun TestScope.repo(
        resultado: ResultadoTransporte,
        llamadas: MutableList<Llamada> = mutableListOf(),
    ) = RepositorioAsistente(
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
                    resultado.also { llamadas += Llamada(metodo, urlCompleta, cuerpoJson) }
            },
            despachadorIo = UnconfinedTestDispatcher(testScheduler),
        ),
    )

    private fun respuesta(codigo: Int, cuerpo: String = "") = ResultadoTransporte.Respuesta(codigo, cuerpo)

    @Test
    fun mandaLaPreguntaEscapadaYLeeLaRespuesta() = runTest {
        val llamadas = mutableListOf<Llamada>()
        val r = repo(respuesta(200, """{"respuesta":"  Nu, $0 al año.  "}"""), llamadas)
            .preguntar("  ¿la \"más\" barata?\n ")

        assertEquals(ResultadoAsistente.Exito("Nu, $0 al año."), r)
        assertEquals("POST", llamadas.single().metodo)
        assertEquals("http://localhost:8090/api/v1/asistente", llamadas.single().url)
        assertEquals("""{"pregunta":"¿la \"más\" barata?"}""", llamadas.single().cuerpo)
    }

    @Test
    fun cadaCodigoTieneSuResultado() = runTest {
        assertEquals(ResultadoAsistente.Limite, repo(respuesta(429)).preguntar("hola"))
        assertEquals(ResultadoAsistente.NoDisponible, repo(respuesta(503)).preguntar("hola"))
        assertEquals(ResultadoAsistente.NoDisponible, repo(respuesta(200, "no es json")).preguntar("hola"))
        assertEquals(ResultadoAsistente.NoDisponible, repo(respuesta(200, """{"respuesta":" "}""")).preguntar("hola"))
        assertEquals(ResultadoAsistente.SinConexion, repo(ResultadoTransporte.ErrorRed).preguntar("hola"))
        assertEquals(ResultadoAsistente.SesionExpirada, repo(respuesta(401)).preguntar("hola"))
    }

    @Test
    fun sinBackendOPreguntaVaciaNoLlama() = runTest {
        val llamadas = mutableListOf<Llamada>()
        assertEquals(ResultadoAsistente.NoDisponible, repo(respuesta(200), llamadas).preguntar("   "))
        assertEquals(ResultadoAsistente.NoDisponible, RepositorioAsistente(null).preguntar("hola"))
        assertTrue(llamadas.isEmpty())
    }

    @Test
    fun recortaPreguntasLargas() = runTest {
        val llamadas = mutableListOf<Llamada>()
        repo(respuesta(200, """{"respuesta":"ok"}"""), llamadas).preguntar("a".repeat(400))
        assertEquals("""{"pregunta":"${"a".repeat(RepositorioAsistente.LARGO_MAXIMO)}"}""", llamadas.single().cuerpo)
    }
}
