package io.github.joako601.finanzas.core.domain.aviso

import io.github.joako601.finanzas.core.domain.aviso.LectorAvisos.CANAL_MOVIMIENTOS_NU
import io.github.joako601.finanzas.core.domain.aviso.LectorAvisos.PAQUETE_NU
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Los textos de Nu son los avisos reales del corpus, con comercios y nombres cambiados. */
class LectorAvisosTest {

    private fun nu(texto: String?, titulo: String? = null, canal: String? = CANAL_MOVIMIENTOS_NU) =
        LectorAvisos.leer(PAQUETE_NU, canal, titulo, texto)

    private fun otro(titulo: String?, texto: String?) = LectorAvisos.leer("mx.banco.ejemplo", "avisos", titulo, texto)

    @Test
    fun nuCompraConComercioYFechaDelTexto() {
        assertEquals(
            AvisoBancario(
                ClaseRegistro.GASTO,
                Dinero.pesos(114),
                detalle = "TACOS EL GUERO 131",
                fecha = LocalDateTime(2026, 11, 25, 14, 17),
                verificado = true,
            ),
            nu(
                "Compraste en TACOS EL GUERO 131 con tu tarjeta de Cuenta Nu por \$114.00 el 25/11/2026 14:17.",
                titulo = "Compra aprobada por \$114.00",
            ),
        )
    }

    @Test
    fun nuCompraConCentavosYAsterisco() {
        val r = nu("Compraste en SERVICIO*NUBE UNO con tu tarjeta de Cuenta Nu por \$98.32 el 26/11/2026 16:47.")
        assertEquals(Dinero.pesos(98, 32), r?.monto)
        assertEquals("SERVICIO*NUBE UNO", r?.detalle)
    }

    @Test
    fun nuTransferenciaRecibidaConMiles() {
        assertEquals(
            AvisoBancario(ClaseRegistro.INGRESO, Dinero.pesos(2000, 60), verificado = true),
            nu("Recibiste \$2,000.60 en tu Cuenta Nu.", titulo = "¡Recibiste una transferencia!"),
        )
    }

    @Test
    fun nuTransferenciaEnviada() {
        assertEquals(
            AvisoBancario(ClaseRegistro.GASTO, Dinero.pesos(130), detalle = "pepe", verificado = true),
            nu("Enviaste \$130.00 a pepe.", titulo = "Transferencia exitosa"),
        )
    }

    @Test
    fun nuResumenDeGrupoSinTextoSeIgnora() {
        assertNull(nu(null))
    }

    @Test
    fun nuPromocionesYRecordatoriosSeIgnoran() {
        assertNull(
            nu(
                "Regístrate a Nuviembre para participar hasta por \$100,000 por tus compras de 6 Meses Sin Intereses o más.",
                canal = "NUBANK_NOTIFICATION_CHANNEL_PROMOTIONS",
            ),
        )
        assertNull(
            nu(
                "Acumula 2 pases por cada \$3,000 en compras a 6 MSI o más, solo por tiempo limitado.",
                canal = "NUBANK_NOTIFICATION_CHANNEL_MANDATORY",
            ),
        )
        assertNull(nu("La fecha límite de pago es el 10/12.", canal = "NUBANK_NOTIFICATION_CHANNEL_TRANSACTION_REMINDERS"))
    }

    @Test
    fun nuTextoDesconocidoEnElCanalDeMovimientosNoSeAdivina() {
        assertNull(nu("Tu compra por \$50.00 fue rechazada."))
    }

    @Test
    fun otroBancoCompraSinVerificar() {
        assertEquals(
            AvisoBancario(ClaseRegistro.GASTO, Dinero.pesos(250, 50), verificado = false),
            otro("Compra con tu tarjeta", "Se realizó un cargo por \$250.50 en OXXO"),
        )
    }

    @Test
    fun otroBancoDeposito() {
        assertEquals(
            AvisoBancario(ClaseRegistro.INGRESO, Dinero.pesos(12500), verificado = false),
            otro("Depósito recibido", "Te depositaron \$12,500.00 en tu cuenta"),
        )
    }

    @Test
    fun otroBancoDescartaPromocionesRechazosYCodigos() {
        assertNull(otro("¡Gana!", "Recibe hasta \$500 de regalo por tu compra"))
        assertNull(otro("Compra rechazada", "Tu compra por \$300.00 fue rechazada"))
        assertNull(otro("Código", "Tu código para la compra de \$99.00 es 123456"))
    }

    @Test
    fun otroBancoSinMontoOSinPalabraDeMovimiento() {
        assertNull(otro("Compra aprobada", "Revisa tu app"))
        assertNull(otro("Saldo", "Tu saldo es \$1,000.00"))
    }

    @Test
    fun otroBancoRechazaMontosConPuntoDeMiles() {
        // Formato argentino: "$ 200.000" no es un monto mexicano válido.
        assertNull(otro("Recibiste \$ 200.000", "Alguien te envió dinero"))
    }
}
