package io.github.joako601.finanzas.ui.metas

import androidx.compose.runtime.key
import io.github.joako601.finanzas.ui.componentes.tarjetaCompartida
import io.github.joako601.finanzas.ui.componentes.TextoDiscreto
import io.github.joako601.finanzas.ui.componentes.enPantalla
import io.github.joako601.finanzas.ui.componentes.BotonModoDiscreto
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.metas.AnalisisTope
import io.github.joako601.finanzas.core.domain.metas.EstadoRitmoTope
import io.github.joako601.finanzas.core.domain.metas.ResumenTopesMes
import io.github.joako601.finanzas.nube.componentes.CargandoKren
import io.github.joako601.finanzas.nube.componentes.BotonPrincipal
import io.github.joako601.finanzas.nube.componentes.BotonSecundario
import io.github.joako601.finanzas.ui.componentes.IconoEnCirculo
import io.github.joako601.finanzas.nube.componentes.SelectorSegmentadoSeda
import io.github.joako601.finanzas.ui.componentes.TarjetaFinanzas
import io.github.joako601.finanzas.ui.componentes.TextoMontoAnimado
import io.github.joako601.finanzas.ui.componentes.iconoDeCategoria
import io.github.joako601.finanzas.ui.formatoMes
import io.github.joako601.finanzas.ui.tema.TemaFinanzas
import io.github.joako601.finanzas.ui.componentes.Insignia

/** Sub-pestañas dentro del apartado `Metas`. */
enum class SubPestanaMetas {
    TOPES,
    AHORRO,
}

/**
 * Pestaña 3 ("Metas"): Topes mensuales tranquilos por categoría (Tanda 1) y Apartados de ahorro
 * (Tanda 2), alineados al sistema *Tinta & Papel · Aireada Apple · Seda iOS*.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaMetas(
    topes: TopesViewModel = viewModel(factory = TopesViewModel.Fabrica),
    ahorro: AhorroViewModel = viewModel(factory = AhorroViewModel.Fabrica),
    margenInferiorExtra: Dp = 0.dp,
    categoriaPedida: CuentaId? = null,
    onCategoriaAtendida: () -> Unit = {},
    /** "Retirar y registrar gasto": lleva el monto y la nota a la captura de Inicio. */
    onRegistrarGasto: (GastoDesdeRetiro) -> Unit = {},
    onAlternarMontos: () -> Unit = {},
    /** Abre un movimiento del detalle de un tope para editarlo en Inicio. */
    onEditarMovimiento: (MovimientoId) -> Unit = {},
) {
    val gastoDesdeRetiro by ahorro.gastoDesdeRetiro.collectAsStateWithLifecycle()
    LaunchedEffect(gastoDesdeRetiro) {
        gastoDesdeRetiro?.let {
            ahorro.consumirGastoDesdeRetiro()
            onRegistrarGasto(it)
        }
    }
    val aportesDetalle by ahorro.aportesDetalle.collectAsStateWithLifecycle()
    // Llegada desde una categoría de Análisis: abre su tope (o uno nuevo) una sola vez.
    LaunchedEffect(categoriaPedida) {
        if (categoriaPedida != null) {
            topes.abrirTopeDeCategoria(categoriaPedida)
            onCategoriaAtendida()
        }
    }

    val estadoTopes by topes.estado.collectAsStateWithLifecycle()
    val estadoAhorro by ahorro.estado.collectAsStateWithLifecycle()
    val editorTope by topes.editorTope.collectAsStateWithLifecycle()
    val detalleTopeId by topes.detalleTopeId.collectAsStateWithLifecycle()
    val topePorEliminar by topes.topePorEliminar.collectAsStateWithLifecycle()
    val editorMeta by ahorro.editorMeta.collectAsStateWithLifecycle()
    val movimientoMeta by ahorro.movimientoMeta.collectAsStateWithLifecycle()
    val detalleMetaId by ahorro.detalleMetaId.collectAsStateWithLifecycle()
    val accionDetalleMeta by ahorro.accionDetalleMeta.collectAsStateWithLifecycle()
    val metaPorEliminar by ahorro.metaPorEliminar.collectAsStateWithLifecycle()
    var subPestana by rememberSaveable { mutableStateOf(SubPestanaMetas.TOPES) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_presupuesto),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                },
                actions = { BotonModoDiscreto(onAlternarMontos) },
            )
        },
    ) { margenes ->
        // Cada sub-pestaña espera solo a su propio cálculo.
        if (if (subPestana == SubPestanaMetas.TOPES) estadoTopes.cargando else estadoAhorro.cargando) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(margenes),
                contentAlignment = Alignment.Center,
            ) {
                CargandoKren()
            }
            return@Scaffold
        }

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
                        bottom = margenes.calculateBottomPadding() + margenInferiorExtra + 28.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SelectorSegmentadoSeda(
                    opciones = SubPestanaMetas.entries,
                    seleccionada = subPestana,
                    etiqueta = { opcion ->
                        stringResource(
                            when (opcion) {
                                SubPestanaMetas.TOPES -> R.string.metas_tab_topes
                                SubPestanaMetas.AHORRO -> R.string.metas_tab_ahorro
                            },
                        )
                    },
                    onSeleccionar = { subPestana = it },
                )

                when (subPestana) {
                    SubPestanaMetas.TOPES -> {
                        val resumen = estadoTopes.resumen
                        if (resumen == null || resumen.topes.isEmpty()) {
                            EstadoVacioTopes(
                                categoriasSugeridas = estadoTopes.categoriasSinTope.take(3),
                                puedeAgregar = estadoTopes.categoriasSinTope.isNotEmpty(),
                                onElegirCategoria = { topes.abrirNuevoTope(it) },
                                onAgregarTope = { topes.abrirNuevoTope() },
                            )
                        } else {
                            TarjetaResumenTopes(
                                resumen = resumen,
                                puedeAgregarMas = estadoTopes.categoriasSinTope.isNotEmpty(),
                                onAgregarTope = { topes.abrirNuevoTope() },
                            )

                            resumen.topes.forEach { analisis ->
                                // Con llave: si el gasto cambia el orden, cada barra sigue siendo la de su categoría.
                                key(analisis.categoria.id) {
                                    TarjetaTopeCategoria(
                                        analisis = analisis,
                                        resumen = resumen,
                                        onClick = { topes.abrirDetalleTope(analisis.categoria.id) },
                                    )
                                }
                            }
                        }
                    }

                    SubPestanaMetas.AHORRO -> {
                        ContenidoAhorro(
                            resumen = estadoAhorro.resumen,
                            onNuevaMeta = ahorro::abrirNuevaMeta,
                            onAportar = { ahorro.abrirMovimientoMeta(it, TipoMovimientoMeta.APORTAR) },
                            onRetirar = { ahorro.abrirMovimientoMeta(it, TipoMovimientoMeta.RETIRAR) },
                            onVerDetalle = ahorro::abrirDetalleMeta,
                        )
                    }
                }
            }
        }
    }

    editorTope?.let { actual ->
        val sugerencia = actual.categoriaId?.let { estadoTopes.sugerenciasPorCategoria[it] }
        DialogoTope(
            editor = actual,
            categoriasDisponibles = estadoTopes.categoriasSinTope,
            sugerencia = sugerencia,
            onElegirCategoria = topes::elegirCategoriaTope,
            onCambiarMonto = topes::cambiarMontoTope,
            onUsarSugerencia = topes::aplicarSugerenciaTope,
            onGuardar = topes::guardarTope,
            onCerrar = topes::cerrarEditorTope,
        )
    }

    detalleTopeId?.let { id ->
        val resumen = estadoTopes.resumen
        val analisis = resumen?.topes?.firstOrNull { it.categoria.id == id }
        if (resumen != null && analisis != null) {
            HojaDetalleTope(
                analisis = analisis,
                resumen = resumen,
                onEditar = { topes.abrirEditarTope(analisis) },
                onEliminar = { topes.pedirEliminarTope(analisis) },
                onCerrar = topes::cerrarDetalleTope,
                onTocarMovimiento = { mov -> mov.movimiento.id?.let(onEditarMovimiento) },
            )
        }
    }

    topePorEliminar?.let { actual ->
        DialogoConfirmarEliminarTope(
            eliminacion = actual,
            onConfirmar = topes::confirmarEliminarTope,
            onCancelar = topes::cancelarEliminarTope,
        )
    }

    editorMeta?.let { actual ->
        DialogoMeta(
            editor = actual,
            onEditar = ahorro::editarMeta,
            onGuardar = ahorro::guardarMeta,
            onCerrar = ahorro::cerrarEditorMeta,
        )
    }

    movimientoMeta?.let { actual ->
        val resumen = estadoAhorro.resumen
        val analisisVivo = (resumen?.metasActivas.orEmpty() + resumen?.metasArchivadas.orEmpty())
            .firstOrNull { it.meta.id == actual.analisis.meta.id }
            ?: actual.analisis
        DialogoMovimientoMeta(
            dialogo = actual,
            analisisVivo = analisisVivo,
            onCambiarMonto = ahorro::cambiarMontoMovimientoMeta,
            onSumarMonto = ahorro::sumarMontoMovimientoMeta,
            onCambiarArchivarAlVaciar = ahorro::cambiarArchivarAlVaciar,
            onConfirmar = ahorro::confirmarMovimientoMeta,
            onCerrar = ahorro::cerrarMovimientoMeta,
            onCambiarRegistrarComoGasto = ahorro::cambiarRegistrarComoGasto,
        )
    }

    detalleMetaId?.let { id ->
        val resumen = estadoAhorro.resumen
        val analisis = (resumen?.metasActivas.orEmpty() + resumen?.metasArchivadas.orEmpty())
            .firstOrNull { it.meta.id == id }
        if (analisis != null) {
            key(id) {
                HojaDetalleMeta(
                    analisis = analisis,
                    accionDetalle = accionDetalleMeta,
                    onAportar = { ahorro.abrirMovimientoMeta(analisis, TipoMovimientoMeta.APORTAR) },
                    onRetirar = { ahorro.abrirMovimientoMeta(analisis, TipoMovimientoMeta.RETIRAR) },
                    onEditar = { ahorro.abrirEditarMeta(analisis.meta) },
                    onAlternarArchivar = { ahorro.alternarArchivarMeta(analisis.meta) },
                    onEliminar = { ahorro.pedirEliminarMeta(analisis.meta) },
                    onCerrar = ahorro::cerrarDetalleMeta,
                    aportes = aportesDetalle,
                )
            }
        }
    }

    metaPorEliminar?.let { actual ->
        DialogoConfirmarEliminarMeta(
            eliminacion = actual,
            onConfirmar = ahorro::confirmarEliminarMeta,
            onCancelar = ahorro::cancelarEliminarMeta,
        )
    }
}

@Composable
private fun EstadoVacioTopes(
    categoriasSugeridas: List<Cuenta>,
    puedeAgregar: Boolean,
    onElegirCategoria: (CuentaId) -> Unit,
    onAgregarTope: () -> Unit,
) {
    TarjetaFinanzas(Modifier.fillMaxWidth().tarjetaCompartida()) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.metas_topes_vacio_titulo),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.metas_topes_vacio_texto),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (categoriasSugeridas.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.metas_topes_sugeridas_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        categoriasSugeridas.forEach { categoria ->
                            AssistChip(
                                onClick = { onElegirCategoria(categoria.id) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(iconoDeCategoria(categoria)),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = { Text(categoria.nombre) },
                            )
                        }
                    }
                }
            }

            if (puedeAgregar) {
                Spacer(Modifier.height(2.dp))

                BotonPrincipal(
                    texto = stringResource(R.string.metas_agregar_tope),
                    onClick = onAgregarTope,
                )
            }
        }
    }
}

@Composable
private fun TarjetaResumenTopes(
    resumen: ResumenTopesMes,
    puedeAgregarMas: Boolean,
    onAgregarTope: () -> Unit,
) {
    TarjetaFinanzas(Modifier.fillMaxWidth().tarjetaCompartida()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(
                        R.string.metas_topes_mes_dia,
                        resumen.hoy.formatoMes(),
                        resumen.diaDelMes,
                        resumen.diasDelMes,
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                InsigniaRitmoTope(resumen.ritmoGlobal)
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.metas_topes_gastado_titulo),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.Bottom,
                ) {
                    TextoMontoAnimado(
                        monto = resumen.totalGastado,
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (resumen.ritmoGlobal == EstadoRitmoTope.EXCEDIDO) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    TextoDiscreto(
                        text = stringResource(R.string.metas_topes_de_limite, resumen.totalLimite.enPantalla()),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
            }

            BarraTopeConRitmo(
                fraccionConsumida = resumen.fraccionGlobal,
                fraccionMes = resumen.fraccionMesTranscurrido,
                ritmo = resumen.ritmoGlobal,
                porcentajeEntero = resumen.porcentajeGlobal,
                diaDelMes = resumen.diaDelMes,
                diasDelMes = resumen.diasDelMes,
            )

            val textoResumen = when {
                resumen.totalExcedente.esPositivo -> stringResource(
                    R.string.metas_topes_excedido_por,
                    resumen.totalExcedente.enPantalla(),
                )
                !resumen.totalRestante.esPositivo -> stringResource(R.string.metas_topes_sin_margen)
                resumen.diasRestantes == 0 -> stringResource(
                    R.string.metas_topes_restante_ultimo_dia,
                    resumen.totalRestante.enPantalla(),
                )
                else -> pluralStringResource(
                    R.plurals.metas_topes_restante_dias,
                    resumen.diasRestantes,
                    resumen.totalRestante.enPantalla(),
                    resumen.diasRestantes,
                )
            }
            TextoDiscreto(
                text = textoResumen,
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = if (resumen.totalExcedente.esPositivo) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )

            val conteos = listOfNotNull(
                if (resumen.cantidadExcedidos > 0) {
                    pluralStringResource(
                        R.plurals.metas_topes_resumen_conteos_excedidos,
                        resumen.cantidadExcedidos,
                        resumen.cantidadExcedidos,
                    )
                } else {
                    null
                },
                if (resumen.cantidadRitmoAlto > 0) stringResource(R.string.metas_topes_resumen_conteos_alto, resumen.cantidadRitmoAlto) else null,
                if (resumen.cantidadEnRitmo > 0) stringResource(R.string.metas_topes_resumen_conteos_bien, resumen.cantidadEnRitmo) else null,
            ).joinToString(" · ")
            if (conteos.isNotEmpty()) {
                Text(
                    text = conteos,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Lo que ningún tope vigila: ayuda a decidir si falta uno.
            if (resumen.gastadoSinTope.esPositivo) {
                TextoDiscreto(
                    text = stringResource(R.string.metas_fuera_de_topes, resumen.gastadoSinTope.enPantalla()),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (puedeAgregarMas) {
                BotonSecundario(
                    texto = stringResource(R.string.metas_agregar_tope),
                    onClick = onAgregarTope,
                )
            }
        }
    }
}

@Composable
private fun TarjetaTopeCategoria(
    analisis: AnalisisTope,
    resumen: ResumenTopesMes,
    onClick: () -> Unit,
) {
    val etiquetaAccion = stringResource(R.string.metas_topes_ver_detalle)
    TarjetaFinanzas(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(
                role = Role.Button,
                onClickLabel = etiquetaAccion,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    IconoEnCirculo(iconoDeCategoria(analisis.categoria), tamano = 36.dp)
                    Text(
                        text = analisis.categoria.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                InsigniaRitmoTope(analisis.ritmo)
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                itemVerticalAlignment = Alignment.Bottom,
            ) {
                TextoMontoAnimado(
                    monto = analisis.gastadoMesActual,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (analisis.ritmo == EstadoRitmoTope.EXCEDIDO) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                TextoDiscreto(
                    text = stringResource(R.string.metas_topes_de_limite, analisis.tope.limiteMensual.enPantalla()),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            BarraTopeConRitmo(
                fraccionConsumida = analisis.fraccionConsumida,
                fraccionMes = resumen.fraccionMesTranscurrido,
                ritmo = analisis.ritmo,
                porcentajeEntero = analisis.porcentajeEntero,
                diaDelMes = resumen.diaDelMes,
                diasDelMes = resumen.diasDelMes,
            )

            TextoDiscreto(
                text = textoEstadoTope(analisis),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = if (analisis.ritmo == EstadoRitmoTope.EXCEDIDO) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

/** Insignia de estado sobre `surfaceContainerLowest` con borde de 1 dp (contraste WCAG AA >= 4.5:1). */
@Composable
internal fun InsigniaRitmoTope(ritmo: EstadoRitmoTope) {
    val (textoRes, colorTexto) = when (ritmo) {
        EstadoRitmoTope.EN_RITMO -> R.string.metas_ritmo_en_ritmo to TemaFinanzas.colores.ingreso
        EstadoRitmoTope.RITMO_ALTO -> R.string.metas_ritmo_alto to TemaFinanzas.colores.aviso
        EstadoRitmoTope.EXCEDIDO -> R.string.metas_ritmo_excedido to MaterialTheme.colorScheme.error
    }
    Insignia(stringResource(textoRes), colorTexto)
}

@Composable
internal fun textoEstadoTope(analisis: AnalisisTope): String = when {
    analisis.excedente.esPositivo -> stringResource(
        R.string.metas_topes_excedido_por,
        analisis.excedente.enPantalla(),
    )
    !analisis.restante.esPositivo -> stringResource(R.string.metas_topes_sin_margen)
    else -> stringResource(
        R.string.metas_topes_restante_por_dia,
        analisis.restante.enPantalla(),
        analisis.disponiblePorDiaRestante.enPantalla(),
    )
}
