package io.github.joako601.finanzas.nube.mercado

import io.github.joako601.finanzas.nube.catalogo.ProductoFinanciero
import java.text.Normalizer
import java.util.Locale

/** Lo que el Catálogo filtra; lo llena el buscador, los chips o una frase dictada. */
data class FiltrosCatalogo(
    val texto: String = "",
    val categoria: String? = null,
    val entidad: String? = null,
    val costoMaximo: Long? = null,
    val soloSinCosto: Boolean = false,
    val soloVerificados: Boolean = false,
) {
    /** Filtros que solo pone la voz: no tienen chip ni campo propio en la pantalla. */
    val tieneExtras: Boolean get() = entidad != null || costoMaximo != null || soloSinCosto || soloVerificados

    fun sinExtras(): FiltrosCatalogo = copy(entidad = null, costoMaximo = null, soloSinCosto = false, soloVerificados = false)

    fun acepta(p: ProductoFinanciero): Boolean =
        (categoria == null || p.categoria == categoria) &&
            (entidad == null || p.entidad == entidad) &&
            (costoMaximo == null || p.costoReferenciaPesos <= costoMaximo) &&
            (!soloSinCosto || p.costoReferenciaPesos == 0L) &&
            (!soloVerificados || p.verificado) &&
            coincideBusqueda(p.nombre, texto)
}

/**
 * Convierte una frase hablada en filtros: "tarjetas de crédito sin anualidad de BBVA",
 * "servicios de menos de 500 pesos", "verificadas". Solo reconoce las [categorias] y [entidades]
 * que existen en el catálogo; lo que sobra queda como texto de búsqueda por nombre.
 */
fun interpretarBusqueda(frase: String, categorias: List<String>, entidades: List<String>): FiltrosCatalogo {
    var resto = " ${sinAcentos(frase).replace(PUNTUACION, " ")} "

    fun quitar(regex: Regex): MatchResult? = regex.find(resto)?.also { resto = resto.replaceRange(it.range, " ") }

    val sinCosto = quitar(SIN_COSTO) != null
    val verificados = quitar(VERIFICADOS) != null
    val costoMaximo = quitar(COSTO_MAXIMO)?.let { m ->
        val numero = m.groupValues[1].replace(",", "").replace(".", "").toLongOrNull()
        val mil = m.groupValues[2].isNotEmpty()
        when {
            numero != null && mil -> numero * 1000
            numero != null -> numero
            mil -> 1000L
            else -> null
        }
    }
    // La más larga primero: "tarjeta de credito" gana sobre una posible "tarjeta".
    val categoria = categorias.sortedByDescending { it.length }.firstOrNull { quitar(patronNombre(it)) != null }
    val entidad = entidades.sortedByDescending { it.length }.firstOrNull { e ->
        quitar(patronNombre(e)) != null ||
            e.contains(' ') && quitar(patronNombre(e.substringBefore(' '))) != null
    }
    val texto = resto.split(' ').filter { it.isNotBlank() && it !in RELLENO }.joinToString(" ")
    return FiltrosCatalogo(texto, categoria, entidad, costoMaximo, sinCosto, verificados)
}

/** Cada palabra admite plural ("servicios", "suscripciones") y se busca como palabra completa. */
private fun patronNombre(nombre: String): Regex =
    Regex(" " + sinAcentos(nombre).split(' ').filter { it.isNotBlank() }.joinToString(" ") { Regex.escape(it) + "(?:es|s)?" } + " ")

private val PUNTUACION = Regex("[¿?¡!;:]")
private val SIN_COSTO = Regex(" (?:sin (?:anualidad|costo|comision)(?:es)?|gratis|gratuit[oa]s?) ")
private val VERIFICADOS = Regex(" verificad[oa]s? ")
private val COSTO_MAXIMO = Regex(
    " (?:de )?(?:menos de|maximo|hasta|no mas de|por debajo de|debajo de) \\$? ?(\\d[\\d,.]*)? ?(mil)?(?: pesos)? ",
)
private val RELLENO = setOf(
    "de", "del", "con", "en", "la", "las", "el", "los", "y", "un", "una", "unos", "unas", "que", "sean",
    "busca", "buscar", "muestrame", "ensename", "quiero", "dame", "ver", "por", "favor", "para", "mi", "me",
)

/** Sin distinguir mayúsculas ni acentos: "credito" encuentra "Crédito". */
internal fun coincideBusqueda(nombre: String, busqueda: String): Boolean {
    val buscado = sinAcentos(busqueda.trim())
    return buscado.isEmpty() || sinAcentos(nombre).contains(buscado)
}

internal fun sinAcentos(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(MARCAS_DIACRITICAS, "").lowercase(Locale.ROOT)

private val MARCAS_DIACRITICAS = Regex("\\p{Mn}+")
