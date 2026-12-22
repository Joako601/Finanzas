package io.github.joako601.finanzas

import io.github.joako601.finanzas.nube.sesion.EstadoSesion
import io.github.joako601.finanzas.nube.sesion.RepositorioSesion
import io.github.joako601.finanzas.nube.sesion.RepositorioSesionFalso
import io.github.joako601.finanzas.nube.sesion.UsuarioSesion
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CierreDeSesionTest {

    private val autenticado = EstadoSesion.Autenticado(UsuarioSesion("uid", "correo@ejemplo.com"))
    private val falso = RepositorioSesionFalso(autenticado)

    private fun TestScope.cierre(repositorio: RepositorioSesion = falso) = CierreDeSesion(repositorio, repositorio.estado, backgroundScope)

    private fun prueba(bloque: suspend TestScope.() -> Unit) = runTest(UnconfinedTestDispatcher(), testBody = bloque)

    @Test
    fun solo_pregunta_si_hay_sesion() = prueba {
        val sinSesion = cierre(RepositorioSesionFalso())
        sinSesion.pedir()
        assertFalse(sinSesion.confirmar.value)

        val conSesion = cierre()
        conSesion.pedir()
        assertTrue(conSesion.confirmar.value)
        conSesion.cancelar()
        assertFalse(conSesion.confirmar.value)
        assertEquals(autenticado, falso.estado.value)
    }

    @Test
    fun si_la_sesion_se_cierra_por_fuera_quita_la_pregunta() = prueba {
        val cierre = cierre()
        cierre.pedir()
        falso.cerrarSesion()
        assertFalse(cierre.confirmar.value)
    }

    @Test
    fun dos_toques_cierran_una_vez_y_no_se_cancela_a_la_mitad() = prueba {
        val respuesta = CompletableDeferred<Unit>()
        val cierre = cierre(
            object : RepositorioSesion by falso {
                override suspend fun cerrarSesion() {
                    respuesta.await()
                    falso.cerrarSesion()
                }
            },
        )
        cierre.pedir()
        cierre.cerrar()
        cierre.cerrar()
        cierre.cancelar()
        assertTrue(cierre.cerrando.value)
        assertTrue(cierre.confirmar.value)

        respuesta.complete(Unit)
        assertEquals(1, falso.vecesCerrarSesion)
        assertEquals(EstadoSesion.SinSesion, falso.estado.value)
        assertFalse(cierre.cerrando.value)
        assertFalse(cierre.confirmar.value)
    }

    @Test
    fun si_falla_la_sesion_sigue_y_se_puede_reintentar() = prueba {
        var fallar = true
        val cierre = cierre(
            object : RepositorioSesion by falso {
                override suspend fun cerrarSesion() {
                    if (fallar) throw IllegalStateException("sin red")
                    falso.cerrarSesion()
                }
            },
        )
        cierre.pedir()
        cierre.cerrar()
        assertEquals(autenticado, falso.estado.value)
        assertFalse(cierre.cerrando.value)
        assertFalse(cierre.confirmar.value)

        fallar = false
        cierre.pedir()
        cierre.cerrar()
        assertEquals(EstadoSesion.SinSesion, falso.estado.value)
    }

    @Test
    fun sin_firebase_cerrar_no_hace_nada() = prueba {
        val cierre = CierreDeSesion(null, MutableStateFlow(EstadoSesion.SinSesion), backgroundScope)
        cierre.cerrar()
        assertFalse(cierre.cerrando.value)
    }
}
