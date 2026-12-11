package io.github.joako601.finanzas.core.domain.escaneo

import io.github.joako601.finanzas.core.domain.dinero.Dinero

/**
 * Un renglón tal como lo entrega el lector de texto, con su caja en píxeles de la imagen.
 * La posición hace falta porque el lector separa la columna de etiquetas ("TOTAL") de la de
 * montos, y hay que volver a juntarlas por altura.
 */
public data class Fragmento(public val texto: String, public val arriba: Int, public val abajo: Int, public val izquierda: Int)

/**
 * Vuelve a armar los renglones de la foto: junta los fragmentos cuyo centro cae dentro de la
 * altura del primero del renglón y los ordena de izquierda a derecha. El escáner ya endereza la
 * foto, así que no hace falta corregir inclinación.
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
