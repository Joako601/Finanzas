package io.github.joako601.finanzas.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.joako601.finanzas.ContenidoApp
import io.github.joako601.finanzas.ui.componentes.EstadoSplashKren
import io.github.joako601.finanzas.ui.perfil.PreferenciasPrivacidad
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** La app recuerda "Usar sin cuenta". El paquete "pruebas" nunca tiene una sesión iniciada. */
@RunWith(AndroidJUnit4::class)
class ArranqueSinCuentaTest {

    @get:Rule
    val regla = createComposeRule()

    private val privacidad = PreferenciasPrivacidad(InstrumentationRegistry.getInstrumentation().targetContext)

    @Before
    fun primeraVez() {
        privacidad.sinCuenta = false
        privacidad.bienvenidaVista = true
        EstadoSplashKren.terminado = true
        // El símbolo del login se mueve sin parar: con el reloj automático la prueba nunca queda quieta.
        regla.mainClock.autoAdvance = false
    }

    @After
    fun olvidar() {
        privacidad.sinCuenta = false
    }

    private fun hay(texto: String) = regla.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun esperar(texto: String) {
        repeat(200) {
            if (hay(texto)) return
            avanzar(50)
        }
        fail("no aparece «$texto»")
    }

    /** Mueve las animaciones y deja un respiro real para lo que llega de la base. */
    private fun avanzar(ms: Long) {
        regla.mainClock.advanceTimeBy(ms)
        Thread.sleep(25)
    }

    @Test
    fun despues_de_elegir_sin_cuenta_abre_directo_en_finanzas() {
        var arranque by mutableIntStateOf(0)
        regla.setContent { TemaFinanzas { key(arranque) { ContenidoApp() } } }

        esperar("Usar sin cuenta")
        regla.onNodeWithText("Usar sin cuenta", substring = true).performScrollTo()
        avanzar(1_000)
        regla.onNodeWithText("Usar sin cuenta", substring = true).performClick()
        esperar("Disponible real")

        // Como abrirla desde cero: nada de lo que recordaba la pantalla sobrevive.
        regla.runOnIdle { arranque++ }
        avanzar(1_000)
        esperar("Disponible real")
        assertFalse("volvió a pedir la cuenta", hay("Usar sin cuenta"))
    }
}
