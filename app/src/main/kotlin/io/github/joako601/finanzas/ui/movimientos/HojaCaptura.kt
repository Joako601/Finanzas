package io.github.joako601.finanzas.ui.movimientos

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.mercado.CalculadoraMsi
import io.github.joako601.finanzas.core.voz.AvisoDictado
import io.github.joako601.finanzas.core.voz.BotonMicrofono
import io.github.joako601.finanzas.core.voz.EstadoDictado
import io.github.joako601.finanzas.core.voz.rememberDictadoLocal
import io.github.joako601.finanzas.nube.componentes.BotonPrincipal
import io.github.joako601.finanzas.ui.escaneo.Lectura
import io.github.joako601.finanzas.ui.escaneo.rememberEscaner
import io.github.joako601.finanzas.ui.componentes.CalendarioSemana
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.componentes.iconoDeCategoria
import io.github.joako601.finanzas.nube.componentes.rememberAnimacionesDesactivadas
import io.github.joako601.finanzas.nube.componentes.toqueTactil
import io.github.joako601.finanzas.ui.tarjetas.comoPorcentaje
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import kotlinx.datetime.LocalDate
import io.github.joako601.finanzas.ui.componentes.ErrorAlGuardar

private const val CATEGORIAS_VISIBLES_INICIALES = 7
private const val COLUMNAS_CATEGORIAS = 4

/** Todas las acciones del formulario agrupadas, para no pasar ocho lambdas sueltas. */
class AccionesCaptura(
    val cambiarClase: (ClaseRegistro) -> Unit,
    val cambiarMonto: (String) -> Unit,
    val elegirCategoria: (CuentaId) -> Unit,
    val elegirCuenta: (CuentaId) -> Unit,
    val cambiarFecha: (LocalDate) -> Unit,
    val cambiarNota: (String) -> Unit,
    val guardar: () -> Unit,
    val cerrar: () -> Unit,
    /** Permite crear una cuenta de efectivo/débito sin salir de la hoja en el Día 0. */
    val agregarCuenta: (() -> Unit)? = null,
    /** Solo al editar un movimiento guardado: pide confirmación antes de borrarlo. */
    val eliminar: (() -> Unit)? = null,
    /** Plazo a meses sin intereses; `null` = de contado (D-022). */
    val elegirMeses: (Int?) -> Unit = {},
    /** Llena la hoja con una frase dictada; `false` si no entendió nada. Sin él no hay micrófono. */
    val dictar: ((String) -> Boolean)? = null,
    /** Solo al editar: abre una captura nueva igual, fechada hoy. */
    val repetirHoy: (() -> Unit)? = null,
    /** Llena la hoja con lo leído de un ticket o comprobante. Sin él no hay cámara. */
    val escanear: ((Lectura) -> Unit)? = null,
)

/**
 * Hoja inferior para capturar un gasto o un ingreso.
 *
 * Camino corto (la meta de "dos o tres toques"): tocar Registrar, escribir el monto
 * (el teclado numérico aparece solo), tocar la categoría y tocar Guardar. La cuenta
 * viene preseleccionada con la última usada y la fecha con hoy. Guardar queda fijo
 * sobre el teclado para no tener que deslizar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaCaptura(
    captura: Captura,
    categorias: List<Cuenta>,
    cuentas: List<Cuenta>,
    acciones: AccionesCaptura,
    avisoTope: AvisoTope? = null,
    /** CETES 28 de Mercado; sin él no se muestra la estimación de MSI. */
    tasaReferencia: Double? = null,
) {
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val foco = remember { FocusRequester() }
    val sinAnimaciones = rememberAnimacionesDesactivadas()
    val dictado = rememberDictadoLocal { acciones.dictar?.invoke(it) ?: false }
    var falloEscaneo by remember { mutableStateOf(false) }
    val escaner = rememberEscaner(
        onLeido = { falloEscaneo = false; acciones.escanear?.invoke(it) },
        onFallo = { falloEscaneo = true },
    )

    ModalBottomSheet(
        onDismissRequest = acciones.cerrar,
        sheetState = estadoHoja,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        // Dos zonas: el formulario se desplaza y el botón Guardar queda fijo abajo.
        // imePadding sube todo por encima del teclado, así Guardar nunca queda tapado.
        Column(Modifier.fillMaxWidth().imePadding()) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Al editar, el título lo dice; capturar uno nuevo sigue igual de corto.
                if (captura.editando != null) {
                    Text(
                        stringResource(R.string.editar_movimiento),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                CalendarioSemana(fecha = captura.fecha, onCambiar = acciones.cambiarFecha)
                val errorMonto = captura.errores.firstOrNull { it in ERRORES_MONTO }
                CampoMonto(
                    captura,
                    // Escribir el monto es tomar el control: la escucha se cancela y el panel se recoge.
                    onCambiarMonto = { texto ->
                        if (dictado.estado != EstadoDictado.INACTIVO) dictado.cancelar()
                        acciones.cambiarMonto(texto)
                    },
                    acciones,
                    foco,
                    errorMonto,
                    // Cada vez que el dictado llenó la hoja, el monto da un pequeño latido.
                    dictado.aciertos,
                    animar = !sinAnimaciones,
                ) {
                    if (acciones.dictar != null && dictado.disponible) {
                        BotonMicrofono(dictado, stringResource(R.string.captura_dictar))
                    }
                }
                AvisoDictado(dictado, stringResource(R.string.captura_dictar_ejemplo))
                avisoTope?.let { AvisoTopeCaptura(it) }

                SeccionCategorias(captura, categorias, acciones.elegirCategoria, animar = !sinAnimaciones)

                LineaCuentaYNota(captura, cuentas, acciones)

                // Meses sin intereses: solo en un gasto con tarjeta (D-022).
                if (captura.clase == ClaseRegistro.GASTO && cuentas.any { it.id == captura.cuentaId && it.tipo == TipoCuenta.PASIVO }) {
                    Seccion(titulo = stringResource(R.string.msi_plazo), error = null) {
                        (listOf(null) + Movimiento.PLAZOS_MSI).forEach { meses ->
                            FilterChip(
                                selected = captura.meses == meses,
                                onClick = { acciones.elegirMeses(meses) },
                                label = { Text(if (meses == null) stringResource(R.string.msi_contado) else stringResource(R.string.msi_n, meses)) },
                            )
                        }
                    }
                    LineaMsiCetes(captura, tasaReferencia)
                }

                if (falloEscaneo) {
                    Text(stringResource(R.string.escaneo_fallo), color = MaterialTheme.colorScheme.error)
                }
                ErrorAlGuardar(captura.errorAlGuardar)
            }

            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                acciones.eliminar?.let { eliminar ->
                    TextButton(
                        onClick = eliminar,
                        enabled = !captura.guardando,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.padding(end = 8.dp),
                    ) { Text(stringResource(R.string.eliminar)) }
                }
                acciones.repetirHoy?.let { repetir ->
                    TextButton(onClick = repetir, enabled = !captura.guardando, modifier = Modifier.padding(end = 8.dp)) {
                        Text(stringResource(R.string.repetir_hoy))
                    }
                }
                if (acciones.escanear != null) {
                    IconButton(onClick = escaner, enabled = !captura.guardando, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(painterResource(R.drawable.ic_camara), contentDescription = stringResource(R.string.captura_escanear))
                    }
                }
                val monto = montoDeCaptura(captura.montoTexto)
                BotonPrincipal(
                    texto = monto?.let { stringResource(R.string.guardar_monto, it.enPantalla()) } ?: stringResource(R.string.guardar),
                    onClick = acciones.guardar,
                    habilitado = !captura.guardando,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    // El monto es lo primero que se escribe: el cursor y el teclado aparecen ahí solos.
    // Al editar no: lo que se corrige puede ser la categoría, y el teclado la taparía.
    // Desde "Por voz" se escucha en vez de abrir el teclado (taparía el aviso); una sola vez
    // por apertura, aunque se gire el teléfono.
    var vozArrancada by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (captura.porVoz && dictado.disponible) {
            if (!vozArrancada) {
                vozArrancada = true
                dictado.alternar()
            }
        } else if (captura.editando == null) {
            foco.requestFocus()
        }
    }
}

/** Aviso discreto del tope: solo cerca del límite o al pasarlo; TalkBack lo lee al cambiar. */
@Composable
private fun AvisoTopeCaptura(aviso: AvisoTope) {
    Text(
        text = if (aviso.excedente != null) {
            stringResource(R.string.captura_tope_excede, aviso.excedente.formatear(), aviso.categoria)
        } else {
            stringResource(R.string.captura_tope_restante, aviso.restante?.formatear().orEmpty(), aviso.categoria)
        },
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = if (aviso.excedente != null) MaterialTheme.colorScheme.error else TemaFinanzas.colores.aviso,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Cuadrícula de íconos de 4 columnas: las primeras por uso y "Ver todas"; la elegida siempre se ve. */
@Composable
private fun SeccionCategorias(captura: Captura, categorias: List<Cuenta>, onElegir: (CuentaId) -> Unit, animar: Boolean) {
    var mostrarTodasCategorias by rememberSaveable(captura.clase) { mutableStateOf(false) }
    val hayMasCategorias = categorias.size > CATEGORIAS_VISIBLES_INICIALES
    val categoriasVisibles = remember(categorias, mostrarTodasCategorias, captura.categoriaId) {
        if (mostrarTodasCategorias) categorias else categoriasIniciales(categorias, captura.categoriaId)
    }
    val error = captura.errores.firstOrNull {
        it == ErrorRegistro.SIN_CATEGORIA || it == ErrorRegistro.CATEGORIA_NO_CORRESPONDE
    }
    // null es la celda "Ver todas / Ver menos".
    val celdas: List<Cuenta?> = categoriasVisibles + if (hayMasCategorias) listOf(null) else emptyList()

    Column(
        modifier = (if (animar) Modifier.animateContentSize(spring(dampingRatio = 0.88f, stiffness = 420f)) else Modifier)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        celdas.chunked(COLUMNAS_CATEGORIAS).forEach { fila ->
            Row(Modifier.fillMaxWidth()) {
                fila.forEach { categoria ->
                    val modificador = Modifier.weight(1f)
                    if (categoria == null) {
                        CeldaCategoria(
                            nombre = if (mostrarTodasCategorias) {
                                stringResource(R.string.ver_menos_categorias)
                            } else {
                                stringResource(R.string.ver_todas_categorias, categorias.size)
                            },
                            icono = null,
                            elegida = false,
                            onClick = { mostrarTodasCategorias = !mostrarTodasCategorias },
                            modifier = modificador,
                        )
                    } else {
                        CeldaCategoria(
                            nombre = categoria.nombre,
                            icono = iconoDeCategoria(categoria),
                            elegida = captura.categoriaId == categoria.id,
                            onClick = { onElegir(categoria.id) },
                            modifier = modificador,
                        )
                    }
                }
                repeat(COLUMNAS_CATEGORIAS - fila.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (error != null) {
            Text(textoError(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Ícono en círculo con el nombre abajo; la elegida va en negro, como el día del calendario. */
@Composable
private fun CeldaCategoria(nombre: String, icono: Int?, elegida: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val interaccion = remember { MutableInteractionSource() }
    val colores = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .toqueTactil(interaccion)
            .clip(MaterialTheme.shapes.medium)
            .then(
                if (icono == null) {
                    Modifier.clickable(interactionSource = interaccion, indication = null, role = Role.Button, onClick = onClick)
                } else {
                    Modifier.selectable(elegida, interactionSource = interaccion, indication = null, role = Role.RadioButton, onClick = onClick)
                },
            )
            .padding(vertical = 6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (elegida) colores.primary else TemaFinanzas.colores.fondoIcono),
        ) {
            if (icono != null) {
                Icon(
                    painterResource(icono),
                    contentDescription = null,
                    tint = if (elegida) colores.onPrimary else TemaFinanzas.colores.icono,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                Text("···", style = MaterialTheme.typography.titleMedium, color = TemaFinanzas.colores.icono)
            }
        }
        Text(
            nombre,
            style = MaterialTheme.typography.bodySmall,
            color = if (elegida) colores.onSurface else colores.onSurfaceVariant,
            fontWeight = if (elegida) FontWeight.SemiBold else null,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Las primeras [CATEGORIAS_VISIBLES_INICIALES] más la elegida, si quedó fuera. */
internal fun categoriasIniciales(categorias: List<Cuenta>, elegida: CuentaId?): List<Cuenta> {
    val iniciales = categorias.take(CATEGORIAS_VISIBLES_INICIALES)
    val seleccionada = elegida?.let { id -> categorias.firstOrNull { it.id == id } }
    return if (seleccionada != null && iniciales.none { it.id == seleccionada.id }) iniciales + seleccionada else iniciales
}

/** "Débito BBVA ▾ · Agregar nota": la cuenta abre un menú y la nota aparece al pedirla. */
@Composable
private fun LineaCuentaYNota(captura: Captura, cuentas: List<Cuenta>, acciones: AccionesCaptura) {
    var menuCuentas by remember { mutableStateOf(false) }
    val errorNota = captura.errores.firstOrNull { it == ErrorRegistro.NOTA_DEMASIADO_LARGA }
    var verNota by rememberSaveable { mutableStateOf(captura.nota.isNotEmpty()) }
    // Solo al tocar "Agregar nota" (no al editar uno con nota ni al girar): con el teclado
    // abierto el campo nace bajo el borde visible y parecía que no aparecía.
    var pedirFocoNota by remember { mutableStateOf(false) }
    val focoNota = remember { FocusRequester() }
    val traerNota = remember { BringIntoViewRequester() }
    LaunchedEffect(pedirFocoNota) {
        if (!pedirFocoNota) return@LaunchedEffect
        withFrameNanos { } // el campo recién apareció: sin un cuadro no tiene layout y no se desplaza
        focoNota.requestFocus()
        traerNota.bringIntoView()
        pedirFocoNota = false
    }
    val errorCuenta = captura.errores.firstOrNull { it == ErrorRegistro.SIN_CUENTA }
    val colores = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                TextButton(onClick = { menuCuentas = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(
                        cuentas.firstOrNull { it.id == captura.cuentaId }?.nombre ?: stringResource(R.string.captura_elegir_cuenta),
                        color = if (errorCuenta != null) colores.error else colores.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Icon(
                        painterResource(R.drawable.ic_flecha_derecha),
                        contentDescription = null,
                        tint = colores.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp).size(18.dp).rotate(90f),
                    )
                }
                DropdownMenu(expanded = menuCuentas, onDismissRequest = { menuCuentas = false }) {
                    cuentas.forEach { cuenta ->
                        val elegida = captura.cuentaId == cuenta.id
                        DropdownMenuItem(
                            text = { Text(cuenta.nombre, fontWeight = if (elegida) FontWeight.SemiBold else null) },
                            onClick = {
                                acciones.elegirCuenta(cuenta.id)
                                menuCuentas = false
                            },
                            modifier = Modifier.semantics { selected = elegida },
                        )
                    }
                    acciones.agregarCuenta?.let { agregar ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.chip_agregar_cuenta)) },
                            onClick = {
                                menuCuentas = false
                                agregar()
                            },
                        )
                    }
                }
            }
            if (!verNota) {
                Text("·", color = colores.onSurfaceVariant)
                TextButton(onClick = { verNota = true; pedirFocoNota = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.captura_agregar_nota), color = colores.onSurfaceVariant)
                }
            }
        }
        if (errorCuenta != null) {
            Text(textoError(errorCuenta), color = colores.error, style = MaterialTheme.typography.bodySmall)
        }
        if (verNota) {
            // Bloque gris sin borde ni línea, como el resto de la hoja.
            TextField(
                value = captura.nota,
                onValueChange = acciones.cambiarNota,
                modifier = Modifier.fillMaxWidth().focusRequester(focoNota).bringIntoViewRequester(traerNota),
                placeholder = { Text(stringResource(R.string.nota_opcional)) },
                singleLine = true,
                isError = errorNota != null,
                supportingText = errorNota?.let { { Text(textoError(it)) } },
                shape = MaterialTheme.shapes.small,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colores.surfaceVariant,
                    unfocusedContainerColor = colores.surfaceVariant,
                    errorContainerColor = colores.surfaceVariant,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent,
                ),
            )
        }
    }
}

/**
 * El monto grande, centrado y sin borde. El signo de la izquierda dice si es gasto (−, rojo)
 * o ingreso (+, verde) y al tocarlo cambia; así no hace falta un selector aparte.
 */
@Composable
private fun CampoMonto(
    captura: Captura,
    onCambiarMonto: (String) -> Unit,
    acciones: AccionesCaptura,
    foco: FocusRequester,
    error: ErrorRegistro?,
    destello: Int,
    animar: Boolean,
    microfono: @Composable () -> Unit,
) {
    val latido = remember { Animatable(1f) }
    LaunchedEffect(destello) {
        if (destello > 0 && animar) {
            latido.animateTo(1.08f, tween(140))
            latido.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 400f))
        }
    }
    val esGasto = captura.clase == ClaseRegistro.GASTO
    val color = if (esGasto) TemaFinanzas.colores.gasto else TemaFinanzas.colores.ingreso
    val estilo = MaterialTheme.typography.displayLarge.copy(
        fontFeatureSettings = "tnum",
        textAlign = TextAlign.Center,
        color = color,
    )
    val nombreClase = stringResource(if (esGasto) R.string.gasto else R.string.ingreso)
    val etiquetaMonto = stringResource(R.string.monto)
    val cambiarA = stringResource(if (esGasto) R.string.captura_cambiar_a_ingreso else R.string.captura_cambiar_a_gasto)
    // Con TextFieldValue el cursor queda al final cuando el texto cambia desde fuera (operador, dictado).
    var campo by remember { mutableStateOf(TextFieldValue(captura.montoTexto, TextRange(captura.montoTexto.length))) }
    LaunchedEffect(captura.montoTexto) {
        if (campo.text != captura.montoTexto) campo = TextFieldValue(captura.montoTexto, TextRange(captura.montoTexto.length))
    }
    var enfocado by remember { mutableStateOf(false) }
    // "940÷4" → "= $235.00"; un número solo no muestra nada.
    val resultado = if (Dinero.parsear(captura.montoTexto) != null) null else montoDeCaptura(captura.montoTexto)

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(TemaFinanzas.colores.fondoIcono)
                    .clickable(onClickLabel = cambiarA, role = Role.Button) {
                        acciones.cambiarClase(if (esGasto) ClaseRegistro.INGRESO else ClaseRegistro.GASTO)
                    }
                    .semantics { contentDescription = nombreClase },
            ) {
                // TalkBack lee "Gasto" en vez de "menos".
                Text(
                    if (esGasto) "−" else "+",
                    style = MaterialTheme.typography.headlineSmall,
                    color = color,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            BasicTextField(
                value = campo,
                onValueChange = {
                    // Mismo filtro que el ViewModel: si quitó algo, el campo no debe seguir mostrándolo.
                    val limpio = limpiarExpresion(it.text)
                    campo = if (limpio == it.text) it else TextFieldValue(limpio, TextRange(limpio.length))
                    onCambiarMonto(limpio)
                },
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged {
                        // Al salir del campo, la cuenta se vuelve su resultado.
                        if (enfocado && !it.isFocused) resultado?.let { r -> onCambiarMonto(r.textoEditable()) }
                        enfocado = it.isFocused
                    }
                    .graphicsLayer {
                        scaleX = latido.value
                        scaleY = latido.value
                    }
                    .focusRequester(foco)
                    .semantics { contentDescription = etiquetaMonto },
                textStyle = estilo,
                singleLine = true,
                cursorBrush = SolidColor(color),
                visualTransformation = PrefijoPesos,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                decorationBox = { campo ->
                    Box(contentAlignment = Alignment.Center) {
                        if (captura.montoTexto.isEmpty()) {
                            Text("$0", style = estilo.copy(color = MaterialTheme.colorScheme.outlineVariant))
                        }
                        campo()
                    }
                },
            )
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { microfono() }
        }
        Text(
            when {
                error != null -> textoError(error, captura.disponible)
                resultado != null -> "= " + resultado.enPantalla()
                else -> nombreClase
            },
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            color = if (error != null) MaterialTheme.colorScheme.error else color,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        // El teclado numérico no trae operadores: van aquí mientras se escribe el monto.
        if (enfocado) FilaOperadores(Modifier.padding(top = 8.dp)) { onCambiarMonto(captura.montoTexto + it) }
    }
}

/**
 * Los operadores junto al monto. Sin [onOperador] solo se muestran (el ejemplo de la
 * bienvenida) y el [resaltado] va en negro, como la categoría elegida.
 */
@Composable
internal fun FilaOperadores(modifier: Modifier = Modifier, resaltado: String? = null, onOperador: ((String) -> Unit)? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = modifier) {
        listOf("+", "−", "×", "÷").forEach { operador ->
            val elegido = operador == resaltado
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (elegido) MaterialTheme.colorScheme.primary else TemaFinanzas.colores.fondoIcono)
                    .then(onOperador?.let { Modifier.clickable(role = Role.Button) { it(operador) } } ?: Modifier),
            ) {
                Text(
                    operador,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (elegido) MaterialTheme.colorScheme.onPrimary else TemaFinanzas.colores.icono,
                )
            }
        }
    }
}

/** Antepone "$" al monto sin guardarlo en el texto; vacío no, ahí se ve el "$0" de ejemplo. */
private object PrefijoPesos : VisualTransformation {
    override fun filter(text: AnnotatedString) = if (text.isEmpty()) {
        TransformedText(text, OffsetMapping.Identity)
    } else {
        prefijado(text)
    }

    private fun prefijado(text: AnnotatedString) = TransformedText(
        AnnotatedString("$") + text,
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = offset + 1
            override fun transformedToOriginal(offset: Int) = (offset - 1).coerceAtLeast(0)
        },
    )
}

@Composable
private fun Seccion(
    titulo: String,
    error: ErrorRegistro?,
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { contenido() }
        if (error != null) {
            Text(textoError(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/**
 * Texto de un error de captura; también lo usa el registro de pagos fijos.
 * [disponible] solo se usa con [ErrorRegistro.SIN_FONDOS], para decir cuánto alcanza.
 */
/** Los errores que se muestran debajo del campo de monto. */
val ERRORES_MONTO = setOf(ErrorRegistro.MONTO_VACIO, ErrorRegistro.MONTO_INVALIDO, ErrorRegistro.MONTO_CERO, ErrorRegistro.SIN_FONDOS)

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

/** Cuánto rinde aprox. el dinero que no se paga de contado si se queda en CETES (función 4). */
@Composable
private fun LineaMsiCetes(captura: Captura, tasa: Double?) {
    val meses = captura.meses ?: return
    val total = montoDeCaptura(captura.montoTexto) ?: return
    val estimacion = tasa?.let { CalculadoraMsi.estimar(total, meses, it) } ?: return
    if (!estimacion.ventaja.esPositivo) return
    Text(
        text = stringResource(R.string.msi_cetes, meses, estimacion.ventaja.enPantalla(), tasa.comoPorcentaje()),
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
