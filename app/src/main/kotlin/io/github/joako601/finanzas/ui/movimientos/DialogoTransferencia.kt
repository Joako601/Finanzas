package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.ui.componentes.ERRORES_MONTO
import io.github.joako601.finanzas.ui.componentes.textoError
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.ui.componentes.HojaFormulario
import io.github.joako601.finanzas.ui.componentes.Campo
import io.github.joako601.finanzas.ui.componentes.ErrorAlGuardar
import io.github.joako601.finanzas.ui.componentes.SelectorFecha
import io.github.joako601.finanzas.ui.componentes.TECLADO_MONTO

/** Acciones del diálogo de transferencia. [eliminar] solo existe al editar una guardada. */
class AccionesTransferencia(
    val editar: (Transferencia.() -> Transferencia) -> Unit,
    val guardar: () -> Unit,
    val eliminar: (() -> Unit)?,
    /** Solo al editar: abre una transferencia nueva igual, fechada hoy. */
    val repetirHoy: (() -> Unit)? = null,
    val cerrar: () -> Unit,
)

/** Pasar dinero entre efectivo y débito: retirar del cajero, mover a otra cuenta. */
@Composable
fun DialogoTransferencia(transferencia: Transferencia, cuentas: List<Cuenta>, acciones: AccionesTransferencia) {
    // Con una persona su lado queda fijo: solo se elige de qué cuenta propia sale o a cuál llega.
    val persona = cuentas.firstOrNull { it.tipo == TipoCuenta.PERSONA }
    fun lado(elegida: CuentaId?) = if (persona != null && elegida == persona.id) listOf(persona) else cuentas.filter { it != persona }
    HojaFormulario(
        titulo = when {
            transferencia.editando != null -> stringResource(R.string.editar_transferencia)
            persona != null -> stringResource(if (transferencia.haciaId == persona.id) R.string.le_di_a else R.string.me_dio_de, persona.nombre)
            else -> stringResource(R.string.transferencia)
        },
        textoAccion = stringResource(R.string.guardar),
        onAccion = acciones.guardar,
        onCerrar = acciones.cerrar,
        trabajando = transferencia.guardando,
    ) {
        Campo(
            valor = transferencia.montoTexto,
            onCambio = { v -> acciones.editar { copy(montoTexto = v) } },
            etiqueta = stringResource(R.string.monto),
            prefijo = "$",
            error = transferencia.errores.firstOrNull { it in ERRORES_MONTO }?.let { textoError(it, transferencia.disponible) },
            teclado = TECLADO_MONTO.copy(imeAction = ImeAction.Done),
        )
        ElegirCuenta(
            titulo = stringResource(R.string.desde),
            cuentas = lado(transferencia.desdeId),
            elegida = transferencia.desdeId,
            error = transferencia.errores.firstOrNull { it == ErrorRegistro.SIN_CUENTA },
            onElegir = { id -> acciones.editar { copy(desdeId = id) } },
        )
        ElegirCuenta(
            titulo = stringResource(R.string.llega_a),
            cuentas = lado(transferencia.haciaId),
            elegida = transferencia.haciaId,
            error = transferencia.errores.firstOrNull { it == ErrorRegistro.SIN_DESTINO || it == ErrorRegistro.MISMA_CUENTA },
            onElegir = { id -> acciones.editar { copy(haciaId = id) } },
        )
        SelectorFecha(
            fecha = transferencia.fecha,
            onCambiar = { f -> acciones.editar { copy(fecha = f) } },
            etiqueta = stringResource(R.string.fecha),
        )
        Campo(
            valor = transferencia.nota,
            onCambio = { v -> acciones.editar { copy(nota = v) } },
            etiqueta = stringResource(R.string.nota_opcional),
            error = transferencia.errores.firstOrNull { it == ErrorRegistro.NOTA_DEMASIADO_LARGA }?.let { textoError(it) },
            teclado = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        )
        ErrorAlGuardar(transferencia.errorAlGuardar)
        acciones.eliminar?.let { eliminar ->
            TextButton(
                onClick = eliminar,
                enabled = !transferencia.guardando,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.eliminar)) }
        }
        acciones.repetirHoy?.let { repetir ->
            TextButton(onClick = repetir, enabled = !transferencia.guardando) { Text(stringResource(R.string.repetir_hoy)) }
        }
    }
}

@Composable
private fun ElegirCuenta(
    titulo: String,
    cuentas: List<Cuenta>,
    elegida: CuentaId?,
    error: ErrorRegistro?,
    onElegir: (CuentaId) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            cuentas.forEach { cuenta ->
                FilterChip(selected = elegida == cuenta.id, onClick = { onElegir(cuenta.id) }, label = { Text(cuenta.nombre) })
            }
        }
        if (error != null) Text(textoError(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
}
