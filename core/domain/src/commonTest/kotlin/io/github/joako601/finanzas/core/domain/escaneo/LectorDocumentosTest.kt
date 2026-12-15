package io.github.joako601.finanzas.core.domain.escaneo

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate

class LectorDocumentosTest {

    @Test
    fun unirRenglonesJuntaLaEtiquetaConSuMontoDeLaOtraColumna() {
        // ML Kit entrega primero la columna de etiquetas y luego la de montos.
        val fragmentos = listOf(
            Fragmento("IVA", 60, 90, 10),
            Fragmento("TOTAL", 100, 130, 10),
            Fragmento("33.86", 62, 91, 400),
            Fragmento("\$245.50", 98, 129, 400),
        )
        assertEquals(listOf("IVA 33.86", "TOTAL \$245.50"), unirRenglones(fragmentos))
    }

    @Test
    fun unirRenglonesOrdenaDeArribaAbajoYDeIzquierdaADerecha() {
        val fragmentos = listOf(
            Fragmento("2", 200, 230, 300),
            Fragmento("B", 10, 40, 300),
            Fragmento("1", 202, 228, 10),
            Fragmento("A", 12, 42, 10),
        )
        assertEquals(listOf("A B", "1 2"), unirRenglones(fragmentos))
    }

    @Test
    fun qrDeFacturaCfdi4() {
        val qr = "https://verificacfdi.facturaelectronica.sat.gob.mx/default.aspx?id=5803EB8D-81CD-4557-8719-26632D2FA434" +
            "&re=EKU9003173C9&rr=XAXX010101000&tt=1234.50&fe=OwQ2bA=="
        assertEquals(FacturaQr(Dinero.pesos(1234, 50), "EKU9003173C9"), leerQrCfdi(qr))
    }

    @Test
    fun qrDeFacturaCfdi3ConCerosDeRellenoYAmpEscapado() {
        val qr = "?re=EKU9003173C9&amp;rr=XAXX010101000&amp;tt=0000001234.560000&amp;id=5803EB8D-81CD-4557-8719-26632D2FA434"
        assertEquals(FacturaQr(Dinero.pesos(1234, 56), "EKU9003173C9"), leerQrCfdi(qr))
    }

    @Test
    fun qrQueNoEsDeFacturaOConCentavosDeMasNoSeLee() {
        assertNull(leerQrCfdi("https://example.com/?tt=10.00&re=ABC"))
        assertNull(leerQrCfdi("https://verificacfdi.facturaelectronica.sat.gob.mx/default.aspx?re=EKU9003173C9&tt=10.505"))
        assertNull(leerQrCfdi("https://verificacfdi.facturaelectronica.sat.gob.mx/default.aspx?re=EKU9003173C9"))
    }

    // ---- Tickets reales escaneados en el S24 (dic 2026). Posiciones tal cual; nombres de
    // personas y tarjeta quitados. Formato: arriba, abajo, izquierda, texto.

    private val hoy = LocalDate(2026, 12, 14)

    private fun f(arriba: Int, abajo: Int, izquierda: Int, texto: String) = Fragmento(texto, arriba, abajo, izquierda)

    @Test
    fun ticketDeGasLp() {
        val ticket = listOf(
            f(0, 90, 60, "DeltaGas'"),
            f(95, 140, 200, "DELTA GAS DEL SURESTE"),
            f(1377, 1436, 52, "FECHA: 04-12-2026"),
            f(1430, 1480, 52, "LITROS: 43.14"),
            f(1480, 1530, 52, "PRECIO UNITARIO: \$11.59"),
            f(1541, 1602, 51, "SUBTOTAL : \$"),
            f(1601, 1656, 53, "IVA(.16): \$"),
            f(1656, 1711, 53, "TOTAL :\$"),
            f(1557, 1602, 443, "431.03"),
            f(1611, 1657, 465, "68.97"),
            f(1662, 1714, 444, "500.00"),
            f(1780, 1830, 55, "PRODUCTO: GAS LP"),
            f(1832, 1886, 55, "FORMA DE PAGO: 01 - EFECTIVO \$500 .0"),
            f(2400, 2450, 60, "INICIO: 21:26:61 FIN: 21:27:39"),
        )
        assertEquals(Comprobante(Dinero.pesos(500), LocalDate(2026, 12, 4), "Delta Gas"), leerComprobante(ticket, null, hoy))
    }

    @Test
    fun ticketDeSorianaConElAnioIlegibleDejaLaFechaVacia() {
        val ticket = listOf(
            f(77, 131, 422, "21TH3UDAHOIDHrA"),
            f(304, 457, 571, "Soriana"),
            f(538, 589, 441, "S MERIDA CENTRO (431)"),
            f(827, 894, 288, "07/12/202% 19 01:59 431 36 36 83"),
            f(1002, 1057, 70, "CANT SKU ARTICULO"),
            f(1024, 1074, 873, "PROMOCION TOTAL"),
            f(1086, 1127, 710, "42.00"),
            f(1091, 1134, 1085, "42.00"),
            f(1143, 1188, 709, "71.90 67.90"),
            f(1152, 1193, 1083, "67.90"),
            f(1194, 1236, 403, "TOTAL"),
            f(1210, 1252, 1064, "109.90"),
            f(1250, 1299, 403, "TARJETA DEBITO"),
            f(1269, 1310, 1064, "109.90"),
            f(1885, 1935, 314, "AHORRO TOTALOAHEA 4%"),
            f(1898, 1948, 993, "\$-4.00 |"),
            f(2160, 2248, 61, "Cuenta No. : lotal M.N.:\$109 gn"),
            f(2606, 2656, 921, "31-0ct-27"),
        )
        assertEquals(Comprobante(Dinero.pesos(109, 90), null, "Soriana"), leerComprobante(ticket, null, hoy))
    }

    @Test
    fun ticketDeMaxicarneInclinadoConElMontoMasAbajoQueLaEtiqueta() {
        val ticket = listOf(
            f(18, 108, 656, "Carne"),
            f(45, 204, 296, "COMERCIALIZADORA PORCICOLA"),
            f(538, 645, 59, "MOLIDA ESPECIAL"),
            f(612, 680, 239, "0.505"),
            f(654, 739, 780, "99.50 MXN/Ke0.25"),
            f(713, 797, 66, "Total 1]"),
            f(770, 858, 69, "Tar Jeta Debito"),
            f(782, 838, 812, "MXN"),
            f(810, 874, 1132, "50.25"),
            f(861, 919, 1133, "50.25"),
            f(920, 980, 452, "\$0.00"),
            f(948, 1011, 815, "\$50.25"),
            f(1380, 1477, 88, "09/12/26 08:42 a. YM51"),
            f(1673, 1720, 128, "Recetas. tiPs y mấsi maxicarne.com.mx"),
        )
        assertEquals(Comprobante(Dinero.pesos(50, 25), LocalDate(2026, 12, 9), "Maxicarne"), leerComprobante(ticket, null, hoy))
    }

    @Test
    fun ticketDeSuperAki() {
        val ticket = listOf(
            f(301, 493, 380, "to iper (ak)"),
            f(1001, 1070, 235, "superakį.m*"),
            f(1156, 1204, 366, "SUCURSAL 9 SUPER AKI MERCADO"),
            f(1352, 1403, 227, "07/12/26 07:22:03 p. n. 009 03 0388720"),
            f(1492, 1544, 168, "0.660 PIERNA SIN HUESO FRE 2001"),
            f(1498, 1544, 1172, "65.31"),
            f(1541, 1592, 1163, "39.95"),
            f(1628, 1669, 110, "IMPUESTO"),
            f(1634, 1670, 399, "0.00"),
            f(1684, 1722, 765, "TOTAL \$"),
            f(1684, 1729, 1145, "105.26"),
            f(1727, 1765, 722, "TARJETAS"),
            f(1732, 1773, 1139, "105.26"),
            f(1764, 1811, 723, "SU CAMBIO"),
            f(1781, 1817, 1184, "0.00"),
            f(2954, 2989, 89, "TOTAL IMPORTE DE VENTA M.N.:"),
            f(2963, 2990, 1176, "105.26"),
            f(2990, 3030, 94, "2026-12 -07 19:21:49"),
        )
        assertEquals(Comprobante(Dinero.pesos(105, 26), LocalDate(2026, 12, 7), "Super Aki"), leerComprobante(ticket, null, hoy))
    }

    @Test
    fun elTotalPuedeVenirEnElMismoRenglonQueLaEtiqueta() {
        val ticket = listOf(f(100, 140, 10, "TOTAL \$1,234.50"), f(160, 200, 10, "EFECTIVO \$1,300.00"))
        assertEquals(Dinero.pesos(1234, 50), leerComprobante(ticket, null, hoy).monto)
    }

    @Test
    fun elQrDeFacturaGanaSobreElTotalImpreso() {
        val ticket = listOf(f(100, 140, 10, "TOTAL"), f(100, 140, 400, "99.00"))
        val qr = "https://verificacfdi.facturaelectronica.sat.gob.mx/default.aspx?re=EKU9003173C9&tt=1234.50"
        assertEquals(Dinero.pesos(1234, 50), leerComprobante(ticket, qr, hoy).monto)
    }

    @Test
    fun fechasFuturasOMuyViejasNoSeUsan() {
        val ticket = listOf(f(10, 40, 10, "VIGENCIA 31/01/2027"), f(50, 80, 10, "ALTA 01/12/2024"), f(90, 120, 10, "13/12/2026"))
        assertEquals(LocalDate(2026, 12, 13), leerComprobante(ticket, null, hoy).fecha)
    }

    @Test
    fun sinNadaReconocibleTodoQuedaVacio() {
        assertEquals(Comprobante(null, null, null), leerComprobante(listOf(f(0, 40, 0, "GRACIAS POR SU COMPRA")), null, hoy))
    }
}
