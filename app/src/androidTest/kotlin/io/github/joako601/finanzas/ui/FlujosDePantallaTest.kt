package io.github.joako601.finanzas.ui

import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.ui.navegacion.ContenedorPrincipal
import io.github.joako601.finanzas.ui.perfil.CuentaPerfil
import io.github.joako601.finanzas.widget.Accesos
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.ui.analisis.PantallaAnalisis
import io.github.joako601.finanzas.ui.componentes.DineroEnCamino
import io.github.joako601.finanzas.ui.componentes.FilaTocada
import io.github.joako601.finanzas.ui.componentes.LocalDineroEnCamino
import io.github.joako601.finanzas.ui.movimientos.PantallaMovimientos
import io.github.joako601.finanzas.ui.perfil.PreferenciasPrivacidad
import io.github.joako601.finanzas.ui.recurrentes.Frecuencia
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Inicio y Análisis completos con sus ViewModels y Room reales: que cada botón llegue a su ViewModel y que
 * lo guardado quede en la base. Corre en el paquete "pruebas", nunca sobre la app del autor.
 */
@RunWith(AndroidJUnit4::class)
class FlujosDePantallaTest {

    @get:Rule
    val regla = createComposeRule()

    private val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as FinanzasApp
    private val contenedor = app.contenedor

    /** Las pruebas comparten la base: sin esto, la tarjeta de una se cuela en la siguiente. */
    @Before
    fun empezarSinDatos() = runBlocking { contenedor.borrarDatosLocales() }

    private fun saldo(cuenta: Cuenta): Dinero = runBlocking { contenedor.repositorioLibro.saldoDe(cuenta.id) }

    private fun esperar(texto: String) = regla.waitUntil("aparece «$texto»", 5_000) {
        regla.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    private fun esperarQueSeVaya(texto: String) = regla.waitUntil("se va «$texto»", 5_000) {
        regla.onAllNodesWithText(texto, substring = true).fetchSemanticsNodes().isEmpty()
    }

    private fun boton(texto: String): SemanticsNodeInteraction = regla.onAllNodes(hasText(texto) and hasClickAction()).onFirst()

    private fun bajarHasta(texto: String) {
        regla.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(texto) and hasClickAction())
    }

    private fun escribir(etiqueta: String, valor: String) =
        regla.onNode(hasText(etiqueta) and hasSetTextAction()).performTextReplacement(valor)

    /** [lugar]: en una transferencia la misma cuenta sale en "Desde" (0) y en "Llega a" (1). */
    private fun elegirCuenta(nombre: String, lugar: Int = 0) {
        regla.onAllNodes(hasText(nombre, substring = true) and isSelectable())[lugar].performScrollTo().performClick()
    }

    private fun guardar() = boton("Guardar").performClick()

    @Test
    fun transferir_buscar_capturar_el_estado_y_pagar_la_tarjeta() {
        val (ahorro, bolsillo) = runBlocking {
            contenedor.servicioTarjetas.crearTarjeta("Plata", Dinero.pesos(10_000), 15, 5, Dinero.pesos(500), hoy())
            contenedor.servicioLibro.crearCuentaDeDinero("Ahorro", Dinero.pesos(1_000), hoy()) to
                contenedor.servicioLibro.crearCuentaDeDinero("Bolsillo", Dinero.pesos(50), hoy())
        }
        val tarjeta = runBlocking { contenedor.repositorioTarjetas.observarTarjetas().first().first { it.cuenta.nombre == "Plata" } }
        PreferenciasPrivacidad(app).bienvenidaVista = true
        regla.setContent { TemaFinanzas { PantallaMovimientos() } }
        esperar("Ahorro")

        // Transferir: primero más de lo que hay, luego una cantidad que sí alcanza.
        boton("Transferir").performClick()
        escribir("Monto", "1500")
        elegirCuenta("Ahorro")
        elegirCuenta("Bolsillo", lugar = 1)
        guardar()
        esperar("Solo tienes $1,000.00 disponibles")
        assertEquals(Dinero.pesos(1_000), saldo(ahorro))
        escribir("Monto", "300")
        escribir("Nota (opcional)", "cajero")
        guardar()
        esperarQueSeVaya("Llega a")
        assertEquals(Dinero.pesos(700), saldo(ahorro))
        assertEquals(Dinero.pesos(350), saldo(bolsillo))

        // Buscar por la nota.
        regla.onNode(hasContentDescription("Buscar movimientos")).performClick()
        escribir("Buscar en nota o categoría", "cajero")
        esperar("1 movimiento · ")
        boton("Cerrar búsqueda").performScrollTo().performClick()
        esperarQueSeVaya("Cerrar búsqueda")

        // Estado de cuenta, desde el detalle: su botón está ahí aunque la tarjeta salga compacta en Inicio.
        bajarHasta("Plata")
        boton("Plata").performClick()
        esperar("Editar")
        regla.onAllNodes(hasText("Estado de cuenta") and hasClickAction()).onLast().performScrollTo().performClick()
        esperar("Estado de cuenta de Plata")
        escribir("Pago para no generar intereses", "400")
        escribir("Pago mínimo", "100")
        guardar()
        esperarQueSeVaya("Estado de cuenta de Plata")
        val estado = runBlocking { contenedor.repositorioTarjetas.observarEstadosDeCuenta().first() }.single { it.tarjeta == tarjeta.id }
        assertEquals(Dinero.pesos(400), estado.pagoSinIntereses)
        assertEquals(Dinero.pesos(100), estado.pagoMinimo)

        // Pagar: no alcanza, cambiar de cuenta quita el aviso, y al final paga desde la primera.
        bajarHasta("Pagar")
        boton("Pagar").performClick()
        esperar("Pagar Plata")
        escribir("Monto", "800")
        elegirCuenta("Ahorro")
        guardar()
        esperar("Solo tienes $700.00 disponibles")
        elegirCuenta("Bolsillo")
        esperarQueSeVaya("Solo tienes")
        guardar()
        esperar("Solo tienes $350.00 disponibles")
        elegirCuenta("Ahorro")
        escribir("Monto", "200")
        guardar()
        esperarQueSeVaya("Pagar Plata")
        assertEquals(Dinero.pesos(500), saldo(ahorro))
        assertEquals(Dinero.pesos(350), saldo(bolsillo))
        assertEquals(-Dinero.pesos(300), saldo(tarjeta.cuenta))
        regla.onNode(hasContentDescription("Buscar movimientos")).assertIsDisplayed()
    }

    @Test
    fun el_pedido_del_widget_abre_la_captura_y_los_meses_se_ven_juntos() {
        runBlocking {
            contenedor.servicioTarjetas.crearTarjeta("Oro", Dinero.pesos(10_000), 15, 5, Dinero.CERO, hoy())
            val libro = contenedor.repositorioLibro
            val cuentas = libro.observarCuentas().first()
            val compra = Registro.gasto(hoy(), Dinero.pesos(1_200), cuentas.first { it.nombre == "Oro" }, cuentas.first { it.tipo == TipoCuenta.GASTO }, "Licuadora")
            libro.registrar(compra.copy(meses = 12))
        }
        PreferenciasPrivacidad(app).bienvenidaVista = true
        Accesos.pedido.value = Accesos.REGISTRAR
        regla.setContent { TemaFinanzas { ContenedorPrincipal(CuentaPerfil(correo = null, nombre = null, onEntrar = {}, onCerrarSesion = {})) } }

        // Una captura nueva ofrece "Agregar nota"; el campo aparece hasta tocarlo.
        esperar("Agregar nota")
        assertNull(Accesos.pedido.value)
        // Cerrar por la hoja y no con Atrás: con el teclado abierto, Atrás solo lo esconde.
        regla.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)).performSemanticsAction(SemanticsActions.Dismiss)
        esperarQueSeVaya("Agregar nota")

        bajarHasta("Meses sin intereses")
        // Queda en el borde de abajo, tapado por la barra de pestañas: se sube como lo haría un dedo.
        regla.onAllNodes(hasScrollToNodeAction()).onFirst().performTouchInput {
            swipe(center, center.copy(y = center.y - 200.dp.toPx()), durationMillis = 800)
        }
        boton("Meses sin intereses").performClick()
        esperar("Licuadora · 0 de 12 facturadas · termina en")
    }

    @Test
    fun desde_analisis_un_pago_fijo_se_registra_con_una_cuenta_recien_creada() {
        runBlocking {
            val libro = contenedor.repositorioLibro
            contenedor.servicioLibro.crearCuentaDeDinero("Cartera", Dinero.pesos(5_000), hoy())
            val categoria = libro.observarCuentas().first().first { it.tipo == TipoCuenta.GASTO }
            contenedor.servicioRecurrentes.crear("Gimnasio", ClaseRegistro.GASTO, Dinero.pesos(300), categoria, Frecuencia.MENSUAL.periodicidad, hoy(), hoy())
        }
        // Como si antes se hubiera tocado una fila en Inicio: la animación no debe salir de ahí.
        val camino = DineroEnCamino(Density(1f), haptica = null, quieto = true)
        camino.filaTocada = FilaTocada(Rect.Zero, Dinero.pesos(1), ClaseRegistro.GASTO)
        regla.setContent { TemaFinanzas { CompositionLocalProvider(LocalDineroEnCamino provides camino) { PantallaAnalisis() } } }

        val abrirLinea = app.getString(R.string.ver_proximos_30_dias)
        esperar(abrirLinea)
        boton(abrirLinea).performScrollTo().performClick()
        esperar("Gimnasio")
        regla.onAllNodes(hasText("Gimnasio", substring = true) and hasClickAction()).onFirst().performClick()
        esperar("+ Agregar cuenta")
        boton("+ Agregar cuenta").performScrollTo().performClick()
        esperar("Nueva cuenta")
        escribir("Nombre (por ejemplo, Nu débito)", "Sobre")
        escribir("Saldo actual", "900")
        boton("Crear").performClick()
        esperarQueSeVaya("Nueva cuenta")

        regla.onNode(hasText("Sobre", substring = true) and isSelectable()).assertIsSelected()
        boton("Registrar").performClick()
        esperarQueSeVaya("+ Agregar cuenta")
        val sobre = runBlocking { contenedor.repositorioLibro.observarCuentas().first() }.first { it.nombre == "Sobre" }
        assertEquals(Dinero.pesos(600), saldo(sobre))
        assertNull(camino.filaTocada)
    }

    @Test
    fun crear_una_persona_prestarle_y_que_me_pague() {
        val monedero = runBlocking { contenedor.servicioLibro.crearCuentaDeDinero("Monedero", Dinero.pesos(1_000), hoy()) }
        PreferenciasPrivacidad(app).bienvenidaVista = true
        regla.setContent { TemaFinanzas { PantallaMovimientos() } }
        esperar("Monedero")

        boton("Me deben / Debo").performClick()
        esperar("Nueva persona")
        escribir("Nombre (por ejemplo, Ana)", "Fulanita")
        boton("Crear").performClick()
        esperarQueSeVaya("Nueva persona")
        val persona = runBlocking { contenedor.repositorioLibro.observarCuentas().first() }.first { it.nombre == "Fulanita" }
        assertEquals(TipoCuenta.PERSONA, persona.tipo)
        assertEquals(Dinero.CERO, saldo(persona))

        // Prestarle: sale de mi cuenta y me lo debe.
        bajarHasta("Le di")
        boton("Le di").performClick()
        esperar("Le di a Fulanita")
        escribir("Monto", "300")
        elegirCuenta("Monedero")
        guardar()
        esperarQueSeVaya("Le di a Fulanita")
        assertEquals(Dinero.pesos(700), saldo(monedero))
        assertEquals(Dinero.pesos(300), saldo(persona))
        esperar("Te debe")

        // Me paga una parte: regresa a mi cuenta.
        bajarHasta("Me dio")
        boton("Me dio").performClick()
        esperar("Me dio Fulanita")
        escribir("Monto", "200")
        elegirCuenta("Monedero")
        guardar()
        esperarQueSeVaya("Me dio Fulanita")
        assertEquals(Dinero.pesos(900), saldo(monedero))
        assertEquals(Dinero.pesos(100), saldo(persona))
    }
}
