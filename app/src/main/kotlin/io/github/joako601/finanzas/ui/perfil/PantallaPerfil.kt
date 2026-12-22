package io.github.joako601.finanzas.ui.perfil

import io.github.joako601.finanzas.nube.componentes.cambioVertical
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Surface
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.platform.LocalContext
import androidx.annotation.StringRes
import io.github.joako601.finanzas.FinanzasApp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.nube.componentes.BotonPrincipal
import io.github.joako601.finanzas.nube.componentes.BotonSecundario
import io.github.joako601.finanzas.ui.componentes.IconoEnCirculo
import io.github.joako601.finanzas.ui.componentes.TarjetaFinanzas
import io.github.joako601.finanzas.nube.componentes.toqueTactil
import io.github.joako601.finanzas.ui.formatoDiaCorto
import io.github.joako601.finanzas.ui.hoy
import io.github.joako601.finanzas.ui.respaldo.DialogoNuevoRespaldo
import io.github.joako601.finanzas.ui.respaldo.DialogoRestaurar
import io.github.joako601.finanzas.ui.respaldo.EstadoRespaldo
import io.github.joako601.finanzas.ui.respaldo.Progreso
import io.github.joako601.finanzas.ui.respaldo.RespaldoViewModel
import io.github.joako601.finanzas.ui.tarjetas.recordarAvisos
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import io.github.joako601.finanzas.ui.componentes.Insignia

/** Un respaldo de hasta un mes se muestra en verde; más viejo, en color de aviso. */
private const val DIAS_RESPALDO_RECIENTE = 30

/** Pantallas que se abren desde una fila de "Ajustes" del Perfil. */
enum class SubpantallaPerfil { NINGUNA, CUENTAS, CATEGORIAS, PRIVACIDAD, APARIENCIA, AVISOS, RESPALDO, EXPORTAR, ACERCA, LECTURA_BANCOS }

/**
 * Pestaña 4 ("Perfil"): encabezado con la cuenta (si la hay) y una lista de ajustes a la que
 * se pueden sumar filas: respaldo cifrado, exportación CSV, recordatorios y, con sesión en la
 * distribución nube, catálogo y cerrar sesión (D-018, D-020).
 *
 * @param cuenta datos de la cuenta nube.
 * @param subpantalla subpantalla abierta; vive en el contenedor para que el aviso de respaldo
 *   de Inicio pueda abrir Respaldo directo.
 */
@Composable
fun PantallaPerfil(
    cuenta: CuentaPerfil,
    subpantalla: SubpantallaPerfil,
    onSubpantalla: (SubpantallaPerfil) -> Unit,
    viewModel: RespaldoViewModel = viewModel(factory = RespaldoViewModel.Fabrica),
    margenInferiorExtra: Dp = 0.dp,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val nuevo by viewModel.nuevo.collectAsStateWithLifecycle()
    val porRestaurar by viewModel.porRestaurar.collectAsStateWithLifecycle()
    var fechaDeHoy by remember { mutableStateOf(hoy()) }
    val libre = estado.tarea == null

    LifecycleResumeEffect(Unit) {
        fechaDeHoy = hoy()
        onPauseOrDispose { }
    }

    val destinoRespaldo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
        viewModel.guardarRespaldo(it?.toString())
    }
    val destinoCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) {
        viewModel.exportarCsv(it?.toString())
    }
    val origenRespaldo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        viewModel.elegirParaRestaurar(it?.toString())
    }

    // Respaldo y Exportar comparten el ViewModel: el aviso de una no debe aparecer en la otra.
    LaunchedEffect(subpantalla) { viewModel.limpiarAviso() }

    // Registrado después del de ContenedorPrincipal: Atrás cierra primero la subpantalla.
    // La lectura de bancos se abre desde Privacidad o desde la tarjeta "Bancos" de la raíz:
    // Atrás regresa a donde se abrió.
    var origenLectura by rememberSaveable { mutableStateOf(SubpantallaPerfil.PRIVACIDAD) }
    val abrirLectura = { origen: SubpantallaPerfil ->
        origenLectura = origen
        onSubpantalla(SubpantallaPerfil.LECTURA_BANCOS)
    }
    val volver = {
        onSubpantalla(if (subpantalla == SubpantallaPerfil.LECTURA_BANCOS) origenLectura else SubpantallaPerfil.NINGUNA)
    }
    BackHandler(enabled = subpantalla != SubpantallaPerfil.NINGUNA, onBack = volver)

    val desplazamientoPx = with(LocalDensity.current) { 24.dp.roundToPx() }

    AnimatedContent(
        targetState = subpantalla,
        transitionSpec = { cambioVertical(adelante = targetState.ordinal >= initialState.ordinal, desplazamientoPx) },
        label = "subpantallaPerfil",
    ) { actual ->
        when (actual) {
            SubpantallaPerfil.NINGUNA -> RaizPerfil(
                cuenta = cuenta,
                ultimoRespaldo = estado.ultimo,
                fechaDeHoy = fechaDeHoy,
                onSubpantalla = { if (it == SubpantallaPerfil.LECTURA_BANCOS) abrirLectura(SubpantallaPerfil.NINGUNA) else onSubpantalla(it) },
                margenInferiorExtra = margenInferiorExtra,
            )

            SubpantallaPerfil.RESPALDO -> Subpantalla(
                titulo = stringResource(R.string.respaldo_cifrado),
                estado = estado,
                onVolver = volver,
                margenInferiorExtra = margenInferiorExtra,
            ) { Grupo(titulo = null) {
                val ultimo = estado.ultimo
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnilloRespaldo(ultimo?.daysUntil(fechaDeHoy))
                    Spacer(Modifier.width(16.dp))
                    if (ultimo != null) {
                        Text(
                            text = stringResource(R.string.ultimo_respaldo, ultimo.formatoDiaCorto(fechaDeHoy)),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.sin_respaldo),
                            style = MaterialTheme.typography.titleMedium,
                            color = TemaFinanzas.colores.aviso,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.explicacion_respaldo),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BotonPrincipal(
                    texto = stringResource(R.string.crear_respaldo),
                    onClick = viewModel::abrirNuevoRespaldo,
                    habilitado = libre,
                )
                BotonSecundario(
                    texto = stringResource(R.string.restaurar_respaldo),
                    onClick = { origenRespaldo.launch(arrayOf("*/*")) },
                    habilitado = libre,
                )
            } }

            SubpantallaPerfil.CUENTAS -> Subpantalla(
                titulo = stringResource(R.string.perfil_cuentas),
                estado = estado,
                onVolver = volver,
                margenInferiorExtra = margenInferiorExtra,
            ) { ContenidoCuentas() }

            SubpantallaPerfil.CATEGORIAS -> Subpantalla(
                titulo = stringResource(R.string.perfil_categorias),
                estado = estado,
                onVolver = volver,
                margenInferiorExtra = margenInferiorExtra,
            ) { ContenidoCategorias() }

            SubpantallaPerfil.APARIENCIA -> Subpantalla(
                titulo = stringResource(R.string.perfil_apariencia),
                estado = estado,
                onVolver = volver,
                margenInferiorExtra = margenInferiorExtra,
            ) { ContenidoApariencia() }

            SubpantallaPerfil.AVISOS -> Subpantalla(
                titulo = stringResource(R.string.perfil_recordatorios),
                estado = estado,
                onVolver = volver,
                margenInferiorExtra = margenInferiorExtra,
            ) { ContenidoAvisos() }

            SubpantallaPerfil.PRIVACIDAD -> Subpantalla(
                titulo = stringResource(R.string.perfil_privacidad),
                estado = estado,
                onVolver = volver,
                margenInferiorExtra = margenInferiorExtra,
            ) { ContenidoPrivacidad(onLecturaBancos = { abrirLectura(SubpantallaPerfil.PRIVACIDAD) }) }

            SubpantallaPerfil.LECTURA_BANCOS -> Subpantalla(
                titulo = stringResource(R.string.lectura_bancos_titulo),
                estado = estado,
                onVolver = volver,
                margenInferiorExtra = margenInferiorExtra,
            ) { ContenidoLecturaBancos() }

            SubpantallaPerfil.ACERCA -> Subpantalla(
                titulo = stringResource(R.string.perfil_acerca),
                estado = estado,
                onVolver = volver,
                margenInferiorExtra = margenInferiorExtra,
            ) { ContenidoAcerca(uid = cuenta.uid) }

            SubpantallaPerfil.EXPORTAR -> Subpantalla(
                titulo = stringResource(R.string.exportar_csv),
                estado = estado,
                onVolver = volver,
                margenInferiorExtra = margenInferiorExtra,
            ) { Grupo(titulo = null) {
                Text(
                    text = stringResource(R.string.explicacion_csv),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BotonSecundario(
                    texto = stringResource(R.string.exportar_movimientos),
                    onClick = { destinoCsv.launch("kren-movimientos-${hoy()}.csv") },
                    habilitado = libre,
                )
            } }
        }
    }

    nuevo?.let { actual ->
        DialogoNuevoRespaldo(
            nuevo = actual,
            onEditar = viewModel::editarNuevo,
            onContinuar = { if (viewModel.validarNuevo()) destinoRespaldo.launch("kren-${hoy()}.respaldo") },
            onCerrar = viewModel::cerrarNuevo,
        )
    }

    porRestaurar?.let { actual ->
        DialogoRestaurar(
            porRestaurar = actual,
            onEditar = viewModel::editarRestaurar,
            onConfirmar = viewModel::confirmarRestaurar,
            onCerrar = viewModel::cerrarRestaurar,
        )
    }
}

@Composable
private fun RaizPerfil(
    cuenta: CuentaPerfil,
    ultimoRespaldo: LocalDate?,
    fechaDeHoy: LocalDate,
    onSubpantalla: (SubpantallaPerfil) -> Unit,
    margenInferiorExtra: Dp,
) {
    val avisos = recordarAvisos()
    val contexto = LocalContext.current
    val lectura = remember { (contexto.applicationContext as FinanzasApp).contenedor.preferenciasLectura }
    // El acceso a notificaciones se da o se quita en Ajustes de Android: se vuelve a leer al regresar.
    var lecturaActiva by remember { mutableStateOf(lectura.accesoConcedido()) }
    LifecycleResumeEffect(Unit) {
        lecturaActiva = lectura.accesoConcedido()
        onPauseOrDispose { }
    }
    val respaldoReciente = ultimoRespaldo != null && ultimoRespaldo.daysUntil(fechaDeHoy) <= DIAS_RESPALDO_RECIENTE

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { margenes ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = margenes.calculateTopPadding())
                .consumeWindowInsets(margenes),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        top = 20.dp,
                        bottom = margenes.calculateBottomPadding() + margenInferiorExtra + 28.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Text(
                    text = stringResource(R.string.nav_perfil),
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.semantics { heading() },
                )
                GafeteCuenta(cuenta)

                Column {
                    TituloGrupo(R.string.perfil_estado_kren)
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TarjetaEstado(
                            etiqueta = R.string.perfil_estado_respaldo,
                            // La fecha real en lugar de un "Al día" perpetuo; pasa a aviso si tiene más de 30 días.
                            valor = ultimoRespaldo?.formatoDiaCorto(fechaDeHoy) ?: stringResource(R.string.perfil_estado_pendiente),
                            color = if (respaldoReciente) TemaFinanzas.colores.ingreso else TemaFinanzas.colores.aviso,
                            onClick = { onSubpantalla(SubpantallaPerfil.RESPALDO) },
                        )
                        TarjetaEstado(
                            etiqueta = R.string.perfil_estado_avisos,
                            valor = stringResource(if (avisos.activos) R.string.perfil_avisos_activos else R.string.perfil_avisos_inactivos),
                            color = if (avisos.activos) TemaFinanzas.colores.ingreso else TemaFinanzas.colores.aviso,
                            onClick = { onSubpantalla(SubpantallaPerfil.AVISOS) },
                        )
                        TarjetaEstado(
                            etiqueta = R.string.perfil_estado_bancos,
                            valor = stringResource(if (lecturaActiva) R.string.lectura_bancos_insignia_activa else R.string.lectura_bancos_insignia_inactiva),
                            color = if (lecturaActiva) TemaFinanzas.colores.ingreso else MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { onSubpantalla(SubpantallaPerfil.LECTURA_BANCOS) },
                        )
                    }
                }

                Grupo(R.string.perfil_grupo_dinero, filas = true) {
                    FilaAjuste(
                        icono = R.drawable.ic_cat_tarjeta,
                        titulo = stringResource(R.string.perfil_cuentas),
                        onClick = { onSubpantalla(SubpantallaPerfil.CUENTAS) },
                    )
                    FilaAjuste(
                        icono = R.drawable.ic_cat_otros,
                        titulo = stringResource(R.string.perfil_categorias),
                        onClick = { onSubpantalla(SubpantallaPerfil.CATEGORIAS) },
                        conDivisor = false,
                    )
                }
                Grupo(R.string.perfil_grupo_kren, filas = true) {
                    FilaAjuste(
                        icono = R.drawable.ic_ojo,
                        titulo = stringResource(R.string.perfil_apariencia),
                        onClick = { onSubpantalla(SubpantallaPerfil.APARIENCIA) },
                    )
                    FilaAjuste(
                        icono = R.drawable.ic_avisos,
                        titulo = stringResource(R.string.perfil_recordatorios),
                        onClick = { onSubpantalla(SubpantallaPerfil.AVISOS) },
                        conDivisor = false,
                    )
                }
                Grupo(R.string.perfil_grupo_seguridad, filas = true) {
                    FilaAjuste(
                        icono = R.drawable.ic_candado,
                        titulo = stringResource(R.string.perfil_privacidad),
                        onClick = { onSubpantalla(SubpantallaPerfil.PRIVACIDAD) },
                    )
                    FilaAjuste(
                        icono = R.drawable.ic_respaldo,
                        titulo = stringResource(R.string.respaldo_cifrado),
                        onClick = { onSubpantalla(SubpantallaPerfil.RESPALDO) },
                    )
                    FilaAjuste(
                        icono = R.drawable.ic_exportar,
                        titulo = stringResource(R.string.perfil_exportar),
                        onClick = { onSubpantalla(SubpantallaPerfil.EXPORTAR) },
                        conDivisor = false,
                    )
                }
                Grupo(titulo = null, filas = true) {
                    FilaAjuste(
                        icono = R.drawable.ic_info,
                        titulo = stringResource(R.string.perfil_acerca),
                        onClick = { onSubpantalla(SubpantallaPerfil.ACERCA) },
                        conDivisor = cuenta.conSesion,
                    )
                    if (cuenta.conSesion) {
                        FilaAjuste(
                            icono = R.drawable.ic_salir,
                            titulo = stringResource(R.string.perfil_cerrar_sesion),
                            conFlecha = false,
                            conDivisor = false,
                            onClick = cuenta.onCerrarSesion,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Gafete de la cuenta en tinta (papel en modo oscuro): avatar, nombre, correo y fecha de alta.
 * Sin sesión en la nube es el botón para entrar; con sesión solo informa.
 */
@Composable
private fun GafeteCuenta(cuenta: CuentaPerfil) {
    val conSesion = cuenta.conSesion
    val titulo = if (conSesion) cuenta.nombreVisible.ifEmpty { stringResource(R.string.perfil_tu_cuenta) } else stringResource(R.string.perfil_sin_sesion_titulo)
    val texto = if (conSesion) cuenta.correo.orEmpty() else stringResource(R.string.perfil_sin_sesion_texto)
    val onClick = if (!conSesion) cuenta.onEntrar else null
    val interaccion = remember { MutableInteractionSource() }
    val tinta = MaterialTheme.colorScheme.primary
    val papel = MaterialTheme.colorScheme.onPrimary

    Surface(
        color = tinta,
        contentColor = papel,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .toqueTactil(interaccion)
                        .clickable(interactionSource = interaccion, indication = null, role = Role.Button, onClick = onClick)
                } else {
                    // Sin acción, TalkBack lee nombre, correo y alta de una vez.
                    Modifier.semantics(mergeDescendants = true) { }
                },
            ),
    ) {
        Box {
            // El logo como marca de agua, recortado por la tarjeta: decorativo.
            Box(Modifier.matchParentSize()) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_frente),
                    contentDescription = null,
                    tint = papel.copy(alpha = 0.12f),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .offset(x = 72.dp)
                        .requiredSize(220.dp),
                )
            }
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when {
                        conSesion && cuenta.foto != null -> Image(
                            bitmap = cuenta.foto,
                            // Decorativo: el nombre ya está escrito al lado.
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape),
                        )
                        conSesion && cuenta.inicial.isNotEmpty() -> Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(papel)
                                .clearAndSetSemantics { },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(cuenta.inicial, style = MaterialTheme.typography.headlineSmall, color = tinta)
                        }
                        else -> IconoEnCirculo(icono = R.drawable.ic_perfil, tamano = 56.dp, fondo = papel, tinte = tinta)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(titulo, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            texto,
                            style = MaterialTheme.typography.bodyMedium,
                            color = papel.copy(alpha = 0.72f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (onClick != null) {
                        Icon(painterResource(R.drawable.ic_flecha_derecha), contentDescription = null)
                    }
                }
                cuenta.creadaEnMs?.takeIf { conSesion }?.let { ms ->
                    HorizontalDivider(color = papel.copy(alpha = 0.18f))
                    Column {
                        Text(
                            stringResource(R.string.perfil_gafete_desde),
                            style = MaterialTheme.typography.labelSmall,
                            color = papel.copy(alpha = 0.66f),
                        )
                        Text(formatoFechaLarga(ms), style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"))
                    }
                }
            }
        }
    }
}

/** Un dato del estado de Kren (respaldo, avisos, bancos) que abre su ajuste. */
@Composable
private fun RowScope.TarjetaEstado(@StringRes etiqueta: Int, valor: String, color: Color, onClick: () -> Unit) {
    val interaccion = remember { MutableInteractionSource() }
    TarjetaFinanzas(
        Modifier
            .weight(1f)
            .fillMaxHeight()
            .toqueTactil(interaccion)
            .clip(MaterialTheme.shapes.large)
            .clickable(interactionSource = interaccion, indication = null, role = Role.Button, onClick = onClick),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(etiqueta), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(valor, style = MaterialTheme.typography.titleMedium, color = color)
        }
    }
}

/**
 * Bloque de ajustes: título corto y una tarjeta. Con [filas], las filas llevan su propio aire
 * y divisor; sin él, el contenido (textos y botones) va con margen y separación.
 */
@Composable
internal fun Grupo(@StringRes titulo: Int?, filas: Boolean = false, contenido: @Composable ColumnScope.() -> Unit) {
    Column {
        if (titulo != null) TituloGrupo(titulo)
        TarjetaFinanzas(Modifier.fillMaxWidth()) {
            Column(
                modifier = if (filas) Modifier.padding(horizontal = 16.dp) else Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(if (filas) 0.dp else 12.dp),
                content = contenido,
            )
        }
    }
}

@Composable
internal fun TituloGrupo(@StringRes titulo: Int) {
    Text(
        stringResource(titulo),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .padding(start = 4.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

private val FORMATO_FECHA_LARGA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("es-MX"))

private fun formatoFechaLarga(epochMs: Long): String =
    Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(FORMATO_FECHA_LARGA)

/**
 * Fila de ajuste tipo lista: ícono, título, estado opcional y flecha. Toda la fila es el
 * botón (≥ 56 dp), con divisor `outlineVariant` debajo.
 */
@Composable
internal fun FilaAjuste(
    @DrawableRes icono: Int,
    titulo: String,
    onClick: () -> Unit,
    estado: String? = null,
    colorEstado: Color = Color.Unspecified,
    etiquetaAccion: String? = null,
    conFlecha: Boolean = true,
    conDivisor: Boolean = true,
) {
    val interaccion = remember { MutableInteractionSource() }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toqueTactil(interaccion)
                .clickable(
                    interactionSource = interaccion,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = etiquetaAccion,
                    onClick = onClick,
                )
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconoEnCirculo(icono = icono, tamano = 36.dp)
            Spacer(Modifier.width(14.dp))
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (estado != null) {
                Spacer(Modifier.width(8.dp))
                Insignia(texto = estado, color = colorEstado)
            }
            if (conFlecha) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_flecha_derecha),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (conDivisor) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * Subpantalla de un ajuste: "Volver", título grande, progreso/aviso del respaldo y el contenido,
 * que arma sus propios bloques con [Grupo].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Subpantalla(
    titulo: String,
    estado: EstadoRespaldo,
    onVolver: () -> Unit,
    margenInferiorExtra: Dp,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(
                            painter = painterResource(R.drawable.ic_volver),
                            contentDescription = stringResource(R.string.perfil_volver),
                        )
                    }
                },
                title = {},
            )
        },
    ) { margenes ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = margenes.calculateTopPadding())
                .consumeWindowInsets(margenes),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = 20.dp,
                        end = 20.dp,
                        bottom = margenes.calculateBottomPadding() + margenInferiorExtra + 28.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.semantics { heading() },
                )
                // Envuelto en TarjetaFinanzas (surfaceContainerLowest) para contraste WCAG AA en errores.
                if (estado.tarea != null || estado.aviso != null) {
                    TarjetaFinanzas(Modifier.fillMaxWidth()) {
                        Box(Modifier.padding(16.dp)) {
                            Progreso(estado)
                        }
                    }
                }
                contenido()
            }
        }
    }
}

/** Días desde el último respaldo: el anillo se llena hacia el mes y pasa a aviso después. */
@Composable
internal fun AnilloRespaldo(dias: Int?, modifier: Modifier = Modifier) {
    val color = if (dias != null && dias <= DIAS_RESPALDO_RECIENTE) TemaFinanzas.colores.ingreso else TemaFinanzas.colores.aviso
    // Decorativo: la fecha escrita al lado dice lo mismo.
    Box(modifier.size(64.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { ((dias ?: DIAS_RESPALDO_RECIENTE).toFloat() / DIAS_RESPALDO_RECIENTE).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxSize(),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeWidth = 5.dp,
        )
        Icon(painterResource(R.drawable.ic_respaldo), contentDescription = null, tint = color)
    }
}

