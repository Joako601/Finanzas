package io.github.joako601.finanzas.core.domain.voz

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta

/** Lo que se entendió de una frase; `null` = no se dijo o no se reconoció. Solo llena la hoja. */
public data class MovimientoDictado(
    val clase: ClaseRegistro? = null,
    val monto: Dinero? = null,
    val categoriaId: CuentaId? = null,
    val cuentaId: CuentaId? = null,
)

/**
 * Convierte "gasté 150 en comida", "me pagaron 8 mil de sueldo" o "120 de uber con la tarjeta"
 * en monto, gasto o ingreso, categoría y cuenta.
 *
 * - Gasto o ingreso: por el verbo ("gasté", "pagué" / "me pagaron", "cobré"); si no hay,
 *   lo decide la categoría reconocida; si tampoco, `null` y la hoja deja el que tenía.
 * - Categoría: por su nombre o por sus [palabras] (sugeridas o propias). Gana la coincidencia
 *   más larga, así "uber eats" va a Comida fuera aunque "uber" sea de Transporte.
 * - Cuenta: por su nombre; "tarjeta" o "crédito" elige la tarjeta si solo hay una.
 */
public fun interpretarMovimiento(
    frase: String,
    categorias: List<Cuenta>,
    cuentas: List<Cuenta>,
    palabras: Map<CuentaId, List<String>> = emptyMap(),
): MovimientoDictado {
    var resto = " " + normalizarVoz(frase).replace(SIGNOS, " ").replace(PUNTO_FINAL, " ") + " "

    val claseDicha = when {
        GASTO.containsMatchIn(resto) -> ClaseRegistro.GASTO
        INGRESO.containsMatchIn(resto) -> ClaseRegistro.INGRESO
        else -> null
    }

    val monto = MONTO.findAll(resto).firstOrNull { it.groupValues[1].isNotEmpty() || it.groupValues[2].isNotEmpty() }?.let { m ->
        resto = resto.replaceRange(m.range, " ")
        montoDe(m)
    }

    val candidatas = categorias.filter { claseDicha == null || it.tipo == claseDicha.tipoDeCategoria }
    val categoria = candidatas
        .flatMap { c -> (listOf(c.nombre) + palabras[c.id].orEmpty()).map { c to it } }
        .filter { (_, termino) -> termino.isNotBlank() && patron(termino).containsMatchIn(resto) }
        .maxByOrNull { (_, termino) -> termino.length }
        ?.first
    val clase = claseDicha ?: when (categoria?.tipo) {
        TipoCuenta.GASTO -> ClaseRegistro.GASTO
        TipoCuenta.INGRESO -> ClaseRegistro.INGRESO
        else -> null
    }

    // Un ingreso no llega a una tarjeta de crédito.
    val posibles = cuentas.filter { clase != ClaseRegistro.INGRESO || it.tipo != TipoCuenta.PASIVO }
    val cuenta = posibles.filter { patron(it.nombre).containsMatchIn(resto) }.maxByOrNull { it.nombre.length }
        ?: posibles.singleOrNull { it.tipo == TipoCuenta.PASIVO }?.takeIf { TARJETA.containsMatchIn(resto) }

    return MovimientoDictado(clase, monto, categoria?.id, cuenta?.id)
}

private fun montoDe(m: MatchResult): Dinero? {
    val (numero, mil, resto) = m.destructured
    val base = if (numero.isEmpty()) Dinero.pesos(1) else Dinero.parsear(numero) ?: return null
    return when {
        mil.isEmpty() -> base
        else -> Dinero(base.centavos * 1000 + (resto.toLongOrNull() ?: 0L) * 100)
    }.takeIf { it.esPositivo }
}

/** Palabra o frase completa; cada palabra admite plural ("tacos", "suscripciones"). */
private fun patron(termino: String): Regex = Regex(
    " " + normalizarVoz(termino).replace(SIGNOS, " ").split(' ').filter { it.isNotBlank() }
        .joinToString(" ") { Regex.escape(it) + "(?:es|s)?" } + " ",
)

private val SIGNOS = Regex("[¿?¡!;:\"]|,(?!\\d)")
private val PUNTO_FINAL = Regex("\\.(?!\\d)")
private val GASTO = Regex(" (?:gaste|gasto|pague|compre|me cobraron|se me fue|se fueron) ")
private val INGRESO = Regex(" (?:me pagaron|me depositaron|me dieron|me llego|me llegaron|me devolvieron|cobre|recibi|gane|vendi|ingreso) ")
private val TARJETA = Regex(" (?:tarjeta|credito) ")

// "150", "$1,500.50", "8 mil", "8 mil 500", "mil pesos". Sin dígitos solo vale "mil".
private val MONTO = Regex(" \\$? ?(\\d[\\d,]*(?:\\.\\d{1,2})?)?(?: ?(mil)(?: (\\d{1,3}))?)?(?: pesos)? ")
