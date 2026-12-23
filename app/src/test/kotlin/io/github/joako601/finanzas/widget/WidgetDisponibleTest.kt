package io.github.joako601.finanzas.widget

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.ui.MONTO_OCULTO
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetDisponibleTest {

    @Test
    fun oculto_tapa_el_monto_sin_leerlo() = runTest {
        assertEquals(MONTO_OCULTO, cifraDelWidget(oculto = true) { error("no debe leerse") })
    }

    @Test
    fun visible_muestra_el_disponible_y_sin_cuentas_no_inventa_un_cero() = runTest {
        assertEquals("$1,234.00", cifraDelWidget(oculto = false) { Dinero.pesos(1_234) })
        assertNull(cifraDelWidget(oculto = false) { null })
    }
}
