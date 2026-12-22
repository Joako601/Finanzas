package io.github.joako601.finanzas.core.domain.aviso

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import kotlinx.datetime.LocalDateTime

/**
 * Un movimiento sacado del aviso de un banco. Nunca se guarda solo: es una sugerencia que
 * el usuario confirma en la hoja de registro.
 *
 * @property detalle comercio o persona, si el aviso lo dice; va a la nota.
 * @property fecha la que trae el texto. Puede diferir de la hora del aviso (Nu avisó una
 *   compra una hora después), así que manda sobre ella.
 * @property verificado `true` si el formato del banco se comprobó con avisos reales.
 */
public data class AvisoBancario(
    val clase: ClaseRegistro,
    val monto: Dinero,
    val detalle: String? = null,
    val fecha: LocalDateTime? = null,
    val verificado: Boolean,
)

/**
 * Convierte el texto de un aviso bancario en un movimiento sugerido, o `null` si no es un
 * movimiento (promociones, recordatorios, resúmenes vacíos) o no se entiende.
 *
 * - Nu: formatos verificados con dos semanas de avisos reales (2026-11-20 a 2026-12-02).
 *   Solo el canal de movimientos; las promociones llegan por otros canales.
 * - Cualquier otra app que el usuario active: lectura genérica, sin verificar. Pide un monto
 *   en formato mexicano y una palabra de movimiento, y descarta lo que suene a promoción,
 *   rechazo o código.
 */
public object LectorAvisos {

    public const val PAQUETE_NU: String = "com.nu.production"
    public const val CANAL_MOVIMIENTOS_NU: String = "NUBANK_NOTIFICATION_CHANNEL_TRANSACTION_UPDATES"

    private class Banco(val nombre: String, val canal: String, val leer: (String) -> AvisoBancario?)

    /** Bancos con formato comprobado. Para agregar uno: su paquete, su canal de movimientos y su lector. */
    private val BANCOS = mapOf(PAQUETE_NU to Banco("Nu", CANAL_MOVIMIENTOS_NU) { leerNu(it) })

    /** Paquete y nombre de los bancos con formato comprobado: se leen siempre. */
    public val verificados: Map<String, String> = BANCOS.mapValues { it.value.nombre }

    public fun leer(paquete: String, canal: String?, titulo: String?, texto: String?): AvisoBancario? {
        val banco = BANCOS[paquete] ?: return leerGenerico(listOfNotNull(titulo, texto).joinToString(" ").trim())
        return if (canal == banco.canal) banco.leer(texto?.trim().orEmpty()) else null
    }

    // ---- Nu (verificado) ----

    /** El monto no puede seguir con más dígitos: así "$ 200.000" (formato argentino) no se lee como $200.00. */
    private const val MONTO = """\$\s?([\d,]+(?:\.\d{1,2})?)(?![.,]?\d)"""

    private val NU_COMPRA = Regex(
        """^Compraste en (.+?) con tu tarjeta .+? por $MONTO el (\d{2})/(\d{2})/(\d{4}) (\d{2}):(\d{2})""",
    )
    private val NU_RECIBISTE = Regex("""^Recibiste $MONTO en tu """)
    private val NU_ENVIASTE = Regex("""^Enviaste $MONTO a (.+?)\.?$""")

    private fun leerNu(texto: String): AvisoBancario? {
        NU_COMPRA.find(texto)?.let { m ->
            val (comercio, monto, dia, mes, anio, hora, minuto) = m.destructured
            return AvisoBancario(
                clase = ClaseRegistro.GASTO,
                monto = Dinero.parsear(monto) ?: return null,
                detalle = comercio.trim(),
                fecha = fecha(anio, mes, dia, hora, minuto),
                verificado = true,
            )
        }
        NU_RECIBISTE.find(texto)?.let { m ->
            return AvisoBancario(ClaseRegistro.INGRESO, Dinero.parsear(m.groupValues[1]) ?: return null, verificado = true)
        }
        NU_ENVIASTE.find(texto)?.let { m ->
            return AvisoBancario(
                clase = ClaseRegistro.GASTO,
                monto = Dinero.parsear(m.groupValues[1]) ?: return null,
                detalle = m.groupValues[2].trim(),
                verificado = true,
            )
        }
        return null
    }

    private fun fecha(anio: String, mes: String, dia: String, hora: String, minuto: String): LocalDateTime? =
        runCatching { LocalDateTime(anio.toInt(), mes.toInt(), dia.toInt(), hora.toInt(), minuto.toInt()) }.getOrNull()

    // ---- Otros bancos (sin verificar) ----

    private val MONTO_GENERICO = Regex(MONTO)

    private val GASTO = Regex(
        """\b(compraste|compra|cargo|pagaste|pago realizado|pago exitoso|retiraste|retiro|enviaste|transferiste|transferencia enviada)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val INGRESO = Regex(
        """\b(recibiste|dep[oó]sito|depositaron|abono|te enviaron|te transfirieron|reembolso|devoluci[oó]n)\b""",
        RegexOption.IGNORE_CASE,
    )

    /** Promociones, rechazos y códigos: mencionan montos pero no son movimientos. */
    private val DESCARTE = Regex(
        """\b(gana|ganaste|participa|regalo|promoci[oó]n|oferta|descuento|hasta|meses sin intereses|msi|rechazad[ao]|declinad[ao]|no se pudo|no fue|c[oó]digo|vence|fecha l[ií]mite|estado de cuenta)\b""",
        RegexOption.IGNORE_CASE,
    )

    private fun leerGenerico(texto: String): AvisoBancario? {
        if (texto.isEmpty() || DESCARTE.containsMatchIn(texto)) return null
        val monto = MONTO_GENERICO.findAll(texto).firstNotNullOfOrNull { Dinero.parsear(it.groupValues[1]) } ?: return null
        if (monto == Dinero.CERO) return null
        val gasto = GASTO.find(texto)?.range?.first
        val ingreso = INGRESO.find(texto)?.range?.first
        val clase = when {
            gasto == null && ingreso == null -> return null
            ingreso == null -> ClaseRegistro.GASTO
            gasto == null -> ClaseRegistro.INGRESO
            // Si aparecen las dos, manda la que se dice primero.
            gasto < ingreso -> ClaseRegistro.GASTO
            else -> ClaseRegistro.INGRESO
        }
        return AvisoBancario(clase, monto, verificado = false)
    }
}
