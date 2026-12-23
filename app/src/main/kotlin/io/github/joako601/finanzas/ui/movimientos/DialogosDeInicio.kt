package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.ui.cuentas.CuentasViewModel
import io.github.joako601.finanzas.ui.cuentas.SaldoCuenta
import io.github.joako601.finanzas.ui.disponible.EstadoLineaDeTiempo
import io.github.joako601.finanzas.ui.componentes.enPantalla
import androidx.compose.ui.Modifier
import io.github.joako601.finanzas.core.ui.llegaDelDedo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.disponible.LineaDeTiempo
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.libro.MovimientoResumido
import io.github.joako601.finanzas.ui.componentes.DialogoConfirmarEliminar
import io.github.joako601.finanzas.ui.formatoCorto
import io.github.joako601.finanzas.ui.perfil.PreferenciasPrivacidad
import io.github.joako601.finanzas.ui.recurrentes.EstadoRecurrentes
import io.github.joako601.finanzas.ui.recurrentes.RecurrentesViewModel
import io.github.joako601.finanzas.ui.tarjetas.DialogoEditarTarjeta
import io.github.joako601.finanzas.ui.tarjetas.DialogoEstadoDeCuenta
import io.github.joako601.finanzas.ui.tarjetas.DialogoNuevaTarjeta
import io.github.joako601.finanzas.ui.tarjetas.EstadoTarjetas
import io.github.joako601.finanzas.ui.tarjetas.HojaDetalleTarjeta
import io.github.joako601.finanzas.ui.tarjetas.InvitacionesInicio
import io.github.joako601.finanzas.ui.tarjetas.EstadoDeCuentaViewModel
import io.github.joako601.finanzas.ui.tarjetas.PagoTarjetaViewModel
import io.github.joako601.finanzas.ui.tarjetas.TarjetasViewModel

/**
 * Bienvenida del Día 1: una sola vez y solo con el historial vacío (quien actualiza no la ve).
 * Al terminarla, y con los datos cargados, las invitaciones de Inicio. [paso]: 0 = sin decidir,
 * 1..[HOJAS_BIENVENIDA] = abierta, -1 = terminada; lo guarda quien llama porque los diálogos
 * que se abren encima necesitan saber si está abierta.
 */
@Composable
internal fun BienvenidaInicio(
    paso: Int,
    onCambiarPaso: (Int) -> Unit,
    estado: EstadoMovimientos,
    estadoTarjetas: EstadoTarjetas,
    estadoRecurrentes: EstadoRecurrentes,
    linea: LineaDeTiempo?,
    onEditarCuenta: (SaldoCuenta) -> Unit,
    onAgregarCuenta: () -> Unit,
    onAgregarFijo: (SugerenciaFijo?) -> Unit,
    onAgregarTarjeta: () -> Unit,
) {
    val contexto = LocalContext.current
    val privacidad = remember { PreferenciasPrivacidad(contexto) }
    LaunchedEffect(estado.cargando) {
        if (!estado.cargando && paso == 0) {
            onCambiarPaso(if (!privacidad.bienvenidaVista && estado.dias.isEmpty()) 1 else -1)
        }
    }
    val terminar = {
        privacidad.bienvenidaVista = true
        onCambiarPaso(-1)
    }
    if (paso in 1..HOJAS_BIENVENIDA) {
        val fijos = estadoRecurrentes.recurrentes.map { it.recurrente }
        PantallaBienvenida(
            hoja = paso,
            linea = linea,
            // Todo lo anotado; la hoja de cada paso enseña lo suyo y lo de los pasos anteriores.
            renglones = estado.cuentasDeDinero.map { RenglonBienvenida(it.cuenta.nombre, it.saldo, HOJA_DINERO) } +
                fijos.map { RenglonBienvenida(it.nombre, it.montoEstimado, HOJA_FIJOS, it.clase) } +
                estadoTarjetas.tarjetas.map { RenglonBienvenida(it.tarjeta.cuenta.nombre, it.deuda, HOJA_TARJETA, apagado = true) },
            // Un chip ya usado desaparece: evita agregar dos veces la renta.
            sugerencias = SugerenciaFijo.entries.filter { sugerencia ->
                val nombre = stringResource(sugerencia.nombre)
                fijos.none { it.nombre.equals(nombre, ignoreCase = true) }
            },
            acciones = AccionesBienvenida(
                saldoEfectivo = estado.cuentasDeDinero.firstOrNull()?.let { { onEditarCuenta(it) } },
                agregarDebito = onAgregarCuenta,
                agregarFijo = onAgregarFijo,
                agregarTarjeta = onAgregarTarjeta,
                anterior = { if (paso > 1) onCambiarPaso(paso - 1) else terminar() },
                siguiente = { if (paso < HOJAS_BIENVENIDA) onCambiarPaso(paso + 1) else terminar() },
                saltar = terminar,
            ),
        )
    }
    // Tras la bienvenida y con los datos cargados, para no decidir con listas vacías.
    if (paso == -1 && !estadoTarjetas.cargando && !estadoRecurrentes.cargando) {
        InvitacionesInicio(
            hayQueAvisar = estadoTarjetas.tarjetas.isNotEmpty() ||
                estadoRecurrentes.recurrentes.any { it.recurrente.clase == ClaseRegistro.GASTO },
            conMovimientos = estado.dias.isNotEmpty(),
        )
    }
}

/**
 * Hojas y diálogos que se abren sobre Inicio. Recibe los ViewModels porque cablea unas sesenta
 * acciones suyas; cada diálogo, en cambio, solo recibe estado y lambdas. El orden importa:
 * lo que va después se dibuja encima.
 */
@Composable
internal fun DialogosDeInicio(
    viewModel: MovimientosViewModel,
    transferenciaViewModel: TransferenciaViewModel,
    busquedaViewModel: BusquedaViewModel,
    cuentasViewModel: CuentasViewModel,
    tarjetasViewModel: TarjetasViewModel,
    pagoViewModel: PagoTarjetaViewModel,
    estadoDeCuentaViewModel: EstadoDeCuentaViewModel,
    recurrentesViewModel: RecurrentesViewModel,
    estado: EstadoMovimientos,
    estadoTarjetas: EstadoTarjetas,
    /** La línea de tiempo si su hoja está abierta; `null` = cerrada. */
    linea: EstadoLineaDeTiempo?,
    onCerrarLinea: () -> Unit,
    /** Durante la bienvenida la lista está tapada: filtrarla desde una cuenta no se vería. */
    conBienvenida: Boolean,
    porEliminar: MovimientoResumido?,
    onPorEliminar: (MovimientoResumido?) -> Unit,
) {
    val avisoTope by viewModel.avisoTope.collectAsStateWithLifecycle()
    val captura by viewModel.captura.collectAsStateWithLifecycle()
    val transferencia by transferenciaViewModel.transferencia.collectAsStateWithLifecycle()
    val errorAlEliminar by viewModel.errorAlEliminar.collectAsStateWithLifecycle()
    val nuevaTarjeta by tarjetasViewModel.nuevaTarjeta.collectAsStateWithLifecycle()
    val edicionTarjeta by tarjetasViewModel.edicionTarjeta.collectAsStateWithLifecycle()
    val detalleTarjetaId by tarjetasViewModel.detalleTarjetaId.collectAsStateWithLifecycle()
    val tasaCetes by tarjetasViewModel.tasaCetes.collectAsStateWithLifecycle()
    val capturaEstado by estadoDeCuentaViewModel.captura.collectAsStateWithLifecycle()

    DialogosDePagos(
        linea = linea,
        onCerrarLinea = onCerrarLinea,
        recurrentesViewModel = recurrentesViewModel,
        pagoViewModel = pagoViewModel,
        cuentasViewModel = cuentasViewModel,
        estadoTarjetas = estadoTarjetas,
        onEliminarPago = { id -> pedirEliminar(id, estado, pagoViewModel::cerrar, onPorEliminar) },
    )

    captura?.let { actual ->
        HojaCaptura(
            captura = actual,
            avisoTope = avisoTope,
            tasaReferencia = tasaCetes,
            categorias = estado.categoriasPara(actual),
            cuentas = estado.cuentasPara(actual),
            acciones = AccionesCaptura(
                cambiarClase = viewModel::cambiarClase,
                cambiarMonto = viewModel::cambiarMonto,
                dictar = viewModel::aplicarDictado,
                elegirCategoria = viewModel::elegirCategoria,
                elegirCuenta = viewModel::elegirCuenta,
                cambiarFecha = viewModel::cambiarFecha,
                cambiarNota = viewModel::cambiarNota,
                elegirMeses = viewModel::elegirMeses,
                guardar = viewModel::guardarCaptura,
                cerrar = viewModel::cerrarCaptura,
                agregarCuenta = cuentasViewModel::abrirNuevaCuenta,
                eliminar = actual.editando?.let { id -> { pedirEliminar(id, estado, viewModel::cerrarCaptura, onPorEliminar) } },
                repetirHoy = viewModel::repetirHoy.takeIf { actual.editando != null },
                escanear = { viewModel.aplicarEscaneo(it.fragmentos, it.qr) },
            ),
        )
    }

    transferencia?.let { actual ->
        DialogoTransferencia(
            transferencia = actual,
            cuentas = actual.cuentas,
            acciones = AccionesTransferencia(
                editar = transferenciaViewModel::editar,
                guardar = transferenciaViewModel::guardar,
                eliminar = actual.editando?.let { id -> { pedirEliminar(id, estado, transferenciaViewModel::cerrar, onPorEliminar) } },
                cerrar = transferenciaViewModel::cerrar,
                repetirHoy = transferenciaViewModel::repetirHoy.takeIf { actual.editando != null },
            ),
        )
    }

    nuevaTarjeta?.let { actual ->
        DialogoNuevaTarjeta(
            nueva = actual,
            onEditar = tarjetasViewModel::editarNuevaTarjeta,
            onGuardar = tarjetasViewModel::guardarNuevaTarjeta,
            onCerrar = tarjetasViewModel::cerrarNuevaTarjeta,
        )
    }

    edicionTarjeta?.let { actual ->
        DialogoEditarTarjeta(
            edicion = actual,
            onEditar = tarjetasViewModel::editarTarjetaExistente,
            onGuardar = tarjetasViewModel::guardarEdicionTarjeta,
            onCerrar = tarjetasViewModel::cerrarEdicionTarjeta,
            onPedirArchivar = tarjetasViewModel::pedirArchivarTarjeta,
            onCancelarArchivar = tarjetasViewModel::cancelarArchivarTarjeta,
            onArchivar = tarjetasViewModel::archivarTarjeta,
        )
    }

    detalleTarjetaId?.let { id ->
        estadoTarjetas.tarjetas.firstOrNull { it.tarjeta.id == id }?.let { resumen ->
            HojaDetalleTarjeta(
                resumen = resumen,
                onEditarTarjeta = { tarjetasViewModel.abrirEdicionTarjeta(resumen.tarjeta) },
                onCapturarEstado = { estadoDeCuentaViewModel.abrir(resumen) },
                onPagar = { pagoViewModel.abrir(resumen) },
                onDevolucion = { viewModel.abrirCaptura(devolucionA = resumen.tarjeta.id) },
                onCerrar = tarjetasViewModel::cerrarDetalle,
                onEditarEstado = { estadoDeCuentaViewModel.abrirEdicion(resumen.tarjeta, it) },
                onElegirAjuste = { tarjetasViewModel.elegirAjusteInhabil(resumen.tarjeta.id, it) },
            )
        }
    }

    capturaEstado?.let { actual ->
        DialogoEstadoDeCuenta(
            captura = actual,
            onEditar = estadoDeCuentaViewModel::editar,
            onGuardar = estadoDeCuentaViewModel::guardar,
            onCerrar = estadoDeCuentaViewModel::cerrar,
            onPedirEliminar = estadoDeCuentaViewModel::pedirEliminar,
            onCancelarEliminar = estadoDeCuentaViewModel::cancelarEliminar,
            onEliminar = estadoDeCuentaViewModel::eliminar,
        )
    }

    // Va después de los demás para que, al abrirse desde "+ Agregar cuenta", su ventana siempre
    // quede encima incluso tras rotar la pantalla.
    val sufijoDebito = stringResource(R.string.sufijo_debito)
    val sufijoCredito = stringResource(R.string.sufijo_credito)
    DialogoDeCuenta(
        viewModel = cuentasViewModel,
        onCreada = { cuentaId ->
            // Queda elegida en la hoja que abrió "+ Agregar cuenta", si había una.
            viewModel.seleccionarCuentaCreada(cuentaId)
            pagoViewModel.seleccionarCuenta(cuentaId)
            recurrentesViewModel.seleccionarCuentaRegistro(cuentaId)
        },
        onElegirCredito = { nombre, terminacion ->
            // "BBVA débito" pasa como "BBVA crédito"; solo se cambia la palabra final.
            val conSufijo = nombre.removeSuffix(" $sufijoDebito").let { if (it != nombre) "$it $sufijoCredito" else it }
            tarjetasViewModel.abrirNuevaTarjeta(conSufijo, terminacion)
        },
        onVerMovimientos = busquedaViewModel::verMovimientosDe.takeIf { !conBienvenida },
    )

    if (errorAlEliminar) {
        AlertDialog(
            modifier = Modifier.llegaDelDedo(),
            onDismissRequest = viewModel::consumirErrorAlEliminar,
            text = { Text(stringResource(R.string.error_al_eliminar)) },
            confirmButton = {
                TextButton(onClick = viewModel::consumirErrorAlEliminar) { Text(stringResource(R.string.aceptar)) }
            },
        )
    }

    porEliminar?.let { movimiento ->
        // Un gasto o un ingreso se borra rasgando su ticket; lo demás, con el diálogo de siempre.
        if (movimiento.clase == ClaseMovimiento.GASTO || movimiento.clase == ClaseMovimiento.INGRESO) {
            TicketEliminar(
                movimiento = movimiento,
                onConfirmar = {
                    viewModel.eliminar(movimiento.movimiento)
                    onPorEliminar(null)
                },
                onCancelar = { onPorEliminar(null) },
            )
            return@let
        }
        val esSaldo = movimiento.clase == ClaseMovimiento.SALDO_INICIAL
        DialogoConfirmarEliminar(
            titulo = stringResource(R.string.eliminar_movimiento_pregunta),
            texto = listOfNotNull(
                etiqueta(movimiento),
                // Su descripción repite el nombre de arriba; lo que falta es de quién o de qué cuenta es.
                movimiento.cuenta?.nombre?.takeIf { esSaldo },
                movimiento.monto.enPantalla(),
                movimiento.movimiento.fecha.formatoCorto(),
                movimiento.movimiento.descripcion.ifBlank { null }?.takeIf { !esSaldo },
            ).joinToString("\n"),
            onConfirmar = {
                viewModel.eliminar(movimiento.movimiento)
                onPorEliminar(null)
            },
            onCancelar = { onPorEliminar(null) },
        )
    }
}

/** Cierra el formulario de edición y abre la confirmación de borrado del mismo movimiento. */
private fun pedirEliminar(
    id: MovimientoId,
    estado: EstadoMovimientos,
    cerrar: () -> Unit,
    confirmar: (MovimientoResumido) -> Unit,
) {
    val resumen = estado.dias.firstNotNullOfOrNull { dia -> dia.movimientos.firstOrNull { it.movimiento.id == id } } ?: return
    cerrar()
    confirmar(resumen)
}
