package io.github.joako601.finanzas.core.domain.metas

import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.dinero.sumar
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.libro.MovimientoResumido
import io.github.joako601.finanzas.core.domain.libro.resumir
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** Estado de avance de un tope mensual respecto al ritmo esperado para el día del mes. */
public enum class EstadoRitmoTope {
    EXCEDIDO,
    RITMO_ALTO,
    EN_RITMO,
}

/** Análisis completo de un tope mensual para una categoría en el mes calendario actual. */
public data class AnalisisTope(
    val tope: TopeCategoria,
    val categoria: Cuenta,
    val gastadoMesActual: Dinero,
    /** Lo que queda disponible dentro del tope (`>= $0.00`). */
    val restante: Dinero,
    /** Cuánto se pasó del tope (`$0.00` si no se ha excedido). */
    val excedente: Dinero,
    /** Disponible diario para los días que faltan del mes (incluyendo hoy). */
    val disponiblePorDiaRestante: Dinero,
    /** Proporción real consumida (`0f..Float.MAX_VALUE`); puede superar `1f` si está excedido. */
    val fraccionConsumida: Float,
    /** Porcentaje entero redondeado (`0..N`). */
    val porcentajeEntero: Int,
    val ritmo: EstadoRitmoTope,
    /** Movimientos de gasto del mes actual pertenecientes a esta categoría (más recientes primero). */
    val movimientosMesActual: List<MovimientoResumido>,
    /** Los [AnalizadorTopes.MESES_HISTORIAL] meses anteriores, del más reciente al más antiguo. */
    val historial: List<MesTope> = emptyList(),
)

/** Resumen consolidado de todos los topes activos del mes calendario actual. */
/**
 * Lo gastado en un mes anterior. [cumplido] compara contra el tope de HOY: el límite de
 * meses pasados no se guarda, así que un tope cambiado después se juzga con el nuevo.
 */
public data class MesTope(val mes: LocalDate, val gastado: Dinero, val cumplido: Boolean)

public data class ResumenTopesMes(
    val hoy: LocalDate,
    val diaDelMes: Int,
    val diasDelMes: Int,
    /** Los que faltan del mes contando hoy, igual que [AnalisisTope.disponiblePorDiaRestante]: `1` es el último. */
    val diasRestantes: Int,
    val fraccionMesTranscurrido: Float,
    val totalLimite: Dinero,
    val totalGastado: Dinero,
    val totalRestante: Dinero,
    val totalExcedente: Dinero,
    val ritmoGlobal: EstadoRitmoTope,
    val fraccionGlobal: Float,
    /** Como [AnalisisTope.porcentajeEntero], para todos los topes juntos. */
    val porcentajeGlobal: Int,
    val cantidadExcedidos: Int,
    val cantidadRitmoAlto: Int,
    val cantidadEnRitmo: Int,
    val topes: List<AnalisisTope>,
    /** Gastos de este mes en categorías sin tope: lo que ningún tope está vigilando. */
    val gastadoSinTope: Dinero = Dinero.CERO,
)

/** Sugerencia transparente basada en el gasto histórico real de una categoría. */
public data class SugerenciaTope(
    val promedioMensual: Dinero,
    val montoSugeridoRedondeado: Dinero,
    val mesesConDatos: Int,
    /** `true` solo cuando no hay historial previo y la referencia viene del gasto del mes actual. */
    val basadaEnMesActual: Boolean = false,
    /** `true` solo cuando el único mes con gasto en el historial corresponde exactamente al mes anterior. */
    val esDelMesAnterior: Boolean = false,
)

/** Aviso al registrar un gasto: lo que quedaría del tope de la categoría, o cuánto se pasaría. */
public data class AvisoTope(val categoria: String, val restante: Dinero? = null, val excedente: Dinero? = null)

/**
 * Los gastos de cada categoría en cada mes (su día 1). Es la única regla de qué cuenta como gasto
 * de una categoría y en qué mes: la usan el análisis, las sugerencias y el aviso de la captura.
 */
private fun Sequence<MovimientoResumido>.gastosPorCategoriaYMes(): Map<CuentaId, Map<LocalDate, List<MovimientoResumido>>> =
    filter { it.clase == ClaseMovimiento.GASTO && it.categoria != null }
        .groupBy { it.categoria!!.id }
        .mapValues { (_, gastos) -> gastos.groupBy { inicioDelMes(it.movimiento.fecha) } }

private fun List<MovimientoResumido>?.total(): Dinero = orEmpty().map { it.monto }.sumar()

private fun inicioDelMes(fecha: LocalDate) = LocalDate(fecha.year, fecha.month, 1)

/**
 * Motor puro de cálculo para topes mensuales por categoría.
 *
 * Reglas contables:
 * - Solo cuenta movimientos clasificados como [ClaseMovimiento.GASTO] (efectivo, débito y
 *   compras con tarjeta de crédito).
 * - Nunca cuenta pagos de tarjeta, transferencias, ingresos ni saldos iniciales: cero doble conteo.
 * - Compara el consumo contra el día actual del mes con un colchón de tolerancia de 8 puntos
 *   porcentuales para evitar falsas alarmas al inicio del mes.
 */
public object AnalizadorTopes {

    /** Colchón sobre la fracción del mes transcurrido antes de marcar "Ritmo alto". */
    private const val MARGEN_RITMO_TOLERANCIA: Double = 0.08

    public const val MESES_HISTORIAL: Int = 3

    /** A partir de qué parte del tope se avisa al registrar: antes sería ruido. */
    private const val UMBRAL_AVISO: Double = 0.8

    /** Los gastos del mes de [hoy] y de los [MESES_HISTORIAL] anteriores. */
    private fun gastosRecientes(cuentas: Map<CuentaId, Cuenta>, movimientos: List<Movimiento>, hoy: LocalDate) =
        inicioDelMes(hoy).let { mes ->
            movimientos.asSequence()
                .filter { it.fecha >= mes.minus(MESES_HISTORIAL, DateTimeUnit.MONTH) && it.fecha < mes.plus(1, DateTimeUnit.MONTH) }
                .map { it.resumir(cuentas) }
                .gastosPorCategoriaYMes()
        }

    /**
     * Si gastar [monto] en [fecha] deja a [categoria] en el 80 % de su [tope] o más, o lo pasa.
     * [editando] no se cuenta: su monto anterior se va a reemplazar.
     */
    public fun avisar(
        tope: TopeCategoria,
        categoria: Cuenta,
        monto: Dinero,
        fecha: LocalDate,
        movimientos: Sequence<MovimientoResumido>,
        editando: MovimientoId? = null,
    ): AvisoTope? {
        val gastado = movimientos
            .filter { it.categoria?.id == categoria.id && (editando == null || it.movimiento.id != editando) }
            .gastosPorCategoriaYMes()[categoria.id]?.get(inicioDelMes(fecha)).total()
        val total = gastado + monto
        return when {
            total > tope.limiteMensual -> AvisoTope(categoria.nombre, excedente = total - tope.limiteMensual)
            total.centavos >= tope.limiteMensual.centavos * UMBRAL_AVISO -> AvisoTope(categoria.nombre, restante = tope.limiteMensual - total)
            else -> null
        }
    }

    public fun analizar(
        topes: List<TopeCategoria>,
        cuentas: List<Cuenta>,
        movimientos: List<Movimiento>,
        hoy: LocalDate,
    ): ResumenTopesMes {
        val inicioMes = inicioDelMes(hoy)
        val diasDelMes = inicioMes.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day
        val diaDelMes = hoy.day.coerceIn(1, diasDelMes)
        val diasRestantes = diasDelMes - diaDelMes + 1
        val fraccionMesDouble = (diaDelMes.toDouble() / diasDelMes.toDouble()).coerceIn(0.0, 1.0)
        val fraccionMes = fraccionMesDouble.toFloat()

        val porId = cuentas.associateBy { it.id }

        val gastos = gastosRecientes(porId, movimientos, hoy)

        val analisisLista = topes.mapNotNull { tope ->
            val categoria = porId[tope.categoriaId] ?: return@mapNotNull null
            val listaMovs = gastos[tope.categoriaId]?.get(inicioMes).orEmpty()
                .sortedByDescending { it.movimiento.fecha }
            val gastado = listaMovs.total()
            val historial = (1..MESES_HISTORIAL).map { atras ->
                val mes = inicioMes.minus(atras, DateTimeUnit.MONTH)
                val gastadoMes = gastos[tope.categoriaId]?.get(mes).total()
                MesTope(mes, gastadoMes, cumplido = gastadoMes <= tope.limiteMensual)
            }
            val restante = if (gastado < tope.limiteMensual) tope.limiteMensual - gastado else Dinero.CERO
            val excedente = if (gastado > tope.limiteMensual) gastado - tope.limiteMensual else Dinero.CERO
            val disponiblePorDia = if (restante.esPositivo) {
                Dinero(restante.centavos / diasRestantes.toLong())
            } else {
                Dinero.CERO
            }

            val fraccionDouble = (gastado.centavos.toDouble() / tope.limiteMensual.centavos.toDouble())
                .coerceAtLeast(0.0)
            val fraccion = fraccionDouble.toFloat()
            val porcentaje = porcentajeEntero(fraccionDouble, quedaDinero = restante.esPositivo)
            val ritmo = evaluarRitmo(
                gastado = gastado,
                limite = tope.limiteMensual,
                fraccionConsumida = fraccionDouble,
                fraccionMes = fraccionMesDouble,
                esUltimoDia = diaDelMes >= diasDelMes,
            )

            AnalisisTope(
                tope = tope,
                categoria = categoria,
                gastadoMesActual = gastado,
                restante = restante,
                excedente = excedente,
                disponiblePorDiaRestante = disponiblePorDia,
                fraccionConsumida = fraccion,
                porcentajeEntero = porcentaje,
                ritmo = ritmo,
                movimientosMesActual = listaMovs,
                historial = historial,
            )
        }.sortedWith(
            compareBy<AnalisisTope> { it.ritmo.ordinal }
                .thenByDescending { it.fraccionConsumida }
                .thenBy { it.categoria.nombre },
        )

        val totalLimite = analisisLista.map { it.tope.limiteMensual }.sumar()
        val totalGastado = analisisLista.map { it.gastadoMesActual }.sumar()
        val totalRestante = if (totalGastado < totalLimite) totalLimite - totalGastado else Dinero.CERO
        val totalExcedente = if (totalGastado > totalLimite) totalGastado - totalLimite else Dinero.CERO
        val fraccionGlobalDouble = if (totalLimite.esPositivo) {
            (totalGastado.centavos.toDouble() / totalLimite.centavos.toDouble()).coerceAtLeast(0.0)
        } else {
            0.0
        }
        val fraccionGlobal = fraccionGlobalDouble.toFloat()
        val ritmoGlobal = if (totalLimite.esPositivo) {
            evaluarRitmo(
                gastado = totalGastado,
                limite = totalLimite,
                fraccionConsumida = fraccionGlobalDouble,
                fraccionMes = fraccionMesDouble,
                esUltimoDia = diaDelMes >= diasDelMes,
            )
        } else {
            EstadoRitmoTope.EN_RITMO
        }

        return ResumenTopesMes(
            hoy = hoy,
            diaDelMes = diaDelMes,
            diasDelMes = diasDelMes,
            diasRestantes = diasRestantes,
            fraccionMesTranscurrido = fraccionMes,
            totalLimite = totalLimite,
            totalGastado = totalGastado,
            totalRestante = totalRestante,
            totalExcedente = totalExcedente,
            ritmoGlobal = ritmoGlobal,
            fraccionGlobal = fraccionGlobal,
            porcentajeGlobal = porcentajeEntero(fraccionGlobalDouble, quedaDinero = totalRestante.esPositivo),
            cantidadExcedidos = analisisLista.count { it.ritmo == EstadoRitmoTope.EXCEDIDO },
            cantidadRitmoAlto = analisisLista.count { it.ritmo == EstadoRitmoTope.RITMO_ALTO },
            cantidadEnRitmo = analisisLista.count { it.ritmo == EstadoRitmoTope.EN_RITMO },
            topes = analisisLista,
            gastadoSinTope = gastos
                .filterKeys { id -> topes.none { it.categoriaId == id } }
                .values.map { it[inicioMes].total() }.sumar(),
        )
    }

    /** % entero de [fraccion]. Si todavía queda dinero nunca dice 100 %, para no contradecir "Te quedan $X" (igual que en metas). */
    private fun porcentajeEntero(fraccion: Double, quedaDinero: Boolean): Int {
        val bruto = (fraccion * 100.0 + 0.5).coerceIn(0.0, Int.MAX_VALUE.toDouble()).toInt()
        return if (quedaDinero) bruto.coerceAtMost(99) else bruto
    }

    /**
     * Calcula sugerencias de tope por categoría basadas en el gasto real de hasta los últimos
     * 3 meses calendario anteriores (o el mes actual si aún no hay historial previo).
     */
    public fun sugerenciasPorCategoria(
        cuentas: List<Cuenta>,
        movimientos: List<Movimiento>,
        hoy: LocalDate,
    ): Map<CuentaId, SugerenciaTope> {
        val inicioMes = inicioDelMes(hoy)
        val mesAnterior = inicioMes.minus(1, DateTimeUnit.MONTH)
        val gastos = gastosRecientes(cuentas.associateBy { it.id }, movimientos, hoy)

        return buildMap {
            for ((catId, porMes) in gastos) {
                val totales = porMes.mapValues { it.value.total() }.filterValues { it.esPositivo }
                val mapaPrevios = totales - inicioMes
                val sugerencia = if (mapaPrevios.isNotEmpty()) {
                    val suma = mapaPrevios.values.sumar()
                    val promedio = Dinero(suma.centavos / mapaPrevios.size.toLong())
                    SugerenciaTope(
                        promedioMensual = promedio,
                        montoSugeridoRedondeado = redondearSugerencia(promedio),
                        mesesConDatos = mapaPrevios.size,
                        basadaEnMesActual = false,
                        esDelMesAnterior = mapaPrevios.size == 1 && mesAnterior in mapaPrevios,
                    )
                } else {
                    val actual = totales[inicioMes]
                    if (actual != null) {
                        SugerenciaTope(
                            promedioMensual = actual,
                            montoSugeridoRedondeado = redondearSugerencia(actual),
                            mesesConDatos = 1,
                            basadaEnMesActual = true,
                            esDelMesAnterior = false,
                        )
                    } else {
                        continue
                    }
                }
                put(catId, sugerencia)
            }
        }
    }

    private fun evaluarRitmo(
        gastado: Dinero,
        limite: Dinero,
        fraccionConsumida: Double,
        fraccionMes: Double,
        esUltimoDia: Boolean,
    ): EstadoRitmoTope = when {
        gastado > limite -> EstadoRitmoTope.EXCEDIDO
        !gastado.esPositivo -> EstadoRitmoTope.EN_RITMO
        gastado == limite && !esUltimoDia -> EstadoRitmoTope.RITMO_ALTO
        fraccionConsumida > fraccionMes + MARGEN_RITMO_TOLERANCIA -> EstadoRitmoTope.RITMO_ALTO
        else -> EstadoRitmoTope.EN_RITMO
    }

    /** Redondea hacia arriba a múltiplos limpios de $50 (o $10 si es menor a $100) usando suma exacta. */
    private fun redondearSugerencia(promedio: Dinero): Dinero {
        val paso = if (promedio.centavos >= 10_000L) 5_000L else 1_000L
        val resto = promedio.centavos % paso
        return if (resto == 0L) promedio else promedio + Dinero(paso - resto)
    }
}
