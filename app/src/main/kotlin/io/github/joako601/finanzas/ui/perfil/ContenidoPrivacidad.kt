package io.github.joako601.finanzas.ui.perfil

import io.github.joako601.finanzas.core.ui.llegaDelDedo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.joako601.finanzas.MainActivity
import io.github.joako601.finanzas.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.ui.res.stringArrayResource
import io.github.joako601.finanzas.ui.componentes.TarjetaFinanzas
import io.github.joako601.finanzas.ui.componentes.IconoEnCirculo
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import io.github.joako601.finanzas.ui.tema.TemaFinanzas

/** Privacidad y seguridad: modo discreto, pantalla segura, bloqueo y borrar los datos locales. */
@Composable
internal fun ContenidoPrivacidad(
    onLecturaBancos: () -> Unit = {},
    viewModel: PrivacidadViewModel = viewModel(factory = PrivacidadViewModel.Fabrica),
) {
    val contexto = LocalContext.current
    val actividad = LocalActivity.current
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var confirmarBorrado by remember { mutableStateOf(false) }
    // El PIN y el acceso a los avisos se cambian en Ajustes: se vuelven a leer al regresar.
    LifecycleResumeEffect(Unit) {
        viewModel.alRegresar()
        onPauseOrDispose {}
    }
    LaunchedEffect(estado.pantallaSegura) { actividad?.window?.let { aplicarPantallaSegura(it, estado.pantallaSegura) } }
    val borrado by viewModel.borrado.collectAsStateWithLifecycle()
    val borrando = borrado == Borrado.BORRANDO
    LaunchedEffect(borrado) {
        // Arranca de cero como recién instalada: tarea nueva, sin ViewModels ni estado
        // guardado (recreate() conservaría filtros, pestaña y montos ocultos).
        if (borrado == Borrado.FALLO) confirmarBorrado = false
        if (borrado == Borrado.TERMINADO) {
            actividad?.startActivity(
                Intent(actividad, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            )
        }
    }

    NivelProteccion(estado.protecciones)
    Grupo(R.string.privacidad_grupo_abrir, filas = true) {
        FilaInterruptor(R.string.privacidad_discreto, R.string.privacidad_discreto_texto, estado.iniciarOculto, onCambiar = viewModel::iniciarOculto)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        FilaInterruptor(R.string.privacidad_recientes, R.string.privacidad_recientes_texto, estado.ocultarEnRecientes, onCambiar = viewModel::ocultarEnRecientes)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        FilaInterruptor(
            titulo = R.string.privacidad_bloqueo,
            texto = if (estado.dispositivoSeguro) R.string.privacidad_bloqueo_texto else R.string.privacidad_bloqueo_sin_pin,
            activo = estado.bloqueoActivo,
            habilitado = estado.dispositivoSeguro,
        ) {
            viewModel.bloquear(it)
            // Quien lo activa ya está dentro: no se le pide el PIN hasta que salga de la app.
            if (it) MainActivity.desbloqueada = true
        }
    }
    Grupo(R.string.privacidad_grupo_registro, filas = true) {
        FilaAjuste(
            icono = R.drawable.ic_banco,
            titulo = stringResource(R.string.lectura_bancos_titulo),
            estado = stringResource(if (estado.leeBancos) R.string.lectura_bancos_insignia_activa else R.string.lectura_bancos_insignia_inactiva),
            colorEstado = if (estado.leeBancos) TemaFinanzas.colores.ingreso else MaterialTheme.colorScheme.onSurfaceVariant,
            onClick = onLecturaBancos,
            conDivisor = false,
        )
    }
    Grupo(R.string.privacidad_grupo_borrar) {
    Text(
        stringResource(R.string.privacidad_borrar_texto),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (borrado == Borrado.FALLO) Text(stringResource(R.string.privacidad_borrar_error), color = MaterialTheme.colorScheme.error)
    TextButton(
        onClick = { confirmarBorrado = true },
        enabled = !borrando,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
    ) { Text(stringResource(R.string.privacidad_borrar)) }
    }

    // Mientras borra el diálogo no se cierra: salir de aquí dejaría la app abierta con datos viejos.
    if (confirmarBorrado || borrando) {
        AlertDialog(
            modifier = Modifier.llegaDelDedo(),
            onDismissRequest = { if (!borrando) confirmarBorrado = false },
            title = { Text(stringResource(R.string.privacidad_borrar_pregunta)) },
            text = { Text(stringResource(R.string.privacidad_borrar_ayuda)) },
            confirmButton = {
                TextButton(
                    enabled = !borrando,
                    onClick = viewModel::borrar,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.privacidad_borrar_confirmar)) }
            },
            dismissButton = {
                TextButton(enabled = !borrando, onClick = { confirmarBorrado = false }) { Text(stringResource(R.string.cancelar)) }
            },
        )
    }
}

/** Cuántas de las tres protecciones están puestas: una barra de tres tramos en tinta. */
@Composable
private fun NivelProteccion(activas: Int) {
    TarjetaFinanzas(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .padding(20.dp)
                .semantics(mergeDescendants = true) { },
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconoEnCirculo(
                    R.drawable.ic_candado,
                    tamano = 44.dp,
                    fondo = MaterialTheme.colorScheme.primary,
                    tinte = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(stringArrayResource(R.array.privacidad_niveles)[activas], style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.privacidad_nivel_cuenta, activas),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { tramo ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(if (tramo < activas) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
            }
        }
    }
}
