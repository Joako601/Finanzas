package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.core.domain.libro.CatalogoInicial
import io.github.joako601.finanzas.core.domain.recurrentes.Recurrente
import io.github.joako601.finanzas.ui.componentes.textoEditable
import io.github.joako601.finanzas.ui.cuentas.UltimaCuentaUsada
import io.github.joako601.finanzas.ui.cuentas.estadoCuentas
import io.github.joako601.finanzas.ui.dictado.PalabrasDictado
import io.github.joako601.finanzas.ui.dictado.PreferenciaPalabrasDictado
import io.github.joako601.finanzas.ui.intentar
import io.github.joako601.finanzas.ui.guardar
import io.github.joako601.finanzas.ui.cerrar
import io.github.joako601.finanzas.ui.editar
import io.github.joako601.finanzas.ui.componentes.RegistroGuardado
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.metas.AvisoTope
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoResumido
import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.libro.ResultadoRegistro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.totalEnCuentas
import io.github.joako601.finanzas.ui.hoy
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import io.github.joako601.finanzas.core.domain.dinero.evaluarMonto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import io.github.joako601.finanzas.core.domain.metas.TopeCategoria
import io.github.joako601.finanzas.core.domain.escaneo.Comprobante
import io.github.joako601.finanzas.core.domain.escaneo.Fragmento
import io.github.joako601.finanzas.core.domain.escaneo.leerComprobante
import io.github.joako601.finanzas.core.domain.voz.MovimientoDictado
import io.github.joako601.finanzas.core.domain.voz.interpretarMovimiento
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import io.github.joako601.finanzas.core.domain.aviso.AvisoPendiente
import io.github.joako601.finanzas.core.domain.aviso.RepositorioAvisos
import io.github.joako601.finanzas.lectura.CuentasPorBanco
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.toKotlinLocalDate

/**
 * ViewModel de la pantalla principal.
 *
 * Flujo unidireccional: la pantalla lee [estado] y [captura], y solo los cambia llamando
 * funciones de aquí. Transferir ([TransferenciaViewModel]) y buscar ([BusquedaViewModel]) van
 * aparte. El ViewModel sobrevive a rotaciones de pantalla; lo que el usuario estaba
 * capturando no se pierde al girar el teléfono.
 */
class MovimientosViewModel(
    private val repositorio: RepositorioLibro,
    private val servicio: ServicioLibro,
    private val fechaDeHoy: () -> LocalDate,
    private val ultimaCuentaUsada: UltimaCuentaUsada = UltimaCuentaUsada.EnMemoria(),
    private val palabrasDictado: PalabrasDictado = PalabrasDictado.EnMemoria(),
    topes: Flow<List<TopeCategoria>> = flowOf(emptyList()),
    private val avisosBancarios: RepositorioAvisos? = null,
    private val cuentasPorBanco: CuentasPorBanco = CuentasPorBanco.EnMemoria(),
    private val avanzarFijo: suspend (Recurrente) -> Unit = {},
) : ViewModel() {

    /** Movimientos que sugirieron los avisos de los bancos, del más reciente al más viejo. */
    val avisosPendientes: StateFlow<List<AvisoPendiente>> = avisosBancarios?.observarPendientes()
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        ?: MutableStateFlow(emptyList())

    /**
     * Abre la hoja llena con lo que dijo el aviso; el usuario confirma o corrige. La cuenta es
     * la que se usó la última vez con ese banco; la categoría se adivina por el comercio.
     * Con [fijo], el usuario dijo que es ese pago o cobro fijo: mandan su nombre, categoría y cuenta.
     */
    fun revisarAviso(pendiente: AvisoPendiente, fijo: Recurrente? = null) {
        abrirCaptura()
        val aviso = pendiente.aviso
        cambiarClase(aviso.clase)
        cambiarMonto(aviso.monto.textoEditable())
        val e = estado.value
        val cuentas = e.cuentasDeDinero.map { it.cuenta.id } + e.tarjetas.map { it.id }
        cuentasPorBanco.de(pendiente.paquete)?.takeIf { it in cuentas }?.let(::elegirCuenta)
        aviso.detalle?.let { detalle ->
            val categorias = if (aviso.clase == ClaseRegistro.GASTO) e.categoriasDeGasto else e.categoriasDeIngreso
            interpretarMovimiento(detalle, categorias, emptyList(), categorias.associate { it.id to palabrasDictado.de(it.nombre) })
                .categoriaId?.let(::elegirCategoria)
            cambiarNota(detalle)
        }
        fijo?.let {
            cambiarNota(it.nombre)
            elegirCategoria(it.categoria)
            it.cuenta?.takeIf { id -> id in cuentas }?.let(::elegirCuenta)
        }
        cambiarFecha(pendiente.fecha())
        _captura.editar { it.copy(aviso = pendiente, fijo = fijo) }
    }

    fun descartarAviso(pendiente: AvisoPendiente) {
        viewModelScope.launch { avisosBancarios?.quitar(pendiente.id) }
    }


    val estado: StateFlow<EstadoMovimientos> = combine(
        repositorio.observarCuentas(),
        repositorio.observarSaldos(),
        repositorio.observarMovimientos(),
    ) { cuentas, saldos, movimientos ->
        val activas = cuentas.filterNot { it.archivada }
        val deCuentas = estadoCuentas(cuentas, saldos)
        val dias = diasDe(movimientos, cuentas.associateBy { it.id })
        EstadoMovimientos(
            cargando = false,
            cuentasDeDinero = deCuentas.cuentasDeDinero,
            tarjetas = deCuentas.tarjetas,
            totalEnCuentas = totalEnCuentas(cuentas, saldos),
            categoriasDeGasto = ordenarPorUso(activas.filter { it.tipo == TipoCuenta.GASTO }, dias, fechaDeHoy()),
            categoriasDeIngreso = ordenarPorUso(activas.filter { it.tipo == TipoCuenta.INGRESO }, dias, fechaDeHoy()),
            dias = dias,
            archivadas = deCuentas.archivadas,
            personas = deCuentas.personas,
            saldos = saldos,
            categoriasArchivadas = cuentas.filter { it.archivada && (it.tipo == TipoCuenta.GASTO || it.tipo == TipoCuenta.INGRESO) },
        )
    }
        // Agrupar y resumir no debe correr en el hilo de la interfaz.
        .flowOn(Dispatchers.Default)
        // Mientras la pantalla esté visible se mantiene suscrito; 5 s de gracia evitan
        // reconsultar la base en una rotación de pantalla.
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoMovimientos())

    private val _captura = MutableStateFlow<Captura?>(null)
    val captura: StateFlow<Captura?> = _captura.asStateFlow()

    /** Aviso de tope de la captura abierta; `null` sin captura o lejos del tope. */
    val avisoTope: StateFlow<AvisoTope?> = combine(_captura, estado, topes) { c, e, t ->
        c?.let { avisoTope(it, t, e.dias, e.categoriasDeGasto + e.categoriasArchivadas) }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _registrados = Channel<RegistroGuardado>(Channel.BUFFERED)

    /** Cada gasto o ingreso recién capturado (no los editados), para mostrar a dónde fue el dinero. */
    val registrados: Flow<RegistroGuardado> = _registrados.receiveAsFlow()

    /**
     * Última cuenta usada, para preseleccionarla y ahorrar un toque; sobrevive a cerrar la app.
     * Se lee al momento de usarla: Cuentas la cambia al crear, archivar o elegirla en Perfil.
     */
    private var ultimaCuenta: CuentaId?
        get() = ultimaCuentaUsada.actual.value
        set(valor) = ultimaCuentaUsada.guardar(valor)

    /** La cuenta recién creada desde "+ Agregar cuenta" de la hoja de captura queda elegida. */
    fun seleccionarCuentaCreada(id: CuentaId) = _captura.editar { it.copy(cuentaId = id, errores = it.errores - ErrorRegistro.SIN_CUENTA) }

    // ---- Captura de gasto o ingreso ----

    /** Llena la hoja con lo que se entendió al dictar. `false` si no se reconoció nada. */
    fun aplicarDictado(frase: String): Boolean {
        val e = estado.value
        val r = palabrasDictado.entender(frase, e.categoriasDeGasto + e.categoriasDeIngreso, e.cuentasDeDinero.map { it.cuenta } + e.tarjetas)
        return llenar(r, fechaDeHoy().minus(1, DateTimeUnit.DAY).takeIf { r.ayer })
    }

    /** Llena la hoja con un ticket: gasto, monto, fecha y comercio (nota y categoría). `false` si no se leyó nada. */
    fun aplicarEscaneo(fragmentos: List<Fragmento>, qr: String?): Boolean {
        val t = leerComprobante(fragmentos, qr, fechaDeHoy())
        if (t == Comprobante(null, null, null)) return false
        val categoria = t.comercio?.let { palabrasDictado.entender(it, estado.value.categoriasDeGasto, emptyList()).categoriaId }
        return llenar(MovimientoDictado(ClaseRegistro.GASTO, t.monto, categoria, nota = t.comercio.orEmpty()), t.fecha)
    }

    /** Llena la hoja sin guardar y marca lo que falta (monto o categoría). `false` si no hay nada. */
    private fun llenar(r: MovimientoDictado, fecha: LocalDate?): Boolean {
        if (_captura.value == null || r == MovimientoDictado()) return false
        r.clase?.let(::cambiarClase)
        r.monto?.let { cambiarMonto(it.textoEditable()) }
        r.categoriaId?.let(::elegirCategoria)
        r.cuentaId?.let(::elegirCuenta)
        r.meses?.let(::elegirMeses)
        if (r.nota.isNotEmpty()) cambiarNota(r.nota)
        fecha?.let(::cambiarFecha)
        _captura.editar { c ->
            val faltan = listOf(ErrorRegistro.MONTO_VACIO to c.montoTexto.isBlank(), ErrorRegistro.SIN_CATEGORIA to (c.categoriaId == null))
            c.copy(errores = faltan.filter { it.second }.map { it.first }.toSet())
        }
        return true
    }

    /** [monto] y [nota] llegan prellenados desde "Retirar y registrar gasto" de una meta. */
    /** [devolucionA]: la tarjeta a la que una tienda regresó dinero; abre un ingreso en Reembolsos. */
    fun abrirCaptura(monto: Dinero? = null, nota: String = "", porVoz: Boolean = false, devolucionA: CuentaId? = null) {
        val cuentas = estado.value.cuentasDeDinero.map { it.cuenta.id } + estado.value.tarjetas.map { it.id }
        val preseleccion = ultimaCuenta?.takeIf { it in cuentas } ?: cuentas.firstOrNull()
        _captura.value = Captura(
            fecha = fechaDeHoy(),
            clase = if (devolucionA == null) ClaseRegistro.GASTO else ClaseRegistro.INGRESO,
            cuentaId = devolucionA ?: preseleccion,
            categoriaId = devolucionA?.let { estado.value.categoriasDeIngreso.firstOrNull { it.nombre == CatalogoInicial.REEMBOLSOS }?.id },
            devolucionA = devolucionA,
            montoTexto = monto?.textoEditable().orEmpty(),
            nota = nota,
            porVoz = porVoz,
        )
    }

    fun cerrarCaptura() = _captura.cerrar()

    /** Abre un gasto o ingreso guardado para corregirlo; los demás movimientos no usan esta hoja. */
    fun abrirEdicion(resumen: MovimientoResumido) {
        val movimiento = resumen.movimiento
        val id = movimiento.id ?: return
        val clase = when (resumen.clase) {
            ClaseMovimiento.GASTO -> ClaseRegistro.GASTO
            ClaseMovimiento.INGRESO -> ClaseRegistro.INGRESO
            else -> return
        }
        _captura.value = Captura(
            clase = clase,
            montoTexto = resumen.monto.textoEditable(),
            cuentaId = resumen.cuenta?.id,
            categoriaId = resumen.categoria?.id,
            fecha = movimiento.fecha,
            nota = movimiento.descripcion,
            editando = id,
            archivadas = listOfNotNull(resumen.cuenta, resumen.categoria).filter { it.archivada },
            meses = movimiento.meses,
            devolucionA = resumen.cuenta?.takeIf { clase == ClaseRegistro.INGRESO && it.tipo == TipoCuenta.PASIVO }?.id,
        )
    }

    fun cambiarClase(clase: ClaseRegistro) = editarCaptura {
        // Las categorías de gasto e ingreso son distintas: al cambiar, se borra la elegida.
        // Un ingreso no llega a una tarjeta: si estaba elegida una, se vuelve a la primera cuenta.
        if (it.clase == clase) {
            it
        } else {
            val esTarjeta = estado.value.tarjetas.any { t -> t.id == it.cuentaId } ||
                it.archivadas.any { a -> a.id == it.cuentaId && a.tipo == TipoCuenta.PASIVO }
            val cuenta = if (clase == ClaseRegistro.INGRESO && esTarjeta) {
                estado.value.cuentasDeDinero.firstOrNull()?.cuenta?.id
            } else {
                it.cuentaId
            }
            it.copy(clase = clase, categoriaId = null, cuentaId = cuenta)
        }
    }

    /** Admite una cuenta simple ("940÷4"); se resuelve al validar. */
    fun cambiarMonto(texto: String) = editarCaptura {
        it.copy(montoTexto = limpiarExpresion(texto))
    }

    /** Al editar: cierra la edición y abre una captura nueva con lo mismo, fechada hoy. */
    fun repetirHoy() = _captura.editar { c ->
        Captura(
            clase = c.clase, montoTexto = c.montoTexto, cuentaId = c.cuentaId, categoriaId = c.categoriaId,
            fecha = fechaDeHoy(), nota = c.nota, meses = c.meses, devolucionA = c.devolucionA,
        )
    }

    fun elegirCategoria(id: CuentaId) = editarCaptura { it.copy(categoriaId = id) }

    fun elegirCuenta(id: CuentaId) = editarCaptura { it.copy(cuentaId = id) }

    fun cambiarFecha(fecha: LocalDate) = editarCaptura { it.copy(fecha = fecha) }

    fun cambiarNota(nota: String) = editarCaptura { it.copy(nota = nota) }

    fun elegirMeses(meses: Int?) = editarCaptura { it.copy(meses = meses) }

    fun guardarCaptura() = guardar(_captura) { actual ->
        val cuenta = cuentaDe(actual)
        val categoria = categoriaDe(actual)
        val resultado = servicio.guardarCaptura(
            clase = actual.clase,
            montoTexto = montoCalculado(actual.montoTexto),
            cuenta = cuenta,
            categoria = categoria,
            fecha = actual.fecha,
            nota = actual.nota,
            meses = actual.meses,
            editando = actual.editando,
        ) {
            // El movimiento y el aviso que lo originó cambian juntos: si el proceso muere
            // en medio, el aviso no queda pendiente para registrarse dos veces.
            actual.aviso?.let { avisosBancarios?.quitar(it.id) }
            // Si lo cambió de gasto a ingreso (o al revés), ya no es ese pago fijo.
            actual.fijo?.takeIf { it.clase == actual.clase }?.let { avanzarFijo(it) }
        }
        when (resultado) {
            is ResultadoRegistro.Invalido -> actual.copy(errores = resultado.errores, disponible = resultado.disponible)
            is ResultadoRegistro.Valido -> {
                // Tras una devolución, el siguiente gasto no debe abrir con esa tarjeta.
                if (actual.cuentaId != actual.devolucionA) ultimaCuenta = actual.cuentaId
                actual.aviso?.let { pendiente ->
                    actual.cuentaId?.let { cuentasPorBanco.guardar(pendiente.paquete, it) }
                }
                if (actual.editando == null) {
                    val monto = montoDeCaptura(actual.montoTexto) ?: Dinero.CERO
                    val esDeuda = cuenta?.tipo == TipoCuenta.PASIVO
                    _registrados.send(
                        RegistroGuardado(
                            actual.clase, monto, categoria?.nombre.orEmpty(), categoria, resultado.movimiento.id, mueveSaldo = !esDeuda,
                        ),
                    )
                }
                null
            }
        }
    }

    /**
     * Aplica un cambio al formulario. Los errores solo aparecen después del primer
     * intento de guardar; a partir de ahí se recalculan con cada cambio para que
     * desaparezcan en cuanto el usuario los corrige.
     */
    private fun editarCaptura(cambio: (Captura) -> Captura) = _captura.editar { actual ->
        val nueva = cambio(actual)
        val invalido = if (nueva.errores.isEmpty()) null else revisar(nueva, actual) as? ResultadoRegistro.Invalido
        nueva.copy(errores = invalido?.errores.orEmpty(), disponible = invalido?.disponible)
    }

    /** Revisión en pantalla, con lo que alcanzaba al intentar guardar; la que cuenta la hace [servicio]. */
    private fun revisar(nueva: Captura, antes: Captura): ResultadoRegistro = Registro.desdeCaptura(
        clase = nueva.clase,
        montoTexto = montoCalculado(nueva.montoTexto),
        cuenta = cuentaDe(nueva),
        categoria = categoriaDe(nueva),
        fecha = nueva.fecha,
        nota = nueva.nota,
        meses = nueva.meses,
        disponible = nueva.disponible.takeIf { nueva.cuentaId == antes.cuentaId },
    )

    // Las mismas listas que ofrece la pantalla: una tarjeta en un ingreso cuenta como no elegida.
    private fun cuentaDe(captura: Captura) = estado.value.cuentasPara(captura).firstOrNull { it.id == captura.cuentaId }

    private fun categoriaDe(captura: Captura) = estado.value.categoriasPara(captura).firstOrNull { it.id == captura.categoriaId }

    // ---- Eliminar ----

    private val _errorAlEliminar = MutableStateFlow(false)
    val errorAlEliminar: StateFlow<Boolean> = _errorAlEliminar.asStateFlow()

    fun consumirErrorAlEliminar() {
        _errorAlEliminar.value = false
    }

    private val _eliminados = Channel<Movimiento>(Channel.BUFFERED)

    /** Cada movimiento recién eliminado, para ofrecer "Deshacer". */
    val eliminados: Flow<Movimiento> = _eliminados.receiveAsFlow()

    fun eliminar(movimiento: Movimiento) {
        val id = movimiento.id ?: return
        viewModelScope.launch {
            if (intentar { repositorio.eliminar(id) }) _eliminados.send(movimiento) else _errorAlEliminar.value = true
        }
    }

    // shortcut: deshacer no revisa fondos; regresa el estado previo aunque la cuenta quede en negativo.
    /** Vuelve a registrar un movimiento eliminado, completo; `false` si la base falló. */
    fun restaurar(movimiento: Movimiento): Deferred<Boolean> = viewModelScope.async {
        intentar { repositorio.registrar(movimiento.copy(id = null)) }
    }

    companion object {
        /** Cómo crear este ViewModel con sus dependencias tomadas del contenedor de la app. */
        val Fabrica: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as FinanzasApp
                MovimientosViewModel(
                    repositorio = app.contenedor.repositorioLibro,
                    servicio = app.contenedor.servicioLibro,
                    fechaDeHoy = ::hoy,
                    ultimaCuentaUsada = app.contenedor.ultimaCuentaUsada,
                    palabrasDictado = PreferenciaPalabrasDictado(app),
                    topes = app.contenedor.repositorioMetas.observarTopes(),
                    avisosBancarios = app.contenedor.repositorioAvisos,
                    cuentasPorBanco = app.contenedor.preferenciasLectura,
                    avanzarFijo = app.contenedor.servicioRecurrentes::omitir,
                )
            }
        }
    }
}


/** Lo que admite el campo de monto: dígitos, separadores y operadores. */
internal fun limpiarExpresion(texto: String): String = texto.filter { it.isDigit() || it in ".,+-−×÷*/" }.take(40)

/** El monto escrito o el resultado de la cuenta ("940÷4" → $235), si da más de cero. */
internal fun montoDeCaptura(texto: String): Dinero? = evaluarMonto(texto)?.takeIf { it.esPositivo }

/** El resultado de una cuenta ("940÷4" → "235") si da más de cero; si no, el texto tal cual. */
internal fun montoCalculado(texto: String): String = montoDeCaptura(texto)?.textoEditable() ?: texto

/** El día que trae el texto del aviso o, si no trae, el día local en que llegó. */
internal fun AvisoPendiente.fecha(): LocalDate = aviso.fecha?.date
    ?: java.time.Instant.ofEpochMilli(recibidoMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toKotlinLocalDate()

/** Interpreta una frase con las palabras de cada categoría (sugeridas o propias). */
private fun PalabrasDictado.entender(frase: String, categorias: List<Cuenta>, cuentas: List<Cuenta>) =
    interpretarMovimiento(frase, categorias, cuentas, categorias.associate { it.id to de(it.nombre) })
