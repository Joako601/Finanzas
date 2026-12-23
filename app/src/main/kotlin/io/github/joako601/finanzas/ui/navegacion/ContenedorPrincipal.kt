package io.github.joako601.finanzas.ui.navegacion

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.first
import io.github.joako601.finanzas.widget.Accesos
import io.github.joako601.finanzas.ui.componentes.PaginaDePestana
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import io.github.joako601.finanzas.ui.componentes.rememberDineroEnCamino
import io.github.joako601.finanzas.ui.componentes.LocalDineroEnCamino
import io.github.joako601.finanzas.ui.componentes.CapaDineroEnCamino
import io.github.joako601.finanzas.ui.perfil.PreferenciasPrivacidad
import io.github.joako601.finanzas.ui.componentes.LocalMontosOcultos
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.ui.movimientos.MovimientosViewModel
import io.github.joako601.finanzas.ui.recurrentes.RecurrentesViewModel
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.ui.metas.GastoDesdeRetiro
import io.github.joako601.finanzas.ui.analisis.PantallaAnalisis
import io.github.joako601.finanzas.ui.metas.PantallaMetas
import io.github.joako601.finanzas.ui.movimientos.PantallaMovimientos
import io.github.joako601.finanzas.ui.perfil.CuentaPerfil
import io.github.joako601.finanzas.ui.perfil.PantallaPerfil
import io.github.joako601.finanzas.ui.perfil.SubpantallaPerfil

/**
 * Contenedor principal con la [BarraNavegacionInferior] de 4 apartados flotando sobre el
 * contenido con difuminado superior progresivo.
 *
 * - Tab 1 ([PestanaPrincipal.INICIO]): conecta con [PantallaMovimientos].
 * - Tab 2 ([PestanaPrincipal.ANALISIS]): conecta con [PantallaAnalisis] (curva de liquidez
 *   histórica + proyección a 30 días, flujo del periodo y gastos por categoría).
 * - Tab 3 ([PestanaPrincipal.METAS]): conecta con [PantallaMetas] (topes mensuales por categoría
 *   con ritmo del mes y apartados de ahorro).
 * - Tab 4 ([PestanaPrincipal.PERFIL]): conecta con [PantallaPerfil] (cuenta si la hay, respaldo
 *   cifrado, CSV y recordatorios).
 *
 * @param cuenta datos de la cuenta nube para el Perfil.
 * @param mercado contenido de la 5.ª pestaña ([PestanaPrincipal.MERCADO]), recibe el margen
 *   inferior; `null` la oculta (sin sesión ni datos). Si
 *   desaparece estando abierta, se vuelve a Inicio.
 * - Conserva el estado de UI (scroll de listas) al cambiar de pestaña mediante [rememberSaveableStateHolder].
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ContenedorPrincipal(
    cuenta: CuentaPerfil,
    mercado: (@Composable (margenInferior: Dp) -> Unit)? = null,
) {
    var pestanaActual by rememberSaveable { mutableStateOf(PestanaPrincipal.INICIO) }
    val sinMercado = mercado == null
    LaunchedEffect(sinMercado) {
        if (sinMercado && pestanaActual == PestanaPrincipal.MERCADO) pestanaActual = PestanaPrincipal.INICIO
    }
    val pestanas = remember(sinMercado) {
        PestanaPrincipal.entries.filter { !sinMercado || it != PestanaPrincipal.MERCADO }
    }
    var subpantallaPerfil by rememberSaveable { mutableStateOf(SubpantallaPerfil.NINGUNA) }
    // Categoría tocada en Análisis que Metas debe abrir; se consume al atenderla.
    var categoriaParaMetas by remember { mutableStateOf<CuentaId?>(null) }
    // Retiro de un apartado que Inicio debe abrir como gasto; se consume al atenderlo.
    var gastoParaInicio by remember { mutableStateOf<GastoDesdeRetiro?>(null) }
    // Movimiento tocado en el detalle de un tope que Inicio debe abrir para editar.
    var movimientoParaEditar by remember { mutableStateOf<MovimientoId?>(null) }
    val guardadorEstado = rememberSaveableStateHolder()
    // Modo discreto: arranca como diga Perfil → Privacidad y el ojo lo cambia en la sesión.
    val contexto = LocalContext.current
    var montosOcultos by rememberSaveable { mutableStateOf(PreferenciasPrivacidad(contexto).iniciarOculto) }
    val alternarMontos = { montosOcultos = !montosOcultos }

    // Si el usuario está en las pestañas 2, 3 o 4, el botón Atrás regresa primero a Inicio.
    BackHandler(enabled = pestanaActual != PestanaPrincipal.INICIO) {
        pestanaActual = PestanaPrincipal.INICIO
    }

    // "Deshacer" tras eliminar un movimiento u omitir un pago fijo, en cualquier pestaña.
    val movimientosViewModel: MovimientosViewModel = viewModel(factory = MovimientosViewModel.Fabrica)
    val recurrentesViewModel: RecurrentesViewModel = viewModel(factory = RecurrentesViewModel.Fabrica)
    // Registrar o dictar desde el widget o el ícono (D-034). Una captura a medias no se pisa.
    val pedido by Accesos.pedido.collectAsStateWithLifecycle()
    LaunchedEffect(pedido) {
        val accion = pedido ?: return@LaunchedEffect
        pestanaActual = PestanaPrincipal.INICIO
        movimientosViewModel.estado.first { !it.cargando }
        if (movimientosViewModel.captura.value == null) movimientosViewModel.abrirCaptura(porVoz = accion == Accesos.DICTAR)
        Accesos.pedido.value = null
    }
    val avisos = remember { SnackbarHostState() }
    val camino = rememberDineroEnCamino()
    val textoEliminado = stringResource(R.string.movimiento_eliminado)
    val textoOmitido = stringResource(R.string.pago_omitido)
    val textoDeshacer = stringResource(R.string.deshacer)
    val textoError = stringResource(R.string.error_al_guardar)
    // collect y no collectLatest: si se borran dos seguidos, cada uno conserva su "Deshacer" (van en fila).
    LaunchedEffect(camino) {
        launch {
            movimientosViewModel.registrados.collect { launch { camino.registrar(it, origen = camino.botonGuardar) } }
        }
        launch {
            // Un pago fijo no pasa por la hoja de captura: su píldora nace de su fila.
            recurrentesViewModel.registrados.collect { launch { camino.registrar(it, origen = camino.filaTocada?.lugar) } }
        }
        launch {
            movimientosViewModel.eliminados.collect { m ->
                launch { camino.eliminar(m.id) }
                // Aparte: si otro aviso sigue en pantalla, este espera su turno pero el dinero ya se mueve.
                launch {
                    if (avisos.showSnackbar(textoEliminado, textoDeshacer, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed &&
                        !movimientosViewModel.restaurar(m).await()
                    ) {
                        avisos.showSnackbar(textoError)
                    }
                }
            }
        }
        recurrentesViewModel.omitidos.collect { r ->
            if (avisos.showSnackbar(textoOmitido, textoDeshacer, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed &&
                !recurrentesViewModel.deshacerOmitir(r).await()
            ) {
                avisos.showSnackbar(textoError)
            }
        }
    }

    // Modo discreto en todas las pestañas: ninguna deja ver montos si el ojo está cerrado.
    CompositionLocalProvider(LocalMontosOcultos provides montosOcultos, LocalDineroEnCamino provides camino) {
        Box(modifier = Modifier.fillMaxSize()) {
            SharedTransitionLayout {
                AnimatedContent(
                    targetState = pestanaActual,
                    // El movimiento es de cada página ([PaginaDePestana]), no del contenedor.
                    transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                    label = "navegacionInferior",
                    modifier = Modifier
                        .fillMaxSize()
                        .semantics {
                            isTraversalGroup = true
                            traversalIndex = 0f
                        },
                ) { pestana ->
                    PaginaDePestana(this@SharedTransitionLayout) {
                        guardadorEstado.SaveableStateProvider(key = pestana) {
                            when (pestana) {
                                PestanaPrincipal.INICIO -> PantallaMovimientos(
                                    margenInferiorExtra = AlturaTotalBarraInferior,
                                    onAlternarMontos = alternarMontos,
                                    gastoPedido = gastoParaInicio,
                                    onGastoAtendido = { gastoParaInicio = null },
                                    movimientoPedido = movimientoParaEditar,
                                    onMovimientoAtendido = { movimientoParaEditar = null },
                                )

                                PestanaPrincipal.ANALISIS -> PantallaAnalisis(
                                    margenInferiorExtra = AlturaTotalBarraInferior,
                                    onAlternarMontos = alternarMontos,
                                    onTocarCategoria = {
                                        categoriaParaMetas = it
                                        pestanaActual = PestanaPrincipal.METAS
                                    },
                                    onEditarMovimiento = {
                                        movimientoParaEditar = it
                                        pestanaActual = PestanaPrincipal.INICIO
                                    },
                                )

                                PestanaPrincipal.METAS -> PantallaMetas(
                                    margenInferiorExtra = AlturaTotalBarraInferior,
                                    categoriaPedida = categoriaParaMetas,
                                    onAlternarMontos = alternarMontos,
                                    onCategoriaAtendida = { categoriaParaMetas = null },
                                    onRegistrarGasto = {
                                        gastoParaInicio = it
                                        pestanaActual = PestanaPrincipal.INICIO
                                    },
                                    onEditarMovimiento = {
                                        movimientoParaEditar = it
                                        pestanaActual = PestanaPrincipal.INICIO
                                    },
                                )

                                PestanaPrincipal.MERCADO -> mercado?.invoke(AlturaTotalBarraInferior)

                                PestanaPrincipal.PERFIL -> PantallaPerfil(
                                    cuenta = cuenta,
                                    subpantalla = subpantallaPerfil,
                                    onSubpantalla = { subpantallaPerfil = it },
                                    margenInferiorExtra = AlturaTotalBarraInferior,
                                )
                            }
                        }
                    }
                }
            }

            CapaDineroEnCamino(camino)

            BarraNavegacionInferior(
                seleccionada = pestanaActual,
                pestanas = pestanas,
                onSeleccionar = {
                    // Salir de Perfil, o volver a tocarlo, lo deja en su raíz (patrón de pestañas iOS).
                    if (it != PestanaPrincipal.PERFIL || pestanaActual == PestanaPrincipal.PERFIL) {
                        subpantallaPerfil = SubpantallaPerfil.NINGUNA
                    }
                    pestanaActual = it
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .semantics {
                        isTraversalGroup = true
                        traversalIndex = 1f
                    },
            )

            SnackbarHost(
                avisos,
                Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = AlturaBarraNavegacion),
            ) { datos ->
                // Tinta sobre papel: el tema no define los colores inverse* y saldrían los morados de Material.
                Snackbar(
                    datos,
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.onSurface,
                    contentColor = MaterialTheme.colorScheme.surface,
                    actionColor = MaterialTheme.colorScheme.surface,
                )
            }
        }
    }
}
