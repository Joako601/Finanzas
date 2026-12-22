package io.github.joako601.finanzas.ui.componentes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import kotlinx.datetime.minus

/** "1234.50", o "100" si no tiene centavos: lo que el usuario escribiría en el campo de monto. */
internal fun Dinero.textoEditable(): String {
    val absoluto = absoluto().centavos
    val centavos = absoluto % 100
    return if (centavos == 0L) "${absoluto / 100}" else "${absoluto / 100}.${centavos.toString().padStart(2, '0')}"
}

/** Los errores que se muestran debajo del campo de monto. */
val ERRORES_MONTO = setOf(ErrorRegistro.MONTO_VACIO, ErrorRegistro.MONTO_INVALIDO, ErrorRegistro.MONTO_CERO, ErrorRegistro.SIN_FONDOS)

/** Texto de un error al registrar. [disponible] solo se usa con [ErrorRegistro.SIN_FONDOS], para decir cuánto alcanza. */
@Composable
fun textoError(error: ErrorRegistro, disponible: Dinero? = null): String =
    if (error == ErrorRegistro.SIN_FONDOS && disponible != null) {
        stringResource(R.string.error_sin_fondos_cuanto, disponible.enPantalla())
    } else {
        textoErrorFijo(error)
    }

@Composable
private fun textoErrorFijo(error: ErrorRegistro): String = stringResource(
    when (error) {
        ErrorRegistro.MONTO_VACIO -> R.string.error_monto_vacio
        ErrorRegistro.MONTO_INVALIDO -> R.string.error_monto_invalido
        ErrorRegistro.MONTO_CERO -> R.string.error_monto_cero
        ErrorRegistro.SIN_CUENTA -> R.string.error_sin_cuenta
        ErrorRegistro.SIN_CATEGORIA -> R.string.error_sin_categoria
        ErrorRegistro.CATEGORIA_NO_CORRESPONDE -> R.string.error_categoria_no_corresponde
        ErrorRegistro.NOTA_DEMASIADO_LARGA -> R.string.error_nota_larga
        ErrorRegistro.SIN_DESTINO -> R.string.error_sin_destino
        ErrorRegistro.MISMA_CUENTA -> R.string.error_misma_cuenta
        ErrorRegistro.SIN_FONDOS -> R.string.error_sin_fondos
    },
)
