package io.github.joako601.finanzas.core.domain.escaneo

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
}
