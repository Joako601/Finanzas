package io.github.joako601.finanzas.ui.perfil

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material3.Icon
import androidx.annotation.DrawableRes
import io.github.joako601.finanzas.core.ui.BotonSecundario
import androidx.compose.ui.res.painterResource
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import io.github.joako601.finanzas.core.ui.FilaInterruptor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.ui.componentes.IconoEnCirculo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.size
import io.github.joako601.finanzas.core.ui.BotonPrincipal
import io.github.joako601.finanzas.ui.tema.TemaKren
import io.github.joako601.finanzas.ui.componentes.Insignia

/**
 * Apartado de Privacidad: leer los avisos de los bancos. Estado del acceso (se concede en los
 * ajustes de Android), qué guarda Kren y qué apps se leen. Nu siempre; las demás que han
 * avisado se pueden activar, sin verificar.
 */
@Composable
internal fun ContenidoLecturaBancos(viewModel: LecturaBancosViewModel = viewModel(factory = LecturaBancosViewModel.Fabrica)) {
    val contexto = LocalContext.current
    val concedido by viewModel.concedido.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.alRegresar()
        onPauseOrDispose { }
    }
    val apps by viewModel.apps.collectAsStateWithLifecycle()

    Grupo(titulo = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconoEnCirculo(R.drawable.ic_banco, tamano = 48.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.lectura_bancos_encabezado), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(if (concedido) R.string.lectura_bancos_activa else R.string.lectura_bancos_sin_acceso),
                style = MaterialTheme.typography.bodySmall,
                color = if (concedido) TemaKren.colores.ingreso else TemaKren.colores.aviso,
            )
        }
    }
    Text(
        stringResource(R.string.lectura_bancos_explicacion),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (concedido) {
        BotonSecundario(texto = stringResource(R.string.lectura_bancos_quitar_acceso), onClick = { contexto.startActivity(viewModel.intentAcceso()) })
    } else {
        BotonPrincipal(texto = stringResource(R.string.lectura_bancos_dar_acceso), onClick = { contexto.startActivity(viewModel.intentAcceso()) })
    }
    }
    Grupo(R.string.lectura_bancos_que_guarda) {
        PuntoLectura(R.drawable.ic_candado, R.string.lectura_bancos_punto_datos)
        PuntoLectura(R.drawable.ic_ojo_tachado, R.string.lectura_bancos_punto_texto)
        PuntoLectura(R.drawable.ic_escribir, R.string.lectura_bancos_punto_confirmar)
    }
    Grupo(R.string.lectura_bancos_apps, filas = true) {
        Text(
            stringResource(R.string.lectura_bancos_apps_ayuda),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
        apps.forEach { app ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (app.verificada) {
                // Siempre se lee: en lugar de interruptor, la insignia de verificado.
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(app.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Insignia(stringResource(R.string.lectura_bancos_verificado), TemaKren.colores.ingreso)
                }
            } else {
                FilaInterruptor(
                    titulo = app.nombre,
                    texto = stringResource(R.string.lectura_bancos_sin_verificar),
                    activo = app.leida,
                    onCambiar = { viewModel.cambiarLectura(app.paquete, it) },
                )
            }
        }
        if (apps.all { it.verificada }) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                stringResource(R.string.lectura_bancos_sin_apps),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun PuntoLectura(@DrawableRes icono: Int, @StringRes texto: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icono), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(stringResource(texto), style = MaterialTheme.typography.bodyMedium)
    }
}
