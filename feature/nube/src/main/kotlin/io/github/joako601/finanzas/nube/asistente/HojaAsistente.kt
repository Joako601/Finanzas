package io.github.joako601.finanzas.nube.asistente

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.core.voz.AvisoDictado
import io.github.joako601.finanzas.core.voz.BotonMicrofono
import io.github.joako601.finanzas.core.voz.rememberDictadoLocal
import io.github.joako601.finanzas.nube.R
import io.github.joako601.finanzas.nube.componentes.BannerAvisoNube
import io.github.joako601.finanzas.nube.componentes.toqueTactil
import io.github.joako601.finanzas.nube.login.EstadoMascotaLogin
import io.github.joako601.finanzas.nube.login.SimboloKren
import io.github.joako601.finanzas.nube.mercado.TextoSecundario
import kotlinx.coroutines.launch

private data class Mensaje(val dePersona: Boolean, val texto: String)

/** La conversación vive solo mientras la hoja está abierta; no se guarda en ningún lado. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun HojaAsistente(repositorio: RepositorioAsistente, onCerrar: () -> Unit) {
    val mensajes = remember { mutableStateListOf<Mensaje>() }
    var texto by remember { mutableStateOf("") }
    var pensando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<ResultadoAsistente?>(null) }
    var pendiente by remember { mutableStateOf<String?>(null) }
    val alcance = rememberCoroutineScope()
    val desplazamiento = rememberScrollState()

    fun enviar(pregunta: String, reintento: Boolean = false) {
        val limpia = pregunta.trim()
        if (limpia.isEmpty() || pensando) return
        if (!reintento) mensajes += Mensaje(dePersona = true, texto = limpia)
        pendiente = limpia
        texto = ""
        error = null
        pensando = true
        alcance.launch {
            when (val r = repositorio.preguntar(limpia)) {
                is ResultadoAsistente.Exito -> {
                    mensajes += Mensaje(dePersona = false, texto = r.respuesta)
                    pendiente = null
                }
                else -> error = r
            }
            pensando = false
        }
    }

    val dictado = rememberDictadoLocal { frase ->
        enviar(frase)
        true
    }

    LaunchedEffect(mensajes.size, pensando, error) { desplazamiento.animateScrollTo(desplazamiento.maxValue) }

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.asistente_titulo),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            TextoSecundario(stringResource(R.string.asistente_aviso))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(desplazamiento),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (mensajes.isEmpty()) {
                    Kren(EstadoMascotaLogin.Reposo, Modifier.size(72.dp).align(Alignment.CenterHorizontally))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(R.string.asistente_ejemplo_1, R.string.asistente_ejemplo_2, R.string.asistente_ejemplo_3)
                            .forEach { id ->
                                val ejemplo = stringResource(id)
                                SuggestionChip(
                                    onClick = { enviar(ejemplo) },
                                    label = { Text(ejemplo) },
                                    shape = MaterialTheme.shapes.small,
                                )
                            }
                    }
                }
                mensajes.forEach { Burbuja(it) }
                if (pensando) Pensando()
                error?.let { e ->
                    BannerAvisoNube(stringResource(mensajeDe(e)))
                    if (e != ResultadoAsistente.SesionExpirada && e != ResultadoAsistente.Limite) {
                        TextButton(
                            onClick = { pendiente?.let { enviar(it, reintento = true) } },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(stringResource(R.string.asistente_reintentar))
                        }
                    }
                }
            }

            OutlinedTextField(
                value = texto,
                onValueChange = { if (it.length <= RepositorioAsistente.LARGO_MAXIMO) texto = it },
                label = { Text(stringResource(R.string.asistente_campo)) },
                trailingIcon = {
                    Row {
                        BotonMicrofono(dictado, stringResource(R.string.asistente_voz))
                        val interaccion = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = { enviar(texto) },
                            enabled = texto.isNotBlank() && !pensando,
                            interactionSource = interaccion,
                            modifier = Modifier.toqueTactil(interaccion),
                        ) {
                            Icon(painterResource(R.drawable.ic_enviar), contentDescription = stringResource(R.string.asistente_enviar))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { enviar(texto) }),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            )
            AvisoDictado(dictado, stringResource(R.string.asistente_voz_ejemplo))
            TextoSecundario(stringResource(R.string.asistente_nota))
        }
    }
}

@Composable
private fun Burbuja(mensaje: Mensaje) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (mensaje.dePersona) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        val quien = stringResource(if (mensaje.dePersona) R.string.asistente_tu else R.string.asistente_kren)
        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (mensaje.dePersona) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            },
            border = if (mensaje.dePersona) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .widthIn(max = maxWidth * 0.85f)
                .semantics(mergeDescendants = true) {},
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!mensaje.dePersona) Kren(EstadoMascotaLogin.Reposo, Modifier.size(16.dp))
                    Text(quien, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Las respuestas traen precios y tasas: cifras tabulares como en el resto de la app.
                Text(mensaje.texto, style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"))
            }
        }
    }
}

@Composable
private fun Pensando() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Kren(EstadoMascotaLogin.Cargando, Modifier.size(28.dp))
        TextoSecundario(stringResource(R.string.asistente_pensando))
    }
}

/** El símbolo del login, decorativo aquí: el texto de al lado ya dice qué pasa. */
@Composable
private fun Kren(estado: EstadoMascotaLogin, modifier: Modifier) {
    SimboloKren(
        estado = estado,
        contrasenaVisible = false,
        intentoError = 0,
        avanceCorreo = 0f,
        largoContrasena = 0,
        mayusculas = false,
        modifier = modifier.clearAndSetSemantics {},
    )
}

private fun mensajeDe(r: ResultadoAsistente): Int = when (r) {
    ResultadoAsistente.SinConexion -> R.string.asistente_error_conexion
    ResultadoAsistente.SesionExpirada -> R.string.asistente_error_sesion
    ResultadoAsistente.Limite -> R.string.asistente_error_limite
    else -> R.string.asistente_error_servicio
}
