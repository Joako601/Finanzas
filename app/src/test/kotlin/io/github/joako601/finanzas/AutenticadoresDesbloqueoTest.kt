package io.github.joako601.finanzas

import androidx.biometric.BiometricManager.Authenticators
import org.junit.Assert.assertEquals
import org.junit.Test

class AutenticadoresDesbloqueoTest {

    @Test
    fun desde_android_11_pide_huella_fuerte_o_pin() {
        assertEquals(
            Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL,
            MainActivity.autenticadoresDesbloqueo(30),
        )
    }

    @Test
    fun antes_de_android_11_no_usa_la_combinacion_que_el_sistema_rechaza() {
        // BIOMETRIC_STRONG | DEVICE_CREDENTIAL lanza IllegalArgumentException en API 28 y 29.
        for (sdk in listOf(26, 28, 29)) {
            assertEquals(
                Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL,
                MainActivity.autenticadoresDesbloqueo(sdk),
            )
        }
    }
}
