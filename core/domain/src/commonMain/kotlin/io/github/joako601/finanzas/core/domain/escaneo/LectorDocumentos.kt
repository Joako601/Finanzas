package io.github.joako601.finanzas.core.domain.escaneo

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.voz.normalizarVoz
import kotlin.math.abs
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/**
 * Un renglón tal como lo entrega el lector de texto, con su caja en píxeles de la imagen.
 * La posición hace falta porque el lector separa la columna de etiquetas ("TOTAL") de la de
 * montos, y hay que volver a juntarlas por altura.
 */
public data class Fragmento(public val texto: String, public val arriba: Int, public val abajo: Int, public val izquierda: Int)

/**
 * Vuelve a armar los renglones de la foto: junta los fragmentos cuyo centro cae dentro de la
 * altura del primero del renglón y los ordena de izquierda a derecha. No corrige la inclinación:
 * [leerComprobante] no depende de esto para el total.
 */
public fun unirRenglones(fragmentos: List<Fragmento>): List<String> {
    val renglones = mutableListOf<MutableList<Fragmento>>()
    for (f in fragmentos.sortedBy { it.arriba + it.abajo }) {
        val centro = (f.arriba + f.abajo) / 2
        val primero = renglones.lastOrNull()?.first()
        if (primero != null && centro in primero.arriba..primero.abajo) renglones.last() += f else renglones += mutableListOf(f)
    }
    return renglones.map { r -> r.sortedBy { it.izquierda }.joinToString(" ") { it.texto.trim() } }
}

/** Lo que trae el QR de una factura del SAT: el total y el RFC de quien la emitió. */
public data class FacturaQr(public val total: Dinero, public val rfcEmisor: String)

/**
 * Lee el QR de un CFDI. En la 4.0 y la 3.3 es la URL de verificacfdi; en la 3.2 solo la
 * consulta (`?re=…`), con el total relleno de ceros (`0000001234.560000`). `fe` no es la
 * fecha: son los últimos caracteres del sello.
 */
public fun leerQrCfdi(qr: String): FacturaQr? {
    val texto = qr.trim().replace("&amp;", "&")
    if (!texto.contains("verificacfdi.facturaelectronica.sat.gob.mx") && !texto.startsWith("?re=")) return null
    val campos = texto.substringAfter('?').split('&').associate { it.substringBefore('=') to it.substringAfter('=', "") }
    val rfc = campos["re"]?.takeIf { it.isNotBlank() } ?: return null
    val total = campos["tt"]?.let(::montoSinRelleno) ?: return null
    return FacturaQr(total, rfc)
}

/** "0000001234.560000" → $1,234.56. Si quedan más de dos decimales con valor, no se adivina. */
private fun montoSinRelleno(texto: String): Dinero? {
    val enteros = texto.substringBefore('.').trimStart('0').ifEmpty { "0" }
    val decimales = texto.substringAfter('.', "").trimEnd('0')
    return Dinero.parsear(if (decimales.isEmpty()) enteros else "$enteros.$decimales")
}

/** Lo que se leyó de un ticket; `null` = no se encontró o no se pudo leer sin adivinar. */
public data class Comprobante(public val monto: Dinero?, public val fecha: LocalDate?, public val comercio: String?)

/**
 * Lee monto, fecha y comercio de un ticket de compra.
 *
 * - Monto: el del QR de factura si lo hay. Si no, el de la etiqueta que empieza con "TOTAL"
 *   (no SUBTOTAL, "AHORRO TOTAL" ni "TOTAL ARTICULOS"): en el mismo fragmento o el monto suelto
 *   a su derecha más cercano en altura. Por cercanía y no por renglón, porque en una foto
 *   inclinada el monto queda casi un renglón más abajo que su etiqueta.
 * - Fecha: la primera dd/mm/aa(aa) o dd-mm-aa(aa) entre hace un año y [hoy]. Un dígito mal
 *   leído ("07/12/202%") la deja en null: mejor que la elija la persona que inventarla.
 * - Comercio: el nombre de una cadena conocida que aparezca en cualquier parte del ticket.
 */
public fun leerComprobante(fragmentos: List<Fragmento>, qr: String?, hoy: LocalDate): Comprobante {
    val ordenados = fragmentos.sortedBy { it.arriba }
    val monto = qr?.let(::leerQrCfdi)?.total ?: ordenados.firstNotNullOfOrNull { montoDeTotal(it, ordenados) }
    val haceUnAnio = hoy.minus(1, DateTimeUnit.YEAR)
    val fecha = ordenados.asSequence()
        .flatMap { FECHA.findAll(it.texto) }
        .mapNotNull(::fecha)
        .firstOrNull { it in haceUnAnio..hoy }
    val todo = " " + ordenados.joinToString(" ") { normalizarVoz(it.texto) }.replace(NO_ALFANUMERICO, " ") + " "
    val comercio = COMERCIOS.firstOrNull { (clave, _) -> " $clave " in todo }?.second
    return Comprobante(monto, fecha, comercio)
}

private fun montoDeTotal(etiqueta: Fragmento, todos: List<Fragmento>): Dinero? {
    val resto = ETIQUETA_TOTAL.find(etiqueta.texto.trim())?.let { etiqueta.texto.trim().substring(it.range.last + 1) } ?: return null
    MONTO.find(resto)?.let { return Dinero.parsear(it.value) }
    val centro = etiqueta.arriba + etiqueta.abajo
    val alto = etiqueta.abajo - etiqueta.arriba
    return todos
        .filter { it.izquierda > etiqueta.izquierda && MONTO.matches(it.texto.trim()) }
        .map { it to abs(it.arriba + it.abajo - centro) / 2 }
        .filter { (_, distancia) -> distancia * 2 <= alto * 3 }
        .minByOrNull { it.second }
        ?.let { Dinero.parsear(it.first.texto.trim()) }
}

private fun fecha(m: MatchResult): LocalDate? {
    val (dia, mes, anio) = m.destructured
    return runCatching { LocalDate(if (anio.length == 2) 2000 + anio.toInt() else anio.toInt(), mes.toInt(), dia.toInt()) }.getOrNull()
}

private val ETIQUETA_TOTAL = Regex("""^total\b(?!\s*(de\s+)?art)""", RegexOption.IGNORE_CASE)

/** Con centavos siempre: así no se confunde con cantidades, folios ni kilos ("0.505"). */
private val MONTO = Regex("""\$?\s?(\d{1,3}(,\d{3})+|\d+)\.\d{2}(?!\d)""")

private val FECHA = Regex("""(?<!\d)(\d{1,2})[/-](\d{1,2})[/-](\d{4}|\d{2})(?![\d/-])""")

private val NO_ALFANUMERICO = Regex("[^a-z0-9]+")

/** Clave como queda el texto normalizado → nombre para la nota. Lo más específico primero. */
private val COMERCIOS = listOf(
    "bodega aurrera" to "Bodega Aurrera",
    "walmart" to "Walmart",
    "soriana" to "Soriana",
    "chedraui" to "Chedraui",
    "la comer" to "La Comer",
    "city market" to "City Market",
    "heb" to "HEB",
    "costco" to "Costco",
    "sams club" to "Sam's Club",
    "super aki" to "Super Aki",
    "superaki" to "Super Aki",
    "maxicarne" to "Maxicarne",
    "oxxo gas" to "Oxxo Gas",
    "oxxo" to "Oxxo",
    "7 eleven" to "7-Eleven",
    "farmacias guadalajara" to "Farmacias Guadalajara",
    "farmacia guadalajara" to "Farmacias Guadalajara",
    "farmacias del ahorro" to "Farmacias del Ahorro",
    "farmacias similares" to "Farmacias Similares",
    "liverpool" to "Liverpool",
    "coppel" to "Coppel",
    "home depot" to "Home Depot",
    "pemex" to "Pemex",
    "delta gas" to "Delta Gas",
)
