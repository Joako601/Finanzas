package io.github.joako601.finanzas.nube.divisas

import io.github.joako601.finanzas.nube.red.ClienteHttpBackend
import io.github.joako601.finanzas.nube.red.ResultadoTransporte
import io.github.joako601.finanzas.nube.red.TransporteHttp
import io.github.joako601.finanzas.nube.sesion.EstadoSesion
import io.github.joako601.finanzas.nube.sesion.RepositorioSesionFalso
import io.github.joako601.finanzas.nube.sesion.UsuarioSesion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class DivisasTest {

    private val despachadorMain = StandardTestDispatcher()

    @Before
    fun configurar() {
        Dispatchers.setMain(despachadorMain)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun repositorio_remoto_obtiene_cotizaciones() = runTest(despachadorMain) {
        val sesion = RepositorioSesionFalso(
            estadoInicial = EstadoSesion.Autenticado(UsuarioSesion("u1", "ana@ejemplo.com")),
        )
        val transporte = TransporteHttp { url, _ ->
            when {
                url.contains("base=USD") -> ResultadoTransporte.Respuesta(
                    200,
                    """{"monedaBase":"USD","monedaDestino":"MXN","fecha":"2026-11-23","tasa":19.8520,"fuente":"Frankfurter (BCE)","desdeCache":false}""",
                )
                url.contains("base=EUR") -> ResultadoTransporte.Respuesta(
                    200,
                    """{"monedaBase":"EUR","monedaDestino":"MXN","fecha":"2026-11-23","tasa":21.4100,"fuente":"Frankfurter (BCE)","desdeCache":true}""",
                )
                url.contains("base=CAD") -> ResultadoTransporte.Respuesta(
                    200,
                    """{"monedaBase":"CAD","monedaDestino":"MXN","fecha":"2026-11-23","tasa":14.3200,"fuente":"Frankfurter (BCE)","desdeCache":false}""",
                )
                else -> ResultadoTransporte.Respuesta(404, "")
            }
        }
        val repo = RepositorioDivisasRemoto(
            ClienteHttpBackend(
                baseUrl = "http://localhost:8090",
                repositorioSesion = sesion,
                permitirHttpLocal = true,
                transporte = transporte,
                despachadorIo = despachadorMain,
            ),
        )

        val actuales = repo.obtenerCotizacionesPrincipales()
        assertTrue(actuales is ResultadoDivisasActuales.Exito)
        val lista = (actuales as ResultadoDivisasActuales.Exito).cotizaciones
        assertEquals(3, lista.size)
        assertEquals("USD", lista[0].monedaBase)
        assertEquals(BigDecimal("19.8520"), lista[0].tasa)
    }

    @Test
    fun repositorio_remoto_maneja_fallo_parcial_401_y_sin_conexion() = runTest(despachadorMain) {
        val sesion = RepositorioSesionFalso(
            estadoInicial = EstadoSesion.Autenticado(UsuarioSesion("u1", "ana@ejemplo.com")),
        )

        val repoParcial = RepositorioDivisasRemoto(
            ClienteHttpBackend(
                baseUrl = "http://localhost:8090",
                repositorioSesion = sesion,
                permitirHttpLocal = true,
                transporte = TransporteHttp { url, _ ->
                    if (url.contains("base=USD")) {
                        ResultadoTransporte.Respuesta(
                            200,
                            """{"monedaBase":"USD","monedaDestino":"MXN","fecha":"2026-11-23","tasa":19.85,"fuente":"Banxico","desdeCache":true}""",
                        )
                    } else {
                        ResultadoTransporte.Respuesta(503, "")
                    }
                },
                despachadorIo = despachadorMain,
            ),
        )
        val resParcial = repoParcial.obtenerCotizacionesPrincipales()
        assertTrue(resParcial is ResultadoDivisasActuales.Exito)
        assertEquals(1, (resParcial as ResultadoDivisasActuales.Exito).cotizaciones.size)

        val repo401 = RepositorioDivisasRemoto(
            ClienteHttpBackend(
                baseUrl = "http://localhost:8090",
                repositorioSesion = sesion,
                permitirHttpLocal = true,
                transporte = TransporteHttp { _, _ -> ResultadoTransporte.Respuesta(401, "") },
                despachadorIo = despachadorMain,
            ),
        )
        assertEquals(ResultadoDivisasActuales.SesionExpirada, repo401.obtenerCotizacionesPrincipales())

        val repoSinRed = RepositorioDivisasRemoto(
            ClienteHttpBackend(
                baseUrl = "http://localhost:8090",
                repositorioSesion = sesion,
                permitirHttpLocal = true,
                transporte = TransporteHttp { _, _ -> ResultadoTransporte.ErrorRed },
                despachadorIo = despachadorMain,
            ),
        )
        assertEquals(ResultadoDivisasActuales.SinConexion, repoSinRed.obtenerCotizacionesPrincipales())
    }
}
