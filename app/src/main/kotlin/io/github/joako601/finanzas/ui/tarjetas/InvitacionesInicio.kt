package io.github.joako601.finanzas.ui.tarjetas

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.nube.login.EstadoMascotaLogin
import io.github.joako601.finanzas.nube.login.KrenMascota
import io.github.joako601.finanzas.recordatorios.abrirAjustesDeAvisos
import io.github.joako601.finanzas.recordatorios.descartarInvitacionAvisos
import io.github.joako601.finanzas.recordatorios.dispararProgramadorAvisos
import io.github.joako601.finanzas.recordatorios.invitacionAvisosDescartada
import io.github.joako601.finanzas.recordatorios.marcarPermisoAvisosPedido
import io.github.joako601.finanzas.recordatorios.notificacionesActivas
import io.github.joako601.finanzas.recordatorios.puedePedirDialogoPermisoAvisos
import io.github.joako601.finanzas.nube.componentes.BotonPrincipal
import io.github.joako601.finanzas.ui.componentes.EstadoSplashKren
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.coroutines.delay

/**
 * Si los avisos están activos y cómo activarlos. [abreAjustes] es verdadero cuando Android ya no
 * deja mostrar su diálogo y [activar] manda a Ajustes: el botón debe decirlo.
 */
class EstadoAvisos(val activos: Boolean, val abreAjustes: Boolean, val activar: () -> Unit)

/**
 * Revisa las notificaciones cada vez que la app regresa al frente (el usuario pudo activarlas
 * en Ajustes) y dispara el programador en cuanto pasan de inactivas a activas. [EstadoAvisos.activar]
 * pide el permiso o, si Android ya no deja mostrar el diálogo, abre Ajustes.
 */
@Composable
fun recordarAvisos(): EstadoAvisos {
    val context = LocalContext.current
    var activos by remember { mutableStateOf(notificacionesActivas(context)) }
    var abreAjustes by remember { mutableStateOf(!puedePedirDialogoPermisoAvisos(context)) }

    LifecycleResumeEffect(Unit) {
        val antes = activos
        val ahora = notificacionesActivas(context)
        activos = ahora
        abreAjustes = !puedePedirDialogoPermisoAvisos(context)
        if (!antes && ahora) {
            dispararProgramadorAvisos(context)
        }
        onPauseOrDispose { }
    }

    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
        marcarPermisoAvisosPedido(context)
        val ahora = notificacionesActivas(context)
        activos = ahora
        abreAjustes = !puedePedirDialogoPermisoAvisos(context)
        if (ahora) {
            // Muestra de inmediato cualquier aviso del día que estaba esperando el permiso.
            dispararProgramadorAvisos(context)
        }
    }

    return EstadoAvisos(activos, abreAjustes) {
        if (puedePedirDialogoPermisoAvisos(context)) {
            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            abrirAjustesDeAvisos(context)
        }
    }
}

private enum class Invitacion { AVISOS, BANCOS }

/**
 * Una sola invitación por apertura de la app, ya con Inicio en pantalla:
 * - Avisos, si hay tarjetas o pagos fijos de qué avisar.
 * - Si no toca esa, leer los avisos del banco, en cuanto ya hay movimientos.
 * Cualquier salida (aceptar, "Ahora no", la X o Atrás) la descarta para siempre; Perfil queda
 * como camino para activarlas después.
 */
@Composable
fun InvitacionesInicio(hayQueAvisar: Boolean, conMovimientos: Boolean) {
    val context = LocalContext.current
    val avisos = recordarAvisos()
    val lectura = remember { (context.applicationContext as FinanzasApp).contenedor.preferenciasLectura }
    var abierta by rememberSaveable { mutableStateOf<Invitacion?>(null) }
    var yaInvito by rememberSaveable { mutableStateOf(false) }
    val splashTerminado = EstadoSplashKren.terminado

    LaunchedEffect(hayQueAvisar, conMovimientos, avisos.activos, splashTerminado) {
        if (yaInvito || !splashTerminado) return@LaunchedEffect
        // Que Inicio se asiente antes de interrumpir.
        delay(600)
        abierta = when {
            hayQueAvisar && !avisos.activos && !invitacionAvisosDescartada(context) -> Invitacion.AVISOS
            conMovimientos && !lectura.accesoConcedido() && !lectura.invitacionDescartada -> Invitacion.BANCOS
            else -> return@LaunchedEffect
        }
        yaInvito = true
    }

    when (abierta) {
        Invitacion.AVISOS -> VentanaInvitacion(
            titulo = stringResource(R.string.activar_avisos_titulo),
            texto = stringResource(R.string.activar_avisos_texto),
            nota = stringResource(R.string.activar_avisos_desde_perfil),
            boton = stringResource(if (avisos.abreAjustes) R.string.activar_avisos_abrir_ajustes else R.string.activar_avisos_boton),
            concedido = { notificacionesActivas(context) },
            onAceptar = avisos.activar,
            onCerrar = {
                descartarInvitacionAvisos(context)
                abierta = null
            },
        )
        Invitacion.BANCOS -> VentanaInvitacion(
            titulo = stringResource(R.string.lectura_invitacion_titulo),
            texto = stringResource(R.string.lectura_invitacion_texto),
            puntos = listOf(
                stringResource(R.string.lectura_bancos_punto_datos),
                stringResource(R.string.lectura_bancos_punto_texto),
                stringResource(R.string.lectura_bancos_punto_confirmar),
            ),
            nota = stringResource(R.string.lectura_invitacion_nota),
            boton = stringResource(R.string.lectura_bancos_dar_acceso),
            concedido = lectura::accesoConcedido,
            onAceptar = { context.startActivity(lectura.intentAcceso()) },
            onCerrar = {
                lectura.invitacionDescartada = true
                abierta = null
            },
        )
        null -> Unit
    }
}

/**
 * Ventana centrada de pre-permiso: Kren, la promesa y un solo botón con peso. Al volver del
 * diálogo de Android o de Ajustes se cierra; si el permiso quedó concedido, Kren se vuelve
 * palomita verde un instante antes.
 */
@Composable
private fun VentanaInvitacion(
    titulo: String,
    texto: String,
    nota: String,
    boton: String,
    concedido: () -> Boolean,
    onAceptar: () -> Unit,
    onCerrar: () -> Unit,
    puntos: List<String> = emptyList(),
) {
    var pidiendo by rememberSaveable { mutableStateOf(false) }
    var exito by rememberSaveable { mutableStateOf(false) }
    // Solo eventos reales: al registrarse no hay vuelta pendiente (pidiendo aún es falso).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (!pidiendo) return@LifecycleEventEffect
        pidiendo = false
        if (concedido()) exito = true else onCerrar()
    }
    LaunchedEffect(exito) {
        if (exito) {
            delay(700)
            onCerrar()
        }
    }

    val colores = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = colores.surfaceContainerLowest,
            border = BorderStroke(1.dp, colores.outlineVariant),
            modifier = Modifier.padding(20.dp).widthIn(max = 480.dp).fillMaxWidth(),
        ) {
            Box {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 16.dp, bottom = 8.dp)
                            .size(144.dp)
                            .background(TemaFinanzas.colores.fondoIcono, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        KrenMascota(if (exito) EstadoMascotaLogin.Exito else EstadoMascotaLogin.Reposo, Modifier.size(88.dp))
                    }
                    Text(
                        titulo,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(texto, style = MaterialTheme.typography.bodyLarge, color = colores.onSurfaceVariant, textAlign = TextAlign.Center)
                    if (puntos.isNotEmpty()) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            puntos.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                    Text(nota, style = MaterialTheme.typography.bodySmall, color = colores.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.size(4.dp))
                    BotonPrincipal(
                        texto = boton,
                        habilitado = !exito,
                        onClick = {
                            pidiendo = true
                            onAceptar()
                        },
                    )
                    TextButton(onClick = onCerrar, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.activar_avisos_ahora_no), color = colores.onSurfaceVariant)
                    }
                }
                IconButton(onClick = onCerrar, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    Icon(
                        painterResource(R.drawable.ic_cerrar),
                        contentDescription = stringResource(R.string.invitacion_cerrar),
                        tint = colores.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
