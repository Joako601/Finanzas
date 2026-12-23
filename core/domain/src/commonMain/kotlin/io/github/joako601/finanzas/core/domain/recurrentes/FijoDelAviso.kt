package io.github.joako601.finanzas.core.domain.recurrentes

import io.github.joako601.finanzas.core.domain.aviso.AvisoBancario
import io.github.joako601.finanzas.core.domain.voz.normalizarVoz
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlin.math.abs

/** Un cargo domiciliado puede caer unos días antes o después de lo previsto. */
private const val DIAS_DE_MARGEN = 5

/**
 * El pago o cobro fijo que parece ser el de [aviso] (D-034): misma clase, a [DIAS_DE_MARGEN] días o
 * menos de su próxima fecha y con su nombre en el comercio o su monto exacto. Si más de uno
 * coincide no se adivina: `null`. Es solo una sugerencia; el usuario la confirma.
 */
public fun fijoDelAviso(aviso: AvisoBancario, fecha: LocalDate, recurrentes: List<Recurrente>): Recurrente? {
    val comercio = enPalabras(aviso.detalle.orEmpty())
    return recurrentes.filter {
        it.clase == aviso.clase &&
            abs(fecha.daysUntil(it.proxima)) <= DIAS_DE_MARGEN &&
            (it.montoEstimado == aviso.monto || enPalabras(it.nombre).let { n -> n.isNotBlank() && n in comercio })
    }.singleOrNull()
}

/** " netflix com ": con un espacio a cada lado, para que "gas" no coincida con "gasolina". */
private fun enPalabras(texto: String): String =
    normalizarVoz(texto).map { if (it.isLetterOrDigit()) it else ' ' }.joinToString("", " ", " ").replace(Regex(" +"), " ")
