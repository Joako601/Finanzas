package io.github.joako601.finanzas.core.domain.voz

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta

/** Lo que se entendió de una frase; `null` = no se dijo o no se reconoció. Solo llena la hoja. */
public data class MovimientoDictado(
    val clase: ClaseRegistro? = null,
    val monto: Dinero? = null,
    val categoriaId: CuentaId? = null,
    val cuentaId: CuentaId? = null,
    /** Lo que sobró de la frase ("Tacos el califa"); vacío si solo repetía la categoría. */
    val nota: String = "",
    /** Se dijo "ayer": la fecha es un día antes de hoy. */
    val ayer: Boolean = false,
    /** Plazo a meses sin intereses dicho ("a 6 meses"); solo con tarjeta. */
    val meses: Int? = null,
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
 * - "Ayer" y "a 6 meses" (si la cuenta es tarjeta).
 * - Nota: lo que sobra al quitar verbo, monto, cuenta, plazo, "ayer"/"hoy" y las palabras
 *   sueltas de los bordes ("en", "con la"...). La palabra de la categoría se queda ("tacos el
 *   califa"), salvo que sea lo único que sobró: eso ya lo dice la categoría.
 */
public fun interpretarMovimiento(
    frase: String,
    categorias: List<Cuenta>,
    cuentas: List<Cuenta>,
    palabras: Map<CuentaId, List<String>> = emptyMap(),
): MovimientoDictado {
    // Un solo espacio entre palabras: "UBER *EATS" y "Dr. Simi" dejan dos al quitar el signo.
    val original = " " + frase.trim().replace(SIGNOS, " ").replace(PUNTO_FINAL, " ").replace(ESPACIOS, " ").trim() + " "
    var resto = " " + normalizarVoz(frase).replace(SIGNOS, " ").replace(PUNTO_FINAL, " ").replace(ESPACIOS, " ").trim() + " "
    // El plazo va primero: el "6" de "a 6 meses" no es el monto.
    val plazo = MSI.find(resto)?.also { resto = resto.borrar(it.range) }

    val claseDicha = when {
        GASTO.containsMatchIn(resto) -> ClaseRegistro.GASTO
        INGRESO.containsMatchIn(resto) -> ClaseRegistro.INGRESO
        else -> null
    }

    val monto = MONTO.findAll(resto).firstOrNull { it.groupValues[1].isNotEmpty() || it.groupValues[2].isNotEmpty() }?.let { m ->
        resto = resto.borrar(m.range)
        montoDe(m)
    }

    val candidatas = categorias.filter { claseDicha == null || it.tipo == claseDicha.tipoDeCategoria }
    val categoria = candidatas
        .flatMap { c -> (listOf(c.nombre) + palabras[c.id].orEmpty()).map { c to it } }
        .filter { (_, termino) -> termino.isNotBlank() && patron(termino).containsMatchIn(resto) }
        .maxByOrNull { (_, termino) -> termino.length }
    val clase = claseDicha ?: when (categoria?.first?.tipo) {
        TipoCuenta.GASTO -> ClaseRegistro.GASTO
        TipoCuenta.INGRESO -> ClaseRegistro.INGRESO
        else -> null
    }

    // Un ingreso no llega a una tarjeta de crédito.
    val posibles = cuentas.filter { clase != ClaseRegistro.INGRESO || it.tipo != TipoCuenta.PASIVO }
    val cuenta = posibles.filter { patron(it.nombre).containsMatchIn(resto) }.maxByOrNull { it.nombre.length }
        ?: posibles.singleOrNull { it.tipo == TipoCuenta.PASIVO }?.takeIf { TARJETA.containsMatchIn(resto) }

    if (clase == null && monto == null && categoria == null && cuenta == null) return MovimientoDictado()

    // Lo que queda para la nota. Se borra con espacios del mismo largo para seguir alineado con [original].
    var sobra = resto
    fun quitar(regex: Regex): MatchResult? = regex.find(sobra)?.also { sobra = sobra.borrar(it.range) }
    quitar(if (clase == ClaseRegistro.INGRESO) INGRESO else GASTO)
    cuenta?.let { quitar(Regex(SUELTA_ANTES + patron(it.nombre).pattern)) }
    val esTarjeta = cuenta?.tipo == TipoCuenta.PASIVO
    if (esTarjeta) {
        val tarjeta = Regex(SUELTA_ANTES + TARJETA.pattern)
        while (quitar(tarjeta) != null) { /* quita cada mención de "tarjeta" */ }
    }
    val ayer = quitar(CUANDO)?.groupValues?.get(1) == "ayer"

    val fuente = original.takeIf { it.length == sobra.length } ?: sobra
    val nota = sobra.indices.joinToString("") { i -> if (sobra[i] == ' ') " " else fuente[i].toString() }
        .split(' ').filter { it.isNotBlank() }
        .dropWhile { it.lowercase() in SUELTAS }.dropLastWhile { it.lowercase() in SUELTAS }
        .joinToString(" ")
        .takeUnless { categoria != null && patron(categoria.second).matches(" " + normalizarVoz(it) + " ") }
        .orEmpty()
        .replaceFirstChar { it.uppercase() }

    return MovimientoDictado(
        clase, monto, categoria?.first?.id, cuenta?.id,
        nota = nota,
        ayer = ayer,
        meses = plazo?.groupValues?.get(1)?.toInt()?.takeIf { esTarjeta && it in Movimiento.PLAZOS_MSI },
    )
}

private fun String.borrar(rango: IntRange): String = replaceRange(rango, " ".repeat(rango.count()))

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

// El * separa al procesador del comercio en los avisos de Nu ("PAYPAL *SPOTIFY").
private val SIGNOS = Regex("[¿?¡!;:\"*]|,(?!\\d)")
private val PUNTO_FINAL = Regex("\\.(?!\\d)")
private val ESPACIOS = Regex("\\s+")
private val GASTO = Regex(" (?:gaste|gasto|pague|compre|me cobraron|se me fue|se fueron) ")
private val INGRESO = Regex(" (?:me pagaron|me depositaron|me dieron|me llego|me llegaron|me devolvieron|cobre|recibi|gane|vendi|ingreso) ")
private val TARJETA = Regex(" (?:tarjeta|credito) ")
private val MSI = Regex(" a (\\d{1,2}) (?:meses|msi)(?: sin intereses)? ")
private val CUANDO = Regex(" (ayer|hoy) ")

// Preposiciones y artículos que no dicen nada solos: "con la tarjeta", "en tacos".
private val SUELTAS = setOf("de", "del", "en", "por", "con", "para", "a", "al", "la", "el", "los", "las", "un", "una", "mi", "y")
private const val SUELTA_ANTES = "(?: (?:de|en|por|con|para|a)(?: (?:la|el|mi))?)?"


// "150", "$1,500.50", "8 mil", "8 mil 500", "mil pesos". Sin dígitos solo vale "mil".
private val MONTO = Regex(" \\$? ?(\\d[\\d,]*(?:\\.\\d{1,2})?)?(?: ?(mil)(?: (\\d{1,3}))?)?(?: pesos)? ")
