package io.github.joako601.finanzas.nube.mercado

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.joako601.finanzas.core.domain.mercado.UsoPropio
import io.github.joako601.finanzas.nube.ContenedorNube
import io.github.joako601.finanzas.nube.R
import io.github.joako601.finanzas.nube.catalogo.PantallaAdminCatalogo
import io.github.joako601.finanzas.nube.catalogo.TarjetaProductoFinanciero
import io.github.joako601.finanzas.nube.componentes.ColoresSemanticosNube
import io.github.joako601.finanzas.nube.componentes.IconoAlerta
import io.github.joako601.finanzas.nube.componentes.toqueTactil
import io.github.joako601.finanzas.nube.divisas.TipoCambio
import io.github.joako601.finanzas.nube.divisas.formatearMontoDivisa
import io.github.joako601.finanzas.nube.divisas.formatearTasaDivisa
import io.github.joako601.finanzas.nube.voz.AvisoDictado
import io.github.joako601.finanzas.nube.voz.EstadoDictado
import io.github.joako601.finanzas.nube.voz.rememberDictadoLocal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class VistaMercado(val etiquetaRes: Int) {
    DIVISAS(R.string.mercado_vista_divisas),
    INDICADORES(R.string.mercado_vista_indicadores),
    CATALOGO(R.string.mercado_vista_catalogo),
}

private const val DIA_MS = 24 * 60 * 60 * 1000L

/**
 * Pestaña Mercado (5.ª pestaña de la distribución nube). Muestra lo último guardado al
 * instante; actualizar (botón o deslizar hacia abajo) reemplaza los datos sin vaciar la
 * pantalla. Si no hay red, todo sigue a la vista con un aviso de antigüedad.
 *
 * @param margenInferior espacio que ocupa la barra de pestañas flotante.
 * @param onIniciarSesion abre el login cuando la sesión expiró.
 * @param usoPropio gasto y deuda con tarjetas calculados del libro del teléfono; `null` sin tarjetas.
 * @param montosOcultos modo discreto de la app: el comparador oculta los montos propios.
 * @param avisosActivos si la app puede mostrar notificaciones; sin ellas las alertas invitan a activarlas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaMercado(
    repositorio: RepositorioMercado,
    margenInferior: Dp,
    onIniciarSesion: () -> Unit,
    modifier: Modifier = Modifier,
    avisosActivos: Boolean = true,
    onActivarAvisos: () -> Unit = {},
    usoPropio: UsoPropio? = null,
    montosOcultos: Boolean = false,
) {
    val estado by repositorio.estado.collectAsStateWithLifecycle()
    val alcance = rememberCoroutineScope()
    var jalando by remember { mutableStateOf(false) }
    var vista by rememberSaveable { mutableStateOf(VistaMercado.DIVISAS) }
    // Reloj de minuto en minuto para que "hace X min" no se quede congelado.
    val ahora by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(60_000)
            value = System.currentTimeMillis()
        }
    }
    val actualizar: () -> Unit = {
        alcance.launch {
            jalando = true
            try {
                repositorio.sincronizar(forzar = true)
            } finally {
                jalando = false
            }
        }
    }
    val actual = estado
    val actualizando = when (actual) {
        is EstadoMercado.Datos -> actual.actualizando
        is EstadoMercado.Esperando -> actual.actualizando
        EstadoMercado.Oculto -> false
    }

    // Administración del catálogo: se pregunta el rol una vez por cuenta.
    val contexto = LocalContext.current
    val admin = remember { ContenedorNube.obtener(contexto).repositorioAdminCatalogo }
    val uid = (actual as? EstadoMercado.Datos)?.datos?.uid
    val esAdmin by produceState(false, uid) { value = uid != null && admin.esAdmin() }
    var administrando by rememberSaveable { mutableStateOf(false) }
    if (administrando && esAdmin && actual is EstadoMercado.Datos) {
        PantallaAdminCatalogo(
            productos = actual.datos.productos,
            repositorio = admin,
            margenInferior = margenInferior,
            onCambio = { repositorio.sincronizar(forzar = true) },
            onCerrar = { administrando = false },
        )
        return
    }

    PullToRefreshBox(
        isRefreshing = jalando && actualizando,
        onRefresh = actualizar,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .imePadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = margenInferior + 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "encabezado") {
                Encabezado(
                    recibidoEn = (actual as? EstadoMercado.Datos)?.datos?.recibidoEn,
                    actualizando = actualizando,
                    onActualizar = actualizar,
                )
            }
            when (actual) {
                EstadoMercado.Oculto -> Unit
                is EstadoMercado.Esperando -> item(key = "esperando") {
                    TarjetaEsperando(
                        conectado = actual.conectado,
                        servidorCaido = actual.servidorCaido,
                        actualizando = actualizando,
                        onActualizar = actualizar,
                    )
                }
                is EstadoMercado.Datos -> {
                    item(key = "aviso") {
                        AvisoEstado(actual, ahora, onIniciarSesion, onReintentar = actualizar)
                    }
                    item(key = "selector") {
                        SelectorVista(vista = vista, onCambiar = { vista = it })
                    }
                    when (vista) {
                        VistaMercado.DIVISAS -> {
                            vistaDivisas(actual.datos.cotizaciones, actual.conectado)
                            repositorio.alertas?.let { alertas ->
                                item(key = "alertas") {
                                    SeccionAlertas(alertas, actual.datos.cotizaciones, avisosActivos, onActivarAvisos)
                                }
                            }
                        }
                        VistaMercado.INDICADORES -> vistaIndicadores(actual.datos.indicadores)
                        VistaMercado.CATALOGO -> item(key = "catalogo") {
                            VistaCatalogo(
                                actual.datos,
                                usoPropio,
                                montosOcultos,
                                onAdministrar = if (esAdmin) ({ administrando = true }) else null,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Encabezado(recibidoEn: Long?, actualizando: Boolean, onActualizar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.mercado_titulo),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.semantics { heading() },
            )
            val subtitulo = when {
                actualizando -> stringResource(R.string.mercado_actualizando)
                recibidoEn != null -> textoActualizado(recibidoEn)
                else -> null
            }
            if (subtitulo != null) {
                Text(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall.tnum(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onActualizar, enabled = !actualizando, modifier = Modifier.size(48.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_actualizar),
                contentDescription = stringResource(R.string.mercado_actualizar),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun TarjetaEsperando(conectado: Boolean, servidorCaido: Boolean, actualizando: Boolean, onActualizar: () -> Unit) {
    // Sin internet pesa más: si el teléfono no tiene red, el servidor da igual.
    if (conectado && servidorCaido) {
        TarjetaServidorCaido(actualizando, onActualizar)
        return
    }
    Tarjeta(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text(stringResource(R.string.mercado_esperando_titulo), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(if (conectado) R.string.mercado_esperando_texto else R.string.mercado_esperando_sin_conexion),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BotonContorno(stringResource(R.string.mercado_boton_actualizar), enabled = !actualizando, onClick = onActualizar)
    }
}

/** Primera carga sin respuesta del servidor: ícono, explicación y Reintentar como acción principal. */
@Composable
private fun TarjetaServidorCaido(actualizando: Boolean, onReintentar: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IconoServidorCaido(tamano = 64.dp)
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.mercado_servidor_caido_titulo),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.mercado_servidor_caido_texto),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(24.dp))
            val interaccion = remember { MutableInteractionSource() }
            Button(
                onClick = onReintentar,
                enabled = !actualizando,
                interactionSource = interaccion,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .toqueTactil(interaccion),
            ) {
                IconoReintentar(actualizando)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(if (actualizando) R.string.mercado_reintentando else R.string.mercado_reintentar),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/**
 * El servidor no respondió pero hay datos guardados: se siguen viendo abajo y esta tarjeta
 * dice desde cuándo, con Reintentar a todo lo ancho.
 */
@Composable
private fun TarjetaServidorCaidoConDatos(antiguedad: String, actualizando: Boolean, onReintentar: () -> Unit) {
    val colorError = MaterialTheme.colorScheme.error
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colorError.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, colorError.copy(alpha = 0.35f)),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconoServidorCaido(tamano = 44.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.mercado_servidor_caido_titulo),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.mercado_servidor_caido_guardados, antiguedad),
                        style = MaterialTheme.typography.bodyMedium.tnum(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val interaccion = remember { MutableInteractionSource() }
            OutlinedButton(
                onClick = onReintentar,
                enabled = !actualizando,
                interactionSource = interaccion,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .toqueTactil(interaccion),
            ) {
                IconoReintentar(actualizando)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(if (actualizando) R.string.mercado_reintentando else R.string.mercado_reintentar),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

/** Nube tachada en un círculo rojo suave: el servidor no respondió. */
@Composable
private fun IconoServidorCaido(tamano: Dp) {
    val colorError = MaterialTheme.colorScheme.error
    Box(
        modifier = Modifier
            .size(tamano)
            .background(colorError.copy(alpha = 0.12f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_nube_sin_conexion),
            contentDescription = null,
            tint = colorError,
            modifier = Modifier.size(tamano * 0.47f),
        )
    }
}

/** Flecha circular quieta, o girando mientras se reintenta. Usa el color del contenido del botón. */
@Composable
private fun IconoReintentar(actualizando: Boolean) {
    if (actualizando) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = LocalContentColor.current,
            strokeWidth = 2.dp,
        )
    } else {
        Icon(painterResource(R.drawable.ic_actualizar), contentDescription = null, modifier = Modifier.size(18.dp))
    }
}

/**
 * Un solo aviso a la vez, del más al menos importante: sesión expirada, sin conexión,
 * servidor no disponible (tarjeta propia con Reintentar) y datos viejos.
 */
@Composable
private fun AvisoEstado(estado: EstadoMercado.Datos, ahora: Long, onIniciarSesion: () -> Unit, onReintentar: () -> Unit) {
    val antiguedad = textoAntiguedad(ahora - estado.datos.recibidoEn)
    if (!estado.sesionExpirada && estado.conectado && estado.servidorCaido) {
        TarjetaServidorCaidoConDatos(antiguedad, estado.actualizando, onReintentar)
        return
    }
    val (texto, color) = when {
        estado.sesionExpirada -> stringResource(R.string.mercado_sesion_expirada) to MaterialTheme.colorScheme.error
        !estado.conectado -> stringResource(R.string.mercado_sin_conexion, antiguedad) to ColoresSemanticosNube.aviso()
        ahora - estado.datos.recibidoEn > DIA_MS ->
            stringResource(R.string.mercado_datos_viejos, antiguedad) to ColoresSemanticosNube.aviso()
        else -> return
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = color.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconoAlerta(tint = color)
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyMedium.tnum(),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (estado.sesionExpirada) {
                AccionAviso(stringResource(R.string.mercado_iniciar_sesion), onClick = onIniciarSesion)
            }
        }
    }
}

@Composable
private fun AccionAviso(texto: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Text(texto, style = MaterialTheme.typography.labelLarge)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorVista(vista: VistaMercado, onCambiar: (VistaMercado) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        VistaMercado.entries.forEach { opcion ->
            SegmentedButton(
                selected = opcion == vista,
                onClick = { onCambiar(opcion) },
                shape = SegmentedButtonDefaults.itemShape(opcion.ordinal, VistaMercado.entries.size),
                icon = {},
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(opcion.etiquetaRes), maxLines = 1)
            }
        }
    }
}

// --- Divisas ---

private fun LazyListScope.vistaDivisas(cotizaciones: List<TipoCambio>, conectado: Boolean) {
    item(key = "conversor") { TarjetaConversor(cotizaciones, conectado) }
    item(key = "cotizaciones") {
        Tarjeta {
            Text(
                text = stringResource(R.string.mercado_cotizaciones_titulo),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (cotizaciones.isEmpty()) {
                TextoSecundario(stringResource(R.string.mercado_sin_cotizaciones))
            }
            cotizaciones.forEachIndexed { i, c ->
                if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {},
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.mercado_cotizacion_fila, c.monedaBase, formatearTasaDivisa(c.tasa)),
                        style = MaterialTheme.typography.bodyLarge.tnum(),
                        modifier = Modifier.weight(1f),
                    )
                    Text(fechaCorta(c.fecha), style = MaterialTheme.typography.bodySmall.tnum(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaConversor(cotizaciones: List<TipoCambio>, conectado: Boolean) {
    var montoTexto by rememberSaveable { mutableStateOf("100") }
    var de by rememberSaveable { mutableStateOf("USD") }
    var a by rememberSaveable { mutableStateOf("MXN") }
    val monto = montoTexto.replace(",", "").toBigDecimalOrNull()?.takeIf { it.signum() >= 0 }
    val resultado = monto?.let { convertirLocal(it, de, a, cotizaciones) }
    val fechaTasa = cotizaciones.maxOfOrNull { it.fecha }

    Tarjeta {
        Text(
            text = stringResource(R.string.mercado_conversor_titulo),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        OutlinedTextField(
            value = montoTexto,
            onValueChange = { nuevo -> if (nuevo.length <= 15 && nuevo.all { it.isDigit() || it == '.' || it == ',' }) montoTexto = nuevo },
            label = { Text(stringResource(R.string.mercado_conversor_monto)) },
            singleLine = true,
            textStyle = MaterialTheme.typography.titleMedium.tnum(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
        )
        SelectorMoneda(stringResource(R.string.mercado_conversor_de), de) { de = it }
        SelectorMoneda(stringResource(R.string.mercado_conversor_a), a) { a = it }
        TextButton(
            onClick = { de = a.also { a = de } },
            modifier = Modifier.heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.mercado_conversor_invertir)) }
        Text(
            text = when {
                monto == null -> "—"
                resultado == null -> stringResource(R.string.mercado_conversor_sin_tasa)
                else -> formatearMontoDivisa(resultado, a)
            },
            style = if (resultado != null) {
                MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tnum()
            } else {
                MaterialTheme.typography.bodyMedium
            },
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (fechaTasa != null) {
            TextoSecundario(
                stringResource(
                    if (conectado) R.string.mercado_conversor_nota else R.string.mercado_conversor_nota_offline,
                    fechaCorta(fechaTasa),
                ),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SelectorMoneda(
    etiqueta: String,
    seleccionada: String,
    monedas: List<String> = MONEDAS_CONVERSOR,
    onElegir: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextoSecundario(etiqueta)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            monedas.forEach { moneda ->
                FilterChip(
                    selected = moneda == seleccionada,
                    onClick = { onElegir(moneda) },
                    label = { Text(moneda) },
                )
            }
        }
    }
}

// --- Indicadores ---

private fun LazyListScope.vistaIndicadores(indicadores: List<IndicadorEconomico>) {
    if (indicadores.isEmpty()) {
        item(key = "sin-indicadores") { Tarjeta { TextoSecundario(stringResource(R.string.mercado_sin_indicadores)) } }
        return
    }
    items(indicadores, key = { "indicador-${it.clave}" }) { indicador ->
        Tarjeta(Modifier.semantics(mergeDescendants = true) {}) {
            TextoSecundario(indicador.nombre)
            Text(
                text = "${indicador.valor.toPlainString()} ${indicador.unidad}",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold).tnum(),
            )
            Text(
                text = stringResource(R.string.mercado_indicador_meta, fechaCorta(indicador.fecha), indicador.fuente),
                style = MaterialTheme.typography.bodySmall.tnum(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// --- Catálogo ---

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VistaCatalogo(datos: DatosMercado, uso: UsoPropio?, montosOcultos: Boolean, onAdministrar: (() -> Unit)?) {
    var filtros by rememberSaveable(stateSaver = GUARDAR_FILTROS) { mutableStateOf(FiltrosCatalogo()) }
    var comparando by rememberSaveable { mutableStateOf(false) }
    val comparables = remember(datos.productos) { productosParaComparar(datos.productos) }
    val categorias = remember(datos.productos) { datos.productos.map { it.categoria }.distinct() }
    val entidades = remember(datos.productos) { datos.productos.map { it.entidad }.distinct() }
    val visibles = remember(datos.productos, filtros) { datos.productos.filter(filtros::acepta) }
    val dictado = rememberDictadoLocal { frase -> filtros = interpretarBusqueda(frase, categorias, entidades) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (onAdministrar != null) {
            BotonContorno(stringResource(R.string.admin_entrar), enabled = true, onClick = onAdministrar)
        }
        if (datos.productos.isEmpty()) {
            Tarjeta { TextoSecundario(stringResource(R.string.mercado_sin_productos)) }
            return@Column
        }
        if (uso != null && comparables.isNotEmpty()) {
            Tarjeta {
                Text(
                    stringResource(R.string.comparador_titulo),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                )
                TextoSecundario(stringResource(R.string.comparador_invitacion))
                BotonContorno(stringResource(R.string.comparador_abrir), enabled = true) { comparando = true }
            }
            if (comparando) {
                HojaComparador(comparables, uso, montosOcultos, onCerrar = { comparando = false })
            }
        }
        OutlinedTextField(
            value = filtros.texto,
            onValueChange = { if (it.length <= 60) filtros = filtros.copy(texto = it) },
            label = { Text(stringResource(R.string.mercado_buscar)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_buscar), contentDescription = null) },
            trailingIcon = if (filtros.texto.isEmpty() && !dictado.disponible) null else {
                {
                    Row {
                        if (filtros.texto.isNotEmpty()) {
                            IconButton(onClick = { filtros = filtros.copy(texto = "") }) {
                                Icon(painterResource(R.drawable.ic_cerrar), contentDescription = stringResource(R.string.mercado_buscar_limpiar))
                            }
                        }
                        if (dictado.disponible) {
                            val escuchando = dictado.estado == EstadoDictado.ESCUCHANDO
                            IconButton(onClick = dictado::alternar) {
                                Icon(
                                    painterResource(R.drawable.ic_microfono),
                                    contentDescription = stringResource(if (escuchando) R.string.voz_detener else R.string.voz_buscar),
                                    tint = if (escuchando) MaterialTheme.colorScheme.primary else LocalContentColor.current,
                                )
                            }
                        }
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
        )
        AvisoDictado(dictado)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filtros.categoria == null,
                onClick = { filtros = filtros.copy(categoria = null) },
                label = { Text(stringResource(R.string.mercado_categoria_todas)) },
            )
            categorias.forEach { c ->
                FilterChip(selected = c == filtros.categoria, onClick = { filtros = filtros.copy(categoria = c) }, label = { Text(c) })
            }
        }
        if (filtros.tieneExtras) {
            FiltradoPor(filtros, onQuitar = { filtros = filtros.sinExtras() })
        }
        if (visibles.isEmpty()) {
            Tarjeta { TextoSecundario(stringResource(R.string.mercado_sin_resultados)) }
        }
        visibles.forEach { TarjetaProductoFinanciero(it) }
    }
}

/** Filtros que solo pone la voz (banco, costo, verificados), con ✕ para quitarlos. */
@Composable
private fun FiltradoPor(filtros: FiltrosCatalogo, onQuitar: () -> Unit) {
    val partes = listOfNotNull(
        filtros.entidad,
        filtros.costoMaximo?.let { stringResource(R.string.voz_hasta, "%,d".format(Locale.US, it)) },
        if (filtros.soloSinCosto) stringResource(R.string.voz_sin_costo) else null,
        if (filtros.soloVerificados) stringResource(R.string.voz_verificados) else null,
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.voz_filtrado_por, partes.joinToString(" · ")),
            style = MaterialTheme.typography.bodyMedium.tnum(),
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onQuitar) {
            Icon(painterResource(R.drawable.ic_cerrar), contentDescription = stringResource(R.string.voz_quitar_filtros))
        }
    }
}

private val GUARDAR_FILTROS = listSaver<FiltrosCatalogo, Any?>(
    save = { listOf(it.texto, it.categoria, it.entidad, it.costoMaximo, it.soloSinCosto, it.soloVerificados) },
    restore = { FiltrosCatalogo(it[0] as String, it[1] as String?, it[2] as String?, it[3] as Long?, it[4] as Boolean, it[5] as Boolean) },
)

/** Sin distinguir mayúsculas ni acentos: "credito" encuentra "Crédito". */
internal fun coincideBusqueda(nombre: String, busqueda: String): Boolean {
    val buscado = sinAcentos(busqueda.trim())
    return buscado.isEmpty() || sinAcentos(nombre).contains(buscado)
}

internal fun sinAcentos(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(MARCAS_DIACRITICAS, "").lowercase(Locale.ROOT)

private val MARCAS_DIACRITICAS = Regex("\\p{Mn}+")

// --- Piezas comunes ---

/** `TarjetaFinanzas` de la app: plana, borde 1 dp, radio 20 dp, padding 20 dp. */
@Composable
internal fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { contenido() }
    }
}

@Composable
internal fun BotonContorno(texto: String, enabled: Boolean, onClick: () -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaccion,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toqueTactil(interaccion),
    ) { Text(texto) }
}

@Composable
internal fun TextoSecundario(texto: String) {
    Text(texto, style = MaterialTheme.typography.bodySmall.tnum(), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

internal fun TextStyle.tnum(): TextStyle = copy(fontFeatureSettings = "tnum")

private val localeMx = Locale.forLanguageTag("es-MX")
private val formatoDia = DateTimeFormatter.ofPattern("d MMM", localeMx)
private val formatoHora = DateTimeFormatter.ofPattern("HH:mm", localeMx)

/** `2026-11-26` → `26 nov`; si no es una fecha ISO se muestra tal cual. */
private fun fechaCorta(iso: String): String =
    runCatching { LocalDate.parse(iso).format(formatoDia).removeSuffix(".") }.getOrDefault(iso)

@Composable
private fun textoActualizado(recibidoEn: Long): String {
    val zona = ZoneId.systemDefault()
    val momento = Instant.ofEpochMilli(recibidoEn).atZone(zona)
    val dia = if (momento.toLocalDate() == LocalDate.now(zona)) {
        stringResource(R.string.mercado_hoy)
    } else {
        momento.format(formatoDia).removeSuffix(".")
    }
    return stringResource(R.string.mercado_actualizado, dia, momento.format(formatoHora))
}

@Composable
private fun textoAntiguedad(ms: Long): String {
    val minutos = (ms / 60_000).coerceAtLeast(0)
    return when {
        minutos < 60 -> stringResource(R.string.mercado_hace_min, minutos.toInt())
        minutos < 24 * 60 -> stringResource(R.string.mercado_hace_horas, (minutos / 60).toInt())
        else -> stringResource(R.string.mercado_hace_dias, (minutos / (24 * 60)).toInt())
    }
}
