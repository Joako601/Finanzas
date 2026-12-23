package io.github.joako601.finanzas.core.domain.analisis

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.dinero.sumar
import io.github.joako601.finanzas.core.domain.disponible.EventoFuturo
import io.github.joako601.finanzas.core.domain.disponible.LineaDeTiempo
import io.github.joako601.finanzas.core.domain.disponible.TipoEvento
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoResumido
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.resumir
import io.github.joako601.finanzas.core.domain.libro.saldosPorCuenta
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Horizontes de análisis del selector superior. [HOY] es solo el día de hoy;
 * [MES] es un mes de calendario (el actual
 * hasta hoy, o uno anterior con las flechas) y [QUINCENA], del 1 al 15 o del 16 a fin de mes;
 * [TRES_MESES], los últimos 90 días.
 */
public enum class PeriodoAnalisis {
    HOY,
    QUINCENA,
    MES,
    TRES_MESES,
}

/** Fase temporal de un punto en la curva unificada de liquidez. */
public enum class FasePuntoLiquidez {
    HISTORICO,
    HOY,
    PROYECCION,
}

/**
 * Un día dentro de la curva unificada de liquidez (pasado real + hoy + próximos 30 días).
 */
public data class PuntoLiquidez(
    val fecha: LocalDate,
    val saldo: Dinero,
    val fase: FasePuntoLiquidez,
    val deltaDia: Dinero,
    val tieneActividad: Boolean,
    val esPuntoMasBajo: Boolean,
    val esPrimerFaltante: Boolean,
    val cantidadMovimientosActivos: Int = 0,
    val eventosFuturos: List<EventoFuturo> = emptyList(),
)

/**
 * Comparativa de entradas (ingresos) vs. salidas (gastos) del periodo seleccionado.
 */
public data class FlujoPeriodo(
    val entradas: Dinero = Dinero.CERO,
    val salidas: Dinero = Dinero.CERO,
    val ritmoDiarioSalidas: Dinero = Dinero.CERO,
    val proporcionSalidas: Float = 0f,
    /** % de cambio de las salidas contra el periodo anterior de igual largo; `null` si antes no hubo salidas. */
    val variacionSalidas: Int? = null,
    /** Salidas pagadas con tarjeta de crédito; el resto salió de efectivo o débito. */
    val salidasConCredito: Dinero = Dinero.CERO,
    /** Transferencias, préstamos y pagos de tarjeta: no son ingreso ni gasto. */
    val entreCuentas: Dinero = Dinero.CERO,
) {
    public val tieneDatos: Boolean get() = entradas.esPositivo || salidas.esPositivo
    public val neto: Dinero get() = entradas - salidas
    public val salidasConDinero: Dinero get() = salidas - salidasConCredito

    /** Qué parte de lo que entró no se gastó; `null` sin entradas. Puede ser negativa. */
    public val tasaAhorro: Int? get() = if (entradas.esPositivo) ((neto.centavos * 100.0) / entradas.centavos).roundToInt() else null
}

/** Entradas y salidas de un día, para el reloj de la tarjeta de flujo. */
public data class FlujoDia(val fecha: LocalDate, val entradas: Dinero, val salidas: Dinero)

/** Patrimonio neto al cierre de un mes; el último es el de hoy. */
public data class CierrePatrimonio(val fecha: LocalDate, val neto: Dinero)

/**
 * Lo que tienes menos lo que debes en tarjetas, hoy. No depende del periodo. [conPersonas] es lo
 * que te deben menos lo que debes: así prestar no baja el patrimonio (D-035).
 */
public data class Patrimonio(val enCuentas: Dinero, val deudaTarjetas: Dinero, val conPersonas: Dinero = Dinero.CERO) {
    public val neto: Dinero get() = enCuentas - deudaTarjetas + conPersonas
}

/**
 * Una fila del ranking de gastos por categoría en barras horizontales 1D.
 */
public data class GastoCategoria(
    val categoriaId: CuentaId?,
    val nombre: String,
    val monto: Dinero,
    val proporcionDelTotal: Float,
    val porcentajeRedondeado: Int,
    val esAgrupacionOtras: Boolean = false,
    val cantidadAgrupadas: Int = 0,
    /** Clave del ícono elegido para una categoría propia; `null` = por nombre. */
    val icono: String? = null,
)

/**
 * Datos calculados para un [PeriodoAnalisis] específico.
 */
public data class CortePeriodoAnalisis(
    val periodo: PeriodoAnalisis,
    /** Días de historia de la curva (siempre termina hoy). */
    val diasHistoricos: Int,
    /** Ventana de flujo y categorías: puede ser un mes anterior completo. */
    val desde: LocalDate,
    val hasta: LocalDate,
    val puntosCurva: List<PuntoLiquidez>,
    val indiceHoy: Int,
    val indicePuntoMasBajo: Int?,
    val indicePrimerFaltante: Int?,
    val saldoMinimoCurva: Dinero,
    val saldoMaximoCurva: Dinero,
    val mostrarLineaCero: Boolean,
    val flujo: FlujoPeriodo,
    /** Base del % de cada categoría: lo que quedó en cuentas al cierre más lo gastado en la ventana. */
    val dineroQueTenias: Dinero = Dinero.CERO,
    val categorias: List<GastoCategoria>,
    /** Todas las categorías sin agrupar, para expandir "Otras categorías". */
    val todasLasCategorias: List<GastoCategoria> = categorias,
    /** Los gastos de la ventana, para ver los de una categoría al tocarla. */
    val gastos: List<MovimientoResumido> = emptyList(),
    val patrimonio: Patrimonio = Patrimonio(Dinero.CERO, Dinero.CERO),
    /** Cada día del reloj: la semana que termina hoy en HOY, el mes o la quincena completos en MES y QUINCENA. */
    val flujoDiario: List<FlujoDia> = emptyList(),
    /** Fecha del primer movimiento; antes no hay datos, así que no son días sin gastar. */
    val primerRegistro: LocalDate? = null,
    /** Hasta seis cierres de mes (desde el primer registro) y hoy al final. */
    val patrimonioMensual: List<CierrePatrimonio> = emptyList(),
)

/**
 * Cálculo puro y determinista de las series históricas y proyecciones para `Análisis`.
 * No depende de Android ni de Compose para poder probarse de forma aislada.
 */
public object CalculadorAnalisis {

    private const val CIERRES_DE_PATRIMONIO = 5

    /** Ventana [desde, hasta] del periodo; [mesDesplazamiento] (≤ 0) aplica a MES y a QUINCENA, cada uno en su unidad. */
    public fun ventana(periodo: PeriodoAnalisis, hoy: LocalDate, mesDesplazamiento: Int = 0): Pair<LocalDate, LocalDate> = when (periodo) {
        PeriodoAnalisis.HOY -> hoy to hoy
        PeriodoAnalisis.MES -> {
            val inicio = LocalDate(hoy.year, hoy.month, 1).plus(mesDesplazamiento, DateTimeUnit.MONTH)
            inicio to minOf(finDePeriodo(periodo, inicio), hoy)
        }
        PeriodoAnalisis.QUINCENA -> {
            // Medios meses contados desde la primera quincena de este mes.
            val medios = (if (hoy.day <= 15) 0 else 1) + mesDesplazamiento
            val inicio = LocalDate(hoy.year, hoy.month, 1).plus(medios.floorDiv(2), DateTimeUnit.MONTH)
                .plus(medios.mod(2) * 15, DateTimeUnit.DAY)
            inicio to minOf(finDePeriodo(periodo, inicio), hoy)
        }
        PeriodoAnalisis.TRES_MESES -> hoy.minus(89, DateTimeUnit.DAY) to hoy
    }

    /**
     * Último día de un mes o de una quincena que empieza en [desde]: el 15 si es la primera, o fin de mes.
     */
    private fun finDePeriodo(periodo: PeriodoAnalisis, desde: LocalDate): LocalDate =
        if (periodo == PeriodoAnalisis.QUINCENA && desde.day == 1) {
            desde.plus(14, DateTimeUnit.DAY)
        } else {
            LocalDate(desde.year, desde.month, 1).plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        }

    /**
     * El periodo anterior del mismo largo, para comparar. En meses: los mismos primeros días
     * del mes anterior (el 1–12 de octubre contra el 1–12 de noviembre), no el mes completo.
     * Igual en quincenas, salvo que ya haya cerrado: entonces se compara con la anterior completa,
     * para no perder el 31.
     */
    public fun ventanaAnterior(periodo: PeriodoAnalisis, desde: LocalDate, hasta: LocalDate): Pair<LocalDate, LocalDate> {
        val largo = desde.daysUntil(hasta)
        val finAnterior = desde.minus(1, DateTimeUnit.DAY)
        val inicio = when (periodo) {
            PeriodoAnalisis.MES -> desde.minus(1, DateTimeUnit.MONTH)
            PeriodoAnalisis.QUINCENA -> LocalDate(finAnterior.year, finAnterior.month, if (desde.day == 1) 16 else 1)
            else -> finAnterior.minus(largo, DateTimeUnit.DAY)
        }
        val cerrada = periodo == PeriodoAnalisis.QUINCENA && hasta == finDePeriodo(periodo, desde)
        return inicio to if (cerrada) finAnterior else minOf(inicio.plus(largo, DateTimeUnit.DAY), finAnterior)
    }

    public fun calcularCorte(
        periodo: PeriodoAnalisis,
        cuentasPorId: Map<CuentaId, Cuenta>,
        movimientos: List<Movimiento>,
        linea: LineaDeTiempo,
        mesDesplazamiento: Int = 0,
    ): CortePeriodoAnalisis {
        val hoy = linea.hoy
        val nDias = when (periodo) {
            PeriodoAnalisis.HOY -> 7
            // La curva del mes empieza el día 1 (al menos un día de historia).
            PeriodoAnalisis.MES -> (hoy.day - 1).coerceAtLeast(1)
            PeriodoAnalisis.QUINCENA -> ventana(periodo, hoy).first.daysUntil(hoy).coerceAtLeast(1)
            PeriodoAnalisis.TRES_MESES -> 90
        }
        val (desde, hasta) = ventana(periodo, hoy, mesDesplazamiento)

        // 1. Curva de liquidez unificada: [-nDias .. hoy .. +30 días]
        val cuentasActivo = cuentasPorId.values
            .filter { it.tipo == TipoCuenta.ACTIVO && !it.archivada }
            .map { it.id }
            .toSet()

        val deltaPorFecha = mutableMapOf<LocalDate, Dinero>()
        val conteoPorFecha = mutableMapOf<LocalDate, Int>()
        var deltaPosteriorAHoy = Dinero.CERO

        for (movimiento in movimientos) {
            var deltaMovimiento = Dinero.CERO
            var tocaActivo = false
            for (asiento in movimiento.asientos) {
                if (asiento.cuenta in cuentasActivo) {
                    deltaMovimiento += asiento.monto
                    tocaActivo = true
                }
            }
            if (tocaActivo) {
                if (movimiento.fecha > hoy) {
                    deltaPosteriorAHoy += deltaMovimiento
                } else {
                    deltaPorFecha[movimiento.fecha] = (deltaPorFecha[movimiento.fecha] ?: Dinero.CERO) + deltaMovimiento
                    conteoPorFecha[movimiento.fecha] = (conteoPorFecha[movimiento.fecha] ?: 0) + 1
                }
            }
        }

        // Reconstrucción hacia atrás desde el saldo en cuentas al cierre de hoy.
        val saldosHistoricos = Array(nDias + 1) { Dinero.CERO }
        var saldoCursor = linea.enCuentas - deltaPosteriorAHoy
        for (i in nDias downTo 0) {
            saldosHistoricos[i] = saldoCursor
            val fechaPunto = hoy.minus(nDias - i, DateTimeUnit.DAY)
            val deltaDia = deltaPorFecha[fechaPunto] ?: Dinero.CERO
            saldoCursor -= deltaDia
        }

        // Eventos futuros agrupados por su fecha efectiva (los vencidos se agrupan en hoy).
        val eventosPorFechaEfectiva = linea.eventos.groupBy { maxOf(it.fecha, hoy) }
        val eventosQueMuevenDinero = linea.eventos.filter { it.tipo != TipoEvento.CORTE }

        val diaMasBajo = linea.diaMasBajo
        val fechaPrimerFaltante = linea.primerFaltante?.fecha

        val puntos = ArrayList<PuntoLiquidez>(nDias + 1 + LineaDeTiempo.DIAS)

        // Tramo histórico [hoy - nDias .. hoy - 1] y ancla [hoy]
        for (i in 0..nDias) {
            val fecha = hoy.minus(nDias - i, DateTimeUnit.DAY)
            val esHoy = i == nDias
            val delta = deltaPorFecha[fecha] ?: Dinero.CERO
            val conteo = conteoPorFecha[fecha] ?: 0
            val eventosEnHoy = if (esHoy) eventosPorFechaEfectiva[hoy].orEmpty() else emptyList()
            puntos.add(
                PuntoLiquidez(
                    fecha = fecha,
                    saldo = saldosHistoricos[i],
                    fase = if (esHoy) FasePuntoLiquidez.HOY else FasePuntoLiquidez.HISTORICO,
                    deltaDia = delta,
                    tieneActividad = conteo > 0 || eventosEnHoy.any { it.tipo != TipoEvento.CORTE },
                    esPuntoMasBajo = esHoy && diaMasBajo == hoy,
                    esPrimerFaltante = esHoy && fechaPrimerFaltante == hoy,
                    cantidadMovimientosActivos = conteo,
                    eventosFuturos = eventosEnHoy,
                ),
            )
        }

        // Tramo proyectado [hoy + 1 .. hoy + 30]
        for (d in 1..LineaDeTiempo.DIAS) {
            val fechaFutura = hoy.plus(d, DateTimeUnit.DAY)
            val eventosDelDia = eventosPorFechaEfectiva[fechaFutura].orEmpty()
            val eventosConMonto = eventosDelDia.filter { it.tipo != TipoEvento.CORTE }
            val saldo = linea.saldoPorDia[d]
            puntos.add(
                PuntoLiquidez(
                    fecha = fechaFutura,
                    saldo = saldo,
                    fase = FasePuntoLiquidez.PROYECCION,
                    deltaDia = saldo - linea.saldoPorDia[d - 1],
                    tieneActividad = eventosConMonto.isNotEmpty(),
                    esPuntoMasBajo = diaMasBajo == fechaFutura,
                    esPrimerFaltante = fechaPrimerFaltante == fechaFutura,
                    cantidadMovimientosActivos = 0,
                    eventosFuturos = eventosDelDia,
                ),
            )
        }

        val indiceHoy = nDias
        val indicePuntoMasBajo = diaMasBajo?.let { fechaBaja ->
            val diasDesdeHoy = (fechaBaja.toEpochDays() - hoy.toEpochDays()).toInt().coerceIn(0, LineaDeTiempo.DIAS)
            indiceHoy + diasDesdeHoy
        }
        val indicePrimerFaltante = fechaPrimerFaltante?.let { fechaFalta ->
            val diasDesdeHoy = (fechaFalta.toEpochDays() - hoy.toEpochDays()).toInt().coerceIn(0, LineaDeTiempo.DIAS)
            indiceHoy + diasDesdeHoy
        }

        val todosLosSaldos = puntos.map { it.saldo } + linea.disponible
        val saldoMinimo = todosLosSaldos.min()
        val saldoMaximo = todosLosSaldos.max()

        val mostrarLineaCero = saldoMinimo.esNegativo ||
            linea.disponible.esNegativo ||
            (linea.enCuentas.esPositivo && linea.disponible.centavos <= linea.enCuentas.centavos / 4L)

        // 2. Flujo y Categorías en la ventana [desde .. hasta]
        val resumidosEnVentana = movimientos
            .asSequence()
            .filter { it.fecha in desde..hasta }
            .map { it.resumir(cuentasPorId) }
            .toList()
        val (desdeAnterior, hastaAnterior) = ventanaAnterior(periodo, desde, hasta)
        val salidasAnteriores = movimientos
            .asSequence()
            .filter { it.fecha in desdeAnterior..hastaAnterior }
            .map { it.resumir(cuentasPorId) }
            .filter { it.clase == ClaseMovimiento.GASTO }
            .map { it.monto }
            .toList()
            .sumar()

        val entradas = resumidosEnVentana
            .filter { it.clase == ClaseMovimiento.INGRESO }
            .map { it.monto }
            .sumar()

        val gastos = resumidosEnVentana
            .filter { it.clase == ClaseMovimiento.GASTO }

        val salidas = gastos.map { it.monto }.sumar()
        val diasVentana = desde.daysUntil(hasta) + 1
        val ritmoDiario = if (salidas.esPositivo) {
            Dinero((salidas.centavos.toDouble() / diasVentana.toDouble()).roundToLong())
        } else {
            Dinero.CERO
        }

        val entreCuentas = resumidosEnVentana
            .filter { it.clase == ClaseMovimiento.TRANSFERENCIA || it.clase == ClaseMovimiento.PAGO_TARJETA }
            .map { it.monto }
            .sumar()

        val sumaFlujoCentavos = entradas.centavos + salidas.centavos
        val flujo = if (sumaFlujoCentavos > 0L) {
            FlujoPeriodo(
                entradas = entradas,
                salidas = salidas,
                ritmoDiarioSalidas = ritmoDiario,
                proporcionSalidas = (salidas.centavos.toDouble() / sumaFlujoCentavos.toDouble()).toFloat().coerceIn(0f, 1f),
                variacionSalidas = if (salidasAnteriores.esPositivo) {
                    (((salidas - salidasAnteriores).centavos * 100.0) / salidasAnteriores.centavos).roundToInt()
                } else {
                    null
                },
                salidasConCredito = gastos.filter { it.cuenta?.tipo == TipoCuenta.PASIVO }.map { it.monto }.sumar(),
            )
        } else {
            FlujoPeriodo()
        }.copy(entreCuentas = entreCuentas)

        // 3. Desglose de gastos por categoría (Top 5 + fila 6 "Otras categorías (N)"), en % del dinero que tenías.
        val saldoAlCierre = linea.enCuentas - deltaPosteriorAHoy - deltaPorFecha.filterKeys { it > hasta }.values.sumar()
        // shortcut: suma también lo comprado con tarjeta para que nada pase de 100%; separarlo si piden % solo de efectivo y débito.
        val dineroQueTenias = maxOf(saldoAlCierre, Dinero.CERO) + salidas
        val categorias = construirRankingCategorias(gastos, dineroQueTenias)

        // 4. Patrimonio: lo de hoy en cuentas menos la deuda de las tarjetas activas (un saldo a favor la reduce).
        val saldos = saldosPorCuenta(movimientos)
        val deudaTarjetas = -cuentasPorId.values
            .filter { it.tipo == TipoCuenta.PASIVO && !it.archivada }
            .map { saldos[it.id] ?: Dinero.CERO }
            .sumar()

        val conPersonas = cuentasPorId.values
            .filter { it.tipo == TipoCuenta.PERSONA && !it.archivada }
            .map { saldos[it.id] ?: Dinero.CERO }
            .sumar()

        val patrimonio = Patrimonio(linea.enCuentas, deudaTarjetas, conPersonas)

        return CortePeriodoAnalisis(
            periodo = periodo,
            diasHistoricos = nDias,
            desde = desde,
            hasta = hasta,
            puntosCurva = puntos,
            indiceHoy = indiceHoy,
            indicePuntoMasBajo = indicePuntoMasBajo,
            indicePrimerFaltante = indicePrimerFaltante,
            saldoMinimoCurva = saldoMinimo,
            saldoMaximoCurva = saldoMaximo,
            mostrarLineaCero = mostrarLineaCero,
            flujo = flujo,
            categorias = categorias,
            dineroQueTenias = dineroQueTenias,
            todasLasCategorias = construirRankingCategorias(gastos, dineroQueTenias, maximoIndividuales = Int.MAX_VALUE),
            gastos = gastos,
            patrimonio = patrimonio,
            flujoDiario = flujoDiario(periodo, hoy, desde, hasta, resumidosPorDia(movimientos, cuentasPorId, hoy)),
            primerRegistro = movimientos.minOfOrNull { it.fecha },
            patrimonioMensual = cierresDePatrimonio(hoy, patrimonio.neto, cuentasPorId, movimientos),
        )
    }

    private fun resumidosPorDia(movimientos: List<Movimiento>, cuentasPorId: Map<CuentaId, Cuenta>, hoy: LocalDate) =
        movimientos.filter { it.fecha <= hoy }.groupBy({ it.fecha }, { it.resumir(cuentasPorId) })

    private fun flujoDiario(
        periodo: PeriodoAnalisis,
        hoy: LocalDate,
        desde: LocalDate,
        hasta: LocalDate,
        porDia: Map<LocalDate, List<MovimientoResumido>>,
    ): List<FlujoDia> {
        val inicio = if (periodo == PeriodoAnalisis.HOY) hoy.minus(6, DateTimeUnit.DAY) else desde
        val fin = if (periodo == PeriodoAnalisis.MES || periodo == PeriodoAnalisis.QUINCENA) finDePeriodo(periodo, desde) else hasta
        return (0..inicio.daysUntil(fin)).map { i ->
            val fecha = inicio.plus(i, DateTimeUnit.DAY)
            val del = porDia[fecha].orEmpty()
            FlujoDia(
                fecha = fecha,
                entradas = del.filter { it.clase == ClaseMovimiento.INGRESO }.map { it.monto }.sumar(),
                salidas = del.filter { it.clase == ClaseMovimiento.GASTO }.map { it.monto }.sumar(),
            )
        }
    }

    /**
     * El patrimonio de hoy, deshecho hacia atrás mes por mes. Un saldo inicial (contra capital)
     * no se deshace: lo tenías antes de darlo de alta, así que dar de alta una cuenta no sube
     * un escalón.
     */
    private fun cierresDePatrimonio(
        hoy: LocalDate,
        netoHoy: Dinero,
        cuentasPorId: Map<CuentaId, Cuenta>,
        movimientos: List<Movimiento>,
    ): List<CierrePatrimonio> {
        val primero = movimientos.minOfOrNull { it.fecha } ?: return listOf(CierrePatrimonio(hoy, netoHoy))
        val delNeto = cuentasPorId.values
            .filter { it.tipo.llevaSaldo && !it.archivada }
            .map { it.id }
            .toSet()
        val capital = cuentasPorId.values.filter { it.tipo == TipoCuenta.CAPITAL }.map { it.id }.toSet()
        val cambios = movimientos
            .filter { m -> m.asientos.none { it.cuenta in capital } }
            .map { m -> m.fecha to m.asientos.filter { it.cuenta in delNeto }.map { it.monto }.sumar() }
        val inicioMes = LocalDate(hoy.year, hoy.month, 1)
        val cierres = (CIERRES_DE_PATRIMONIO downTo 1)
            .map { inicioMes.minus(it - 1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY) }
            .filter { it >= primero }
            .map { cierre -> CierrePatrimonio(cierre, netoHoy - cambios.filter { it.first > cierre }.map { it.second }.sumar()) }
        return cierres + CierrePatrimonio(hoy, netoHoy)
    }
}

private const val MAX_CATEGORIAS_INDIVIDUALES = 5

private fun construirRankingCategorias(
    gastos: List<MovimientoResumido>,
    base: Dinero,
    maximoIndividuales: Int = MAX_CATEGORIAS_INDIVIDUALES,
): List<GastoCategoria> {
    if (gastos.isEmpty() || !base.esPositivo) return emptyList()

    data class Acumulado(val id: CuentaId?, val nombre: String, val monto: Dinero, val icono: String?)

    val ordenadas = gastos
        .groupBy { it.categoria?.id to (it.categoria?.nombre ?: "Otros gastos") }
        .map { (clave, lista) ->
            Acumulado(
                id = clave.first,
                nombre = clave.second,
                monto = lista.map { it.monto }.sumar(),
                icono = lista.first().categoria?.icono,
            )
        }
        .filter { it.monto.esPositivo }
        .sortedWith(compareByDescending<Acumulado> { it.monto.centavos }.thenBy { it.nombre })

    if (ordenadas.isEmpty()) return emptyList()

    val totalCentavos = base.centavos.toDouble()

    fun aGastoCategoria(
        id: CuentaId?,
        nombre: String,
        monto: Dinero,
        esOtras: Boolean = false,
        cantidadAgrupadas: Int = 0,
        icono: String? = null,
    ): GastoCategoria {
        val proporcion = (monto.centavos.toDouble() / totalCentavos).toFloat().coerceIn(0f, 1f)
        val porcentaje = ((monto.centavos.toDouble() * 100.0) / totalCentavos)
            .roundToInt()
            .coerceIn(if (monto.esPositivo) 1 else 0, 100)
        return GastoCategoria(
            categoriaId = id,
            nombre = nombre,
            monto = monto,
            proporcionDelTotal = proporcion,
            porcentajeRedondeado = porcentaje,
            esAgrupacionOtras = esOtras,
            cantidadAgrupadas = cantidadAgrupadas,
            icono = icono,
        )
    }

    if (ordenadas.size <= maximoIndividuales) {
        return ordenadas.map { aGastoCategoria(it.id, it.nombre, it.monto, icono = it.icono) }
    }

    val principales = ordenadas.take(MAX_CATEGORIAS_INDIVIDUALES)
    val restantes = ordenadas.drop(MAX_CATEGORIAS_INDIVIDUALES)
    val montoRestantes = restantes.map { it.monto }.sumar()

    return buildList(MAX_CATEGORIAS_INDIVIDUALES + 1) {
        principales.forEach { add(aGastoCategoria(it.id, it.nombre, it.monto, icono = it.icono)) }
        add(
            aGastoCategoria(
                id = null,
                nombre = "",
                monto = montoRestantes,
                esOtras = true,
                cantidadAgrupadas = restantes.size,
            ),
        )
    }
}
