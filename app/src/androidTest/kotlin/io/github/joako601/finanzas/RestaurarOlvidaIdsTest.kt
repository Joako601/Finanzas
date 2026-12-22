package io.github.joako601.finanzas

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.joako601.finanzas.core.data.respaldo.ErrorRespaldo
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.tarjetas.AjusteInhabil
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Restaurar reemplaza las cuentas: los ids guardados en preferencias no deben sobrevivir. */
@RunWith(AndroidJUnit4::class)
class RestaurarOlvidaIdsTest {

    private val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as FinanzasApp
    private val contenedor = app.contenedor
    private val avisos = app.getSharedPreferences(ArchivosPreferencias.AVISOS, Context.MODE_PRIVATE)
    private val cuenta = CuentaId(5)
    private val banco = "com.banco.prueba"
    private val clave = "quincena del 15"

    @Before
    fun guardarIds() {
        contenedor.ultimaCuentaUsada.guardar(cuenta)
        contenedor.preferenciasLectura.guardar(banco, cuenta)
        contenedor.preferenciasLectura.cambiarLectura(banco, leer = true)
        contenedor.ajustesInhabiles.elegir(cuenta, AjusteInhabil.entries.first())
        avisos.edit().putString("otro_ajuste", "se queda").commit()
    }

    @Test
    fun restaurar_olvida_los_ids_y_conserva_los_ajustes() = runBlocking {
        val sobre = contenedor.respaldo.crear(clave.toCharArray())

        contenedor.restaurarRespaldo(sobre, clave.toCharArray())

        assertNull(contenedor.ultimaCuentaUsada.actual.value)
        assertNull(contenedor.preferenciasLectura.de(banco))
        assertTrue(contenedor.ajustesInhabiles.ajustes.value.isEmpty())
        assertTrue(contenedor.preferenciasLectura.seLee(banco))
        assertEquals("se queda", avisos.getString("otro_ajuste", null))
    }

    @Test
    fun una_contrasena_equivocada_no_olvida_nada() {
        val sobre = runBlocking { contenedor.respaldo.crear(clave.toCharArray()) }

        assertThrows(ErrorRespaldo::class.java) {
            runBlocking { contenedor.restaurarRespaldo(sobre, "otra contraseña".toCharArray()) }
        }

        assertEquals(cuenta, contenedor.ultimaCuentaUsada.actual.value)
        assertEquals(cuenta, contenedor.preferenciasLectura.de(banco))
        assertEquals(1, contenedor.ajustesInhabiles.ajustes.value.size)
    }
}
