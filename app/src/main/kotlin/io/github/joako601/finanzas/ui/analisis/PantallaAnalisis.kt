package io.github.joako601.finanzas.ui.analisis

import io.github.joako601.finanzas.core.domain.analisis.CierrePatrimonio
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import io.github.joako601.finanzas.core.domain.dinero.sumar
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import io.github.joako601.finanzas.ui.componentes.disponibleCompartido
import io.github.joako601.finanzas.ui.componentes.tarjetaCompartida
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import io.github.joako601.finanzas.core.domain.analisis.CortePeriodoAnalisis
import io.github.joako601.finanzas.core.domain.analisis.FasePuntoLiquidez
import io.github.joako601.finanzas.core.domain.analisis.FlujoPeriodo
import io.github.joako601.finanzas.core.domain.analisis.GastoCategoria
import io.github.joako601.finanzas.core.domain.analisis.Patrimonio
import io.github.joako601.finanzas.core.domain.analisis.PeriodoAnalisis
import io.github.joako601.finanzas.core.domain.analisis.PuntoLiquidez
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.componentes.BotonModoDiscreto
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.joako601.finanzas.R
import kotlinx.datetime.LocalDate
import io.github.joako601.finanzas.ui.movimientos.FilaMovimiento
import io.github.joako601.finanzas.ui.formatoMesEnFrase
import io.github.joako601.finanzas.ui.formatoMes
import io.github.joako601.finanzas.core.domain.libro.MovimientoResumido
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.disponible.EventoFuturo
import io.github.joako601.finanzas.core.domain.disponible.LineaDeTiempo
import io.github.joako601.finanzas.core.domain.disponible.TipoEvento
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.ui.componentes.IconoEnCirculo
import io.github.joako601.finanzas.nube.componentes.SelectorSegmentadoSeda
import io.github.joako601.finanzas.ui.componentes.TarjetaFinanzas
import io.github.joako601.finanzas.ui.componentes.TextoMontoAnimado
import io.github.joako601.finanzas.ui.componentes.iconoDeCategoria
import io.github.joako601.finanzas.nube.componentes.toqueTactil
import io.github.joako601.finanzas.ui.disponible.AccionesLineaDeTiempo
import io.github.joako601.finanzas.ui.disponible.HojaLineaDeTiempo
import io.github.joako601.finanzas.ui.formatoDiaCorto
import io.github.joako601.finanzas.ui.recurrentes.AccionesRegistroRecurrente
import io.github.joako601.finanzas.ui.recurrentes.DialogoNuevoRecurrente
import io.github.joako601.finanzas.ui.recurrentes.DialogoRegistroRecurrente
import io.github.joako601.finanzas.ui.recurrentes.RecurrentesViewModel
import io.github.joako601.finanzas.ui.tarjetas.DialogoPagoTarjeta
import io.github.joako601.finanzas.ui.tarjetas.PagoTarjetaViewModel
import io.github.joako601.finanzas.ui.tarjetas.TarjetasViewModel
import io.github.joako601.finanzas.ui.tema.TemaFinanzas

/**
 * Apartado `Análisis` ([io.github.joako601.finanzas.ui.navegacion.PestanaPrincipal.ANALISIS]):
 * presenta la Curva de Liquidez Unificada (Histórico + Proyección a 30 Días), el Flujo del
 * Periodo en barra 1D monocromática y el Ranking de Gastos por Categoría.
 */
@Composable
fun PantallaAnalisis(
    viewModel: AnalisisViewModel = viewModel(factory = AnalisisViewModel.Fabrica),
    tarjetasViewModel: TarjetasViewModel = viewModel(factory = TarjetasViewModel.Fabrica),
    pagoViewModel: PagoTarjetaViewModel = viewModel(factory = PagoTarjetaViewModel.Fabrica),
    recurrentesViewModel: RecurrentesViewModel = viewModel(factory = RecurrentesViewModel.Fabrica),
    margenInferiorExtra: Dp = 0.dp,
    onTocarCategoria: (CuentaId) -> Unit = {},
    onAlternarMontos: () -> Unit = {},
    onEditarMovimiento: (MovimientoId) -> Unit = {},
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val estadoTarjetas by tarjetasViewModel.estado.collectAsStateWithLifecycle()
    val pagoTarjeta by pagoViewModel.pago.collectAsStateWithLifecycle()
    val cuentasParaPagar by pagoViewModel.cuentasParaPagar.collectAsStateWithLifecycle()
    val estadoRecurrentes by recurrentesViewModel.estado.collectAsStateWithLifecycle()
    val nuevoRecurrente by recurrentesViewModel.nuevo.collectAsStateWithLifecycle()
    val registroRecurrente by recurrentesViewModel.registro.collectAsStateWithLifecycle()

    var verLineaDeTiempo by rememberSaveable { mutableStateOf(false) }

    ContenidoAnalisis(
        estado = estado,
        onVerLineaDeTiempo = { verLineaDeTiempo = true },
        margenInferiorExtra = margenInferiorExtra,
        onTocarCategoria = onTocarCategoria,
        onMoverMes = viewModel::moverMes,
        onAlternarMontos = onAlternarMontos,
        onEditarMovimiento = onEditarMovimiento,
    )

    if (verLineaDeTiempo) {
        HojaLineaDeTiempo(
            estado = estado.estadoLinea,
            acciones = AccionesLineaDeTiempo(
                tocarFijo = { id ->
                    estadoRecurrentes.recurrentes.firstOrNull { it.recurrente.id == id }?.let {
                        verLineaDeTiempo = false
                        recurrentesViewModel.abrirRegistro(it)
                    }
                },
                tocarTarjeta = { id, monto ->
                    estadoTarjetas.tarjetas.firstOrNull { it.tarjeta.id == id }?.let {
                        verLineaDeTiempo = false
                        pagoViewModel.abrir(it, monto)
                    }
                },
                agregarFijo = {
                    verLineaDeTiempo = false
                    recurrentesViewModel.abrirNuevo()
                },
                cerrar = { verLineaDeTiempo = false },
            ),
        )
    }

    nuevoRecurrente?.let { actual ->
        DialogoNuevoRecurrente(
            nuevo = actual,
            categorias = estadoRecurrentes.categoriasDe(actual.clase),
            cuentas = estadoRecurrentes.cuentasPara(actual.clase),
            onEditar = recurrentesViewModel::editarNuevo,
            onGuardar = recurrentesViewModel::guardarNuevo,
            onCerrar = recurrentesViewModel::cerrarNuevo,
        )
    }

    registroRecurrente?.let { actual ->
        DialogoRegistroRecurrente(
            registro = actual,
            cuentas = estadoRecurrentes.cuentasPara(actual.resumen.recurrente.clase),
            acciones = AccionesRegistroRecurrente(
                editar = recurrentesViewModel::editarRegistro,
                registrar = recurrentesViewModel::guardarRegistro,
                omitir = recurrentesViewModel::omitir,
                eliminar = recurrentesViewModel::eliminar,
                cerrar = recurrentesViewModel::cerrarRegistro,
                editarSerie = recurrentesViewModel::abrirEdicionDesdeRegistro,
                pedirEliminar = recurrentesViewModel::pedirConfirmarEliminar,
                cancelarEliminar = recurrentesViewModel::cancelarConfirmarEliminar,
            ),
        )
    }

    pagoTarjeta?.let { actual ->
        DialogoPagoTarjeta(
            pago = actual,
            cuentas = cuentasParaPagar.cuentas,
            saldosCuentas = cuentasParaPagar.saldos,
            onEditar = pagoViewModel::editar,
            onGuardar = pagoViewModel::guardar,
            onCerrar = pagoViewModel::cerrar,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContenidoAnalisis(
    estado: EstadoAnalisis,
    onVerLineaDeTiempo: () -> Unit,
    margenInferiorExtra: Dp = 0.dp,
    onTocarCategoria: (CuentaId) -> Unit = {},
    onMoverMes: (Int) -> Unit = {},
    onAlternarMontos: () -> Unit = {},
    onEditarMovimiento: (MovimientoId) -> Unit = {},
) {
    var periodoSeleccionado by rememberSaveable { mutableStateOf(PeriodoAnalisis.HOY) }
    // Categoría cuyos movimientos se ven en la hoja; null = cerrada.
    var categoriaAbierta by remember { mutableStateOf<GastoCategoria?>(null) }
    var indiceInspeccionado by remember(periodoSeleccionado) { mutableStateOf<Int?>(null) }

    val linea = estado.estadoLinea.linea
    val corte = estado.cortes[periodoSeleccionado]

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_analisis),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                },
                actions = { BotonModoDiscreto(onAlternarMontos) },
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
                        top = 12.dp,
                        bottom = margenes.calculateBottomPadding() + margenInferiorExtra + 32.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (!estado.cargando && (!estado.tieneCuentasDeDinero || linea == null || corte == null)) {
                    TarjetaFinanzas(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.sin_cuentas_para_disponible),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                } else if (linea != null && corte != null) {
                    SelectorPeriodoAnalisis(
                        seleccionado = periodoSeleccionado,
                        onSeleccionar = { nuevo ->
                            if (nuevo != periodoSeleccionado) {
                                indiceInspeccionado = null
                                periodoSeleccionado = nuevo
                            }
                        },
                    )

                    if (periodoSeleccionado == PeriodoAnalisis.MES) {
                        SelectorMes(
                            mes = corte.desde,
                            puedeAvanzar = estado.mesDesplazamiento < 0,
                            onMover = onMoverMes,
                        )
                    }

                    TarjetaPulsoLiquidez(
                        corte = corte,
                        linea = linea,
                        indiceInspeccionado = indiceInspeccionado,
                        onInspeccionarIndice = { indiceInspeccionado = it },
                        onVerLineaDeTiempo = onVerLineaDeTiempo,
                    )

                    TarjetaFlujoPeriodo(
                        periodo = periodoSeleccionado,
                        corte = corte,
                        hoy = linea.hoy,
                    )

                    TarjetaGastosPorCategoria(
                        dineroQueTenias = corte.dineroQueTenias,
                        categorias = corte.categorias,
                        todas = corte.todasLasCategorias,
                        onVerCategoria = { categoriaAbierta = it },
                    )

                    TarjetaPatrimonio(corte.patrimonio, corte.patrimonioMensual)
                }
            }
        }
    }

    val abierta = categoriaAbierta
    if (abierta != null && corte != null) {
        HojaMovimientosCategoria(
            categoria = abierta,
            gastos = corte.gastos,
            onVerTope = { id ->
                categoriaAbierta = null
                onTocarCategoria(id)
            },
            onTocarMovimiento = { id ->
                categoriaAbierta = null
                onEditarMovimiento(id)
            },
            onCerrar = { categoriaAbierta = null },
        )
    }
}

/**
 * Movimientos de una categoría en la ventana del periodo. Desde aquí se va a su tope en
 * Metas (lo que antes hacía tocar la categoría).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HojaMovimientosCategoria(
    categoria: GastoCategoria,
    gastos: List<MovimientoResumido>,
    onVerTope: ((CuentaId) -> Unit),
    onTocarMovimiento: (MovimientoId) -> Unit,
    onCerrar: () -> Unit,
) {
    val propios = remember(categoria, gastos) {
        gastos.filter { it.categoria?.id == categoria.categoriaId }.sortedByDescending { it.movimiento.fecha }
    }
    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = categoria.nombre.ifEmpty { stringResource(R.string.analisis_otros_gastos) },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                TextoDiscreto(categoria.monto.enPantalla(), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
            }
            TarjetaFinanzas(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                propios.forEachIndexed { indice, movimiento ->
                    if (indice > 0) HorizontalDivider(Modifier.padding(start = 72.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    FilaMovimiento(movimiento, onClick = movimiento.movimiento.id?.let { id -> { onTocarMovimiento(id) } })
                }
            }
            categoria.categoriaId?.let { id ->
                TextButton(
                    onClick = { onVerTope(id) },
                    modifier = Modifier.padding(horizontal = 12.dp).heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.analisis_ver_tope)) }
            }
        }
    }
}

/**
 * Control segmentado global de 3 opciones ("Mes" | "30 días" | "3 meses") con área táctil >= 48 dp.
 */
@Composable
private fun SelectorPeriodoAnalisis(
    seleccionado: PeriodoAnalisis,
    onSeleccionar: (PeriodoAnalisis) -> Unit,
) {
    SelectorSegmentadoSeda(
        opciones = PeriodoAnalisis.entries,
        seleccionada = seleccionado,
        etiqueta = { opcion ->
            stringResource(
                when (opcion) {
                    PeriodoAnalisis.HOY -> R.string.analisis_periodo_hoy
                    PeriodoAnalisis.MES -> R.string.analisis_periodo_mes
                    PeriodoAnalisis.TREINTA_DIAS -> R.string.analisis_periodo_30_dias
                    PeriodoAnalisis.TRES_MESES -> R.string.analisis_periodo_3_meses
                },
            )
        },
        onSeleccionar = onSeleccionar,
    )
}

/** "‹ Noviembre 2026 ›": cambia el mes de flujo y categorías; no pasa del mes actual. */
@Composable
private fun SelectorMes(mes: LocalDate, puedeAvanzar: Boolean, onMover: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onMover(-1) }) {
            Icon(painterResource(R.drawable.ic_volver), contentDescription = stringResource(R.string.analisis_mes_anterior))
        }
        Text(
            text = "${mes.formatoMes()} ${mes.year}",
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
        )
        IconButton(onClick = { onMover(1) }, enabled = puedeAvanzar) {
            Icon(painterResource(R.drawable.ic_flecha_derecha), contentDescription = stringResource(R.string.analisis_mes_siguiente))
        }
    }
}

/** Lo que tienes menos lo que debes en tarjetas, hoy, y la escalera de los últimos cierres. */
@Composable
private fun TarjetaPatrimonio(patrimonio: Patrimonio, cierres: List<CierrePatrimonio>) {
    var seleccion by remember(cierres) { mutableStateOf<Int?>(null) }
    val indice = seleccion ?: cierres.lastIndex
    val neto = cierres.getOrNull(indice)?.neto ?: patrimonio.neto
    TarjetaFinanzas(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.analisis_patrimonio_titulo), style = MaterialTheme.typography.titleMedium)
                TextoDiscreto(
                    text = if (neto.esNegativo) "−" + neto.absoluto().enPantalla() else neto.enPantalla(),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                )
                if (cierres.isNotEmpty()) CambioDePatrimonio(cierres, indice)
            }
            EscaleraPatrimonio(cierres, seleccion, { seleccion = it }, Modifier.padding(vertical = 10.dp))
            TextoDiscreto(
                text = stringResource(
                    R.string.analisis_patrimonio_detalle,
                    patrimonio.enCuentas.enPantalla(),
                    patrimonio.deudaTarjetas.enPantalla(),
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Tarjeta 1: Encabezado Vivo (0 layout shift, 0 ms en scrubbing) + Lienzo de Curva Unificada
 * + Eje X nativo + Acción para abrir [HojaLineaDeTiempo].
 */
@Composable
private fun TarjetaPulsoLiquidez(
    corte: CortePeriodoAnalisis,
    linea: LineaDeTiempo,
    indiceInspeccionado: Int?,
    onInspeccionarIndice: (Int?) -> Unit,
    onVerLineaDeTiempo: () -> Unit,
) {
    val puntoActivo = indiceInspeccionado?.let { corte.puntosCurva.getOrNull(it) }

    TarjetaFinanzas(modifier = Modifier.fillMaxWidth().tarjetaCompartida()) {
        Column(
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EncabezadoVivoLiquidez(
                linea = linea,
                puntoInspeccionado = puntoActivo,
            )

            GraficoLiquidez(
                corte = corte,
                linea = linea,
                indiceInspeccionado = indiceInspeccionado,
                onInspeccionarIndice = onInspeccionarIndice,
            )

            TextButton(
                onClick = onVerLineaDeTiempo,
                modifier = Modifier.align(Alignment.Start),
            ) {
                Text(
                    text = stringResource(R.string.ver_proximos_30_dias),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun EncabezadoVivoLiquidez(
    linea: LineaDeTiempo,
    puntoInspeccionado: PuntoLiquidez?,
) {
    val estiloHeadline = MaterialTheme.typography.headlineLarge
    val estiloBody = MaterialTheme.typography.bodyMedium
    val estiloMontoTabular = remember(estiloHeadline) {
        estiloHeadline.copy(fontFeatureSettings = "tnum")
    }
    val estiloDetalleTabular = remember(estiloBody) {
        estiloBody.copy(fontFeatureSettings = "tnum")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (puntoInspeccionado == null) {
            // Estado en reposo: Disponible real + síntesis de liquidez a 30 días
            Text(
                text = stringResource(R.string.analisis_disponible_subtitulo),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextoMontoAnimado(
                monto = linea.disponible,
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.disponibleCompartido(),
                color = if (linea.disponible.esNegativo) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            SubtituloReposoDisponible(linea = linea, estilo = estiloDetalleTabular)
        } else {
            // Estado en scrubbing activo: la cifra sigue al dedo 1:1, sin rodar
            val etiquetaFase = when (puntoInspeccionado.fase) {
                FasePuntoLiquidez.HISTORICO -> stringResource(
                    R.string.analisis_fase_historico,
                    puntoInspeccionado.fecha.formatoDiaCorto(linea.hoy),
                )
                FasePuntoLiquidez.HOY -> stringResource(R.string.analisis_fase_hoy)
                FasePuntoLiquidez.PROYECCION -> stringResource(
                    R.string.analisis_fase_proyeccion,
                    puntoInspeccionado.fecha.formatoDiaCorto(linea.hoy),
                )
            }

            Text(
                text = etiquetaFase,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextoDiscreto(
                text = puntoInspeccionado.saldo.enPantalla(),
                style = estiloMontoTabular,
                color = if (puntoInspeccionado.saldo.esNegativo) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            SubtituloPuntoInspeccionado(
                punto = puntoInspeccionado,
                linea = linea,
                estilo = estiloDetalleTabular,
            )
        }
    }
}

@Composable
private fun SubtituloReposoDisponible(
    linea: LineaDeTiempo,
    estilo: androidx.compose.ui.text.TextStyle,
) {
    val secundario = MaterialTheme.colorScheme.onSurfaceVariant
    val bajo = linea.puntoMasBajo
    val faltante = linea.primerFaltante

    when {
        faltante != null -> {
            val textoFaltante = when {
                faltante.fecha != linea.hoy ->
                    stringResource(R.string.faltante, faltante.fecha.formatoDiaCorto(linea.hoy), faltante.falta.enPantalla())
                linea.enCuentas.esNegativo && -linea.enCuentas == faltante.falta ->
                    stringResource(R.string.faltante_hoy, faltante.falta.enPantalla())
                else ->
                    stringResource(R.string.faltante_hoy_vencidos, faltante.falta.enPantalla())
            }
            TextoDiscreto(
                text = textoFaltante,
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.error,
            )
            linea.faltanteMayor?.let { mayor ->
                TextoDiscreto(
                    text = stringResource(
                        R.string.faltante_mayor,
                        mayor.fecha.formatoDiaCorto(linea.hoy),
                        mayor.falta.enPantalla(),
                    ),
                    style = estilo,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
        bajo != null -> {
            TextoDiscreto(
                text = stringResource(
                    R.string.en_cuentas_para_pagos,
                    linea.enCuentas.enPantalla(),
                    linea.comprometido.enPantalla(),
                ) + " " + stringResource(
                    R.string.saldo_mas_bajo,
                    (linea.diaMasBajo ?: bajo.fecha).formatoDiaCorto(linea.hoy),
                ),
                style = estilo,
                color = secundario,
            )
        }
        else -> {
            Text(
                text = stringResource(
                    if (linea.eventos.any { it.esSalida }) {
                        R.string.ingresos_cubren_pagos
                    } else {
                        R.string.sin_pagos_30_dias
                    },
                ),
                style = estilo,
                color = secundario,
            )
        }
    }
}

@Composable
private fun SubtituloPuntoInspeccionado(
    punto: PuntoLiquidez,
    linea: LineaDeTiempo,
    estilo: androidx.compose.ui.text.TextStyle,
) {
    val secundario = MaterialTheme.colorScheme.onSurfaceVariant
    when (punto.fase) {
        FasePuntoLiquidez.HISTORICO -> {
            val conteo = punto.cantidadMovimientosActivos
            if (conteo == 0) {
                Text(
                    text = stringResource(R.string.analisis_sin_actividad_dia),
                    style = estilo,
                    color = secundario,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                val deltaFormateado = formatearConSigno(punto.deltaDia)
                val texto = if (conteo == 1) {
                    stringResource(R.string.analisis_un_movimiento_dia, deltaFormateado)
                } else {
                    stringResource(R.string.analisis_varios_movimientos_dia, conteo, deltaFormateado)
                }
                TextoDiscreto(
                    text = texto,
                    style = estilo,
                    color = secundario,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        FasePuntoLiquidez.HOY,
        FasePuntoLiquidez.PROYECCION,
        -> {
            val eventosConEfecto = punto.eventosFuturos.filter { it.tipo != TipoEvento.CORTE }
            val listaMostrar = if (eventosConEfecto.isNotEmpty()) eventosConEfecto else punto.eventosFuturos
            if (listaMostrar.isNotEmpty()) {
                val principal = describirEventoCorto(listaMostrar.first())
                val texto = if (listaMostrar.size > 1) {
                    stringResource(R.string.analisis_mas_eventos, principal, listaMostrar.size - 1)
                } else {
                    principal
                }
                TextoDiscreto(
                    text = texto,
                    style = estilo,
                    color = if (punto.saldo.esNegativo) MaterialTheme.colorScheme.error else secundario,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (punto.fase == FasePuntoLiquidez.HOY) {
                SubtituloReposoDisponible(linea = linea, estilo = estilo)
            } else {
                Text(
                    text = stringResource(R.string.analisis_sin_eventos_proyeccion),
                    style = estilo,
                    color = secundario,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun describirEventoCorto(evento: EventoFuturo): String = when (evento.tipo) {
    TipoEvento.PAGO_TARJETA ->
        stringResource(R.string.evento_pago_tarjeta, evento.nombre) + " · −" + evento.monto.enPantalla()
    TipoEvento.PAGO_FIJO ->
        evento.nombre + " · −" + evento.monto.enPantalla()
    TipoEvento.INGRESO_ESPERADO ->
        evento.nombre + " · +" + evento.monto.enPantalla()
    TipoEvento.CORTE ->
        stringResource(R.string.evento_corte, evento.nombre)
}

@Composable
private fun formatearConSigno(dinero: Dinero): String = when {
    dinero.esPositivo -> "+" + dinero.enPantalla()
    dinero.esNegativo -> "−" + dinero.absoluto().enPantalla()
    else -> dinero.enPantalla()
}

/**
 * Tarjeta 2: Flujo del periodo. El reloj dice cuándo se mueve tu dinero; los totales de
 * abajo, cuánto.
 */
@Composable
private fun TarjetaFlujoPeriodo(
    periodo: PeriodoAnalisis,
    corte: CortePeriodoAnalisis,
    hoy: LocalDate,
) {
    val flujo = corte.flujo
    val mes = corte.desde
    val titulo = when (periodo) {
        PeriodoAnalisis.HOY -> stringResource(R.string.analisis_flujo_titulo_hoy)
        PeriodoAnalisis.MES -> stringResource(R.string.analisis_flujo_titulo_mes, mes.formatoMesEnFrase())
        PeriodoAnalisis.TREINTA_DIAS -> stringResource(R.string.analisis_flujo_titulo_30)
        PeriodoAnalisis.TRES_MESES -> stringResource(R.string.analisis_flujo_titulo_3_meses)
    }
    val subtitulo = if (flujo.salidas.esPositivo && periodo != PeriodoAnalisis.HOY) {
        stringResource(R.string.analisis_flujo_subtitulo, flujo.ritmoDiarioSalidas.enPantalla())
    } else {
        stringResource(R.string.analisis_flujo_sin_salidas)
    }

    TarjetaFinanzas(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextoDiscreto(
                    text = subtitulo,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            RelojFlujo(
                dias = corte.flujoDiario,
                hoy = hoy,
                primerRegistro = corte.primerRegistro,
                periodo = periodo,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Salidas (Indicador sólido onSurface + monto semántico en gasto)
                BloqueMontoFlujo(
                    etiqueta = stringResource(R.string.analisis_salidas),
                    montoTexto = if (flujo.salidas.esPositivo) "−" + flujo.salidas.enPantalla() else flujo.salidas.enPantalla(),
                    colorMonto = if (flujo.salidas.esPositivo) {
                        TemaFinanzas.colores.gasto
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    esIndicadorSolido = true,
                )

                // Entradas (Indicador tonal con borde + monto semántico en ingreso)
                BloqueMontoFlujo(
                    etiqueta = stringResource(R.string.analisis_entradas),
                    montoTexto = if (flujo.entradas.esPositivo) "+" + flujo.entradas.enPantalla() else flujo.entradas.enPantalla(),
                    colorMonto = if (flujo.entradas.esPositivo) {
                        TemaFinanzas.colores.ingreso
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    esIndicadorSolido = false,
                )
            }

            // Sin signo y en gris: mover dinero entre tus cuentas no es ingreso ni gasto.
            Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.analisis_entre_cuentas), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    TextoDiscreto(
                        text = flujo.entreCuentas.enPantalla(),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(R.string.analisis_entre_cuentas_detalle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (flujo.tieneDatos) {
                ResumenNetoFlujo(flujo)
            }
        }
    }
}

/** Neto, cuánto se guardó, comparación con el periodo anterior y con qué se pagó. */
@Composable
private fun ResumenNetoFlujo(flujo: FlujoPeriodo) {
    val secundario = MaterialTheme.colorScheme.onSurfaceVariant
    val estiloDetalle = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.analisis_neto), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            TextoDiscreto(formatearConSigno(flujo.neto), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"))
        }
        flujo.tasaAhorro?.let { tasa ->
            Text(
                text = if (tasa >= 0) {
                    stringResource(R.string.analisis_tasa_ahorro, tasa)
                } else {
                    stringResource(R.string.analisis_tasa_ahorro_negativa, -tasa)
                },
                style = estiloDetalle,
                color = secundario,
            )
        }
        flujo.variacionSalidas?.let { variacion ->
            Text(
                text = when {
                    variacion > 0 -> stringResource(R.string.analisis_variacion_mas, variacion)
                    variacion < 0 -> stringResource(R.string.analisis_variacion_menos, -variacion)
                    else -> stringResource(R.string.analisis_variacion_igual)
                },
                style = estiloDetalle,
                color = secundario,
            )
        }
        if (flujo.salidas.esPositivo) {
            TextoDiscreto(
                text = stringResource(R.string.analisis_metodo_pago, flujo.salidasConCredito.enPantalla(), flujo.salidasConDinero.enPantalla()),
                style = estiloDetalle,
                color = secundario,
            )
        }
    }
}

@Composable
private fun BloqueMontoFlujo(
    etiqueta: String,
    montoTexto: String,
    colorMonto: androidx.compose.ui.graphics.Color,
    esIndicadorSolido: Boolean,
) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = if (esIndicadorSolido) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = CircleShape,
                    )
                    .then(
                        if (!esIndicadorSolido) {
                            Modifier.border(
                                BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)),
                                CircleShape,
                            )
                        } else {
                            Modifier
                        },
                    ),
            )
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextoDiscreto(
            text = montoTexto,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = colorMonto,
        )
    }
}

/**
 * Tarjeta 3: Gastos por categoría (Top 5 + fila 6 "Otras"). Cien puntos, uno por cada 1% del
 * dinero que tenías, y la lista con los montos. Montos sin signo `−` en `onSurface` `tnum`.
 */
@Composable
private fun TarjetaGastosPorCategoria(
    dineroQueTenias: Dinero,
    categorias: List<GastoCategoria>,
    todas: List<GastoCategoria>,
    onVerCategoria: (GastoCategoria) -> Unit,
) {
    // "Otras categorías" se despliega en su lugar en vez de llevar a otra pantalla.
    var expandida by rememberSaveable { mutableStateOf(false) }
    val visibles = if (expandida) todas else categorias
    // Categoría bajo el dedo (en los puntos o en su fila); PUNTOS_LIBRES = lo que te queda.
    var seleccion by remember(visibles) { mutableStateOf<Int?>(null) }

    TarjetaFinanzas(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.analisis_categorias_titulo),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                TextoDiscreto(
                    text = if (categorias.isEmpty()) {
                        stringResource(R.string.analisis_categorias_subtitulo)
                    } else {
                        stringResource(R.string.analisis_categorias_base, dineroQueTenias.enPantalla())
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (categorias.isEmpty()) {
                Text(
                    text = stringResource(R.string.analisis_categorias_vacio),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                CienPuntos(visibles, seleccion, { seleccion = it })
                LeyendaPuntos(visibles, seleccion, dineroQueTenias)
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    visibles.forEachIndexed { indice, item ->
                        FilaGastoCategoria(
                            item = item,
                            apagada = seleccion != null && seleccion != indice,
                            onPresionar = { presionada -> seleccion = if (presionada) indice else null },
                            onTocar = if (item.esAgrupacionOtras) {
                                { expandida = true }
                            } else {
                                { onVerCategoria(item) }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaGastoCategoria(
    item: GastoCategoria,
    apagada: Boolean,
    onPresionar: (Boolean) -> Unit,
    onTocar: (() -> Unit)? = null,
) {
    val interaccion = remember { MutableInteractionSource() }
    // Presionar una fila enciende sus puntos, igual que tocarlos.
    val presionada by interaccion.collectIsPressedAsState()
    val onPresionarActual by rememberUpdatedState(onPresionar)
    LaunchedEffect(presionada) { onPresionarActual(presionada) }
    val alfa by animateFloatAsState(if (apagada) 0.3f else 1f, tween(180), label = "filaApagada")
    val color = colorDeFila(item)
    val etiquetaTocar = stringResource(if (item.esAgrupacionOtras) R.string.analisis_ver_todas else R.string.analisis_ver_movimientos)
    val nombreVisible = if (item.esAgrupacionOtras) {
        stringResource(R.string.analisis_otras_categorias, item.cantidadAgrupadas)
    } else {
        item.nombre
    }
    val iconoRes = if (item.esAgrupacionOtras) {
        R.drawable.ic_cat_otros
    } else {
        iconoDeCategoria(item.nombre, item.icono)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { this.alpha = alfa }
            .then(
                if (onTocar != null) {
                    // Abre sus movimientos del periodo; "Otras" se despliega.
                    Modifier
                        .heightIn(min = 48.dp)
                        .toqueTactil(interaccion)
                        .clickable(
                            interactionSource = interaccion,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = etiquetaTocar,
                            onClick = onTocar,
                        )
                } else {
                    Modifier
                },
            )
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconoEnCirculo(icono = iconoRes, tamano = 36.dp, fondo = color.fondo, tinte = color.icono)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = nombreVisible,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.analisis_porcentaje, item.porcentajeRedondeado),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                TextoDiscreto(
                    text = item.monto.enPantalla(),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** Debajo de los puntos: cuánto vale cada uno, o qué es lo que está bajo el dedo. */
@Composable
private fun LeyendaPuntos(categorias: List<GastoCategoria>, seleccion: Int?, dineroQueTenias: Dinero) {
    val puntos = puntosPorCategoria(categorias)
    val libres = 100 - puntos.sum()
    val elegida = seleccion?.let { categorias.getOrNull(it) }
    val texto = when {
        elegida != null -> pluralStringResource(
            R.plurals.analisis_puntos_de_cien,
            puntos[seleccion],
            puntos[seleccion],
            if (elegida.esAgrupacionOtras) stringResource(R.string.analisis_otras_categorias, elegida.cantidadAgrupadas) else elegida.nombre,
        )
        seleccion == PUNTOS_LIBRES -> stringResource(
            R.string.analisis_te_quedan,
            (dineroQueTenias - categorias.map { it.monto }.sumar()).enPantalla(),
        )
        else -> stringResource(R.string.analisis_punto_vale, Dinero(dineroQueTenias.centavos / 100).enPantalla()) +
            if (libres > 0) " " + pluralStringResource(R.plurals.analisis_puntos_libres, libres, libres) else ""
    }
    TextoDiscreto(
        text = texto,
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** "Vas $1,200 arriba de noviembre": el cambio contra el cierre anterior. */
@Composable
private fun CambioDePatrimonio(cierres: List<CierrePatrimonio>, indice: Int) {
    val cierre = cierres[indice]
    val esHoy = indice == cierres.lastIndex
    val mes = cierre.fecha.formatoMesEnFrase()
    val anterior = cierres.getOrNull(indice - 1)
    val cambio = anterior?.let { cierre.neto - it.neto }
    val monto = cambio?.absoluto()?.enPantalla().orEmpty()
    val previo = anterior?.fecha?.formatoMesEnFrase().orEmpty()
    val texto = when {
        cambio == null && esHoy -> stringResource(R.string.analisis_primer_mes, cierre.fecha.plus(1, DateTimeUnit.MONTH).formatoMesEnFrase())
        cambio == null -> stringResource(R.string.analisis_al_cierre, mes)
        esHoy && cambio.esPositivo -> stringResource(R.string.analisis_vas_arriba, monto, previo)
        esHoy && cambio.esNegativo -> stringResource(R.string.analisis_vas_abajo, monto, previo)
        esHoy -> stringResource(R.string.analisis_igual_que, previo)
        cambio.esPositivo -> stringResource(R.string.analisis_mes_subiste, cierre.fecha.formatoMes(), monto)
        cambio.esNegativo -> stringResource(R.string.analisis_mes_bajaste, cierre.fecha.formatoMes(), monto)
        else -> stringResource(R.string.analisis_mes_igual, cierre.fecha.formatoMes())
    }
    TextoDiscreto(
        text = texto,
        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
        color = when {
            cambio == null || cambio.esCero -> MaterialTheme.colorScheme.onSurfaceVariant
            cambio.esPositivo -> TemaFinanzas.colores.ingreso
            else -> TemaFinanzas.colores.gasto
        },
    )
}
