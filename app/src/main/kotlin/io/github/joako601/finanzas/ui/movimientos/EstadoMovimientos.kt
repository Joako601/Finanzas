package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.ui.Formulario
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.dinero.sumar
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.libro.MovimientoResumido
import io.github.joako601.finanzas.core.domain.libro.resumir
import io.github.joako601.finanzas.core.domain.metas.TopeCategoria
import io.github.joako601.finanzas.core.domain.aviso.AvisoPendiente
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** Lo que muestra la pantalla principal. Inmutable: cada cambio produce un estado nuevo. */
data class EstadoMovimientos(
    val cargando: Boolean = true,
    val cuentasDeDinero: List<SaldoCuenta> = emptyList(),
    /** Tarjetas de crédito: se ofrecen como forma de pago de un gasto, no de un ingreso. */
    val tarjetas: List<Cuenta> = emptyList(),
    val totalEnCuentas: Dinero = Dinero.CERO,
    val categoriasDeGasto: List<Cuenta> = emptyList(),
    val categoriasDeIngreso: List<Cuenta> = emptyList(),
    val dias: List<DiaDeMovimientos> = emptyList(),
    /** Efectivo, débito y tarjetas archivadas, para reactivarlas desde Perfil. */
    val archivadas: List<SaldoCuenta> = emptyList(),
    /** Saldo de cada cuenta; en una tarjeta es negativo cuando se debe. */
    val saldos: Map<CuentaId, Dinero> = emptyMap(),
    /** Categorías de gasto e ingreso archivadas, para reactivarlas desde Perfil. */
    val categoriasArchivadas: List<Cuenta> = emptyList(),
)

/**
 * Búsqueda y filtros sobre el historial de Inicio. `null` en cada campo = sin filtrar.
 * [mes] es el día 1 del mes.
 */
data class Filtro(
    val texto: String = "",
    val mes: LocalDate? = null,
    val cuentaId: CuentaId? = null,
    val clase: ClaseMovimiento? = null,
    val categoriaId: CuentaId? = null,
)

/**
 * Lo que queda tras filtrar. [total]: con un tipo elegido, la suma de sus montos; sin tipo,
 * el neto (ingresos − gastos; transferencias y pagos de tarjeta no cambian lo que tienes).
 */
data class ResultadoFiltro(val dias: List<DiaDeMovimientos>, val conteo: Int, val total: Dinero)

/** Tipos que ofrece el filtro; un pago de tarjeta cuenta como transferencia (dinero entre cuentas propias). */
val CLASES_FILTRO = listOf(ClaseMovimiento.GASTO, ClaseMovimiento.INGRESO, ClaseMovimiento.TRANSFERENCIA)

fun filtrar(dias: List<DiaDeMovimientos>, filtro: Filtro): ResultadoFiltro {
    val texto = filtro.texto.trim().sinAcentos()
    val filtrados = dias.mapNotNull { dia ->
        if (filtro.mes != null && (dia.fecha.year != filtro.mes.year || dia.fecha.month != filtro.mes.month)) return@mapNotNull null
        val movimientos = dia.movimientos.filter { m ->
            val clase = if (m.clase == ClaseMovimiento.PAGO_TARJETA) ClaseMovimiento.TRANSFERENCIA else m.clase
            (filtro.clase == null || clase == filtro.clase) &&
                (filtro.cuentaId == null || m.cuenta?.id == filtro.cuentaId || m.contraparte?.id == filtro.cuentaId) &&
                (filtro.categoriaId == null || m.categoria?.id == filtro.categoriaId) &&
                (texto.isEmpty() || listOfNotNull(m.movimiento.descripcion, m.categoria?.nombre).any { it.sinAcentos().contains(texto) })
        }
        if (movimientos.isEmpty()) null else DiaDeMovimientos(dia.fecha, movimientos)
    }
    val todos = filtrados.flatMap { it.movimientos }
    return ResultadoFiltro(filtrados, todos.size, totalDe(todos, filtro.clase))
}

/**
 * Con [clase] elegida, la suma de sus montos; sin ella, el neto (ingresos − gastos). Se usa
 * en el resultado de la búsqueda y en el encabezado de cada día.
 */
fun totalDe(movimientos: List<MovimientoResumido>, clase: ClaseMovimiento?): Dinero = movimientos.map {
    when {
        clase != null -> it.monto
        it.clase == ClaseMovimiento.INGRESO -> it.monto
        it.clase == ClaseMovimiento.GASTO -> -it.monto
        else -> Dinero.CERO
    }
}.sumar()

/** Días hacia atrás que cuentan para ordenar las categorías de la captura por uso. */
private const val DIAS_USO_CATEGORIAS = 90

/**
 * Las más usadas en los últimos [DIAS_USO_CATEGORIAS] días primero; las demás (y los empates)
 * conservan su orden original, así la captura no se reacomoda sin motivo.
 */
fun ordenarPorUso(categorias: List<Cuenta>, dias: List<DiaDeMovimientos>, hoy: LocalDate): List<Cuenta> {
    val desde = hoy.minus(DIAS_USO_CATEGORIAS, DateTimeUnit.DAY)
    val usos = dias.asSequence()
        .filter { it.fecha >= desde }
        .flatMap { it.movimientos }
        .mapNotNull { it.categoria?.id }
        .groupingBy { it }
        .eachCount()
    // sortedByDescending es estable: los empates quedan en el orden de entrada.
    return categorias.sortedByDescending { usos[it.id] ?: 0 }
}

/** A partir de qué parte del tope se avisa en la captura: antes sería ruido. */
private const val UMBRAL_AVISO_TOPE = 0.8

/** Aviso discreto en la captura: lo que quedaría del tope de la categoría, o cuánto se pasaría. */
data class AvisoTope(val categoria: String, val restante: Dinero? = null, val excedente: Dinero? = null)

/**
 * Si este gasto deja la categoría en el [UMBRAL_AVISO_TOPE] de su tope o más, o lo pasa.
 * Cuenta lo gastado en el mes de la captura sin el movimiento que se está editando.
 */
fun avisoTope(captura: Captura, topes: List<TopeCategoria>, dias: List<DiaDeMovimientos>, categorias: List<Cuenta>): AvisoTope? {
    if (captura.clase != ClaseRegistro.GASTO) return null
    val categoriaId = captura.categoriaId ?: return null
    val tope = topes.firstOrNull { it.categoriaId == categoriaId } ?: return null
    val monto = montoDeCaptura(captura.montoTexto) ?: return null
    val fecha = captura.fecha
    val gastado = dias.asSequence()
        .filter { it.fecha.year == fecha.year && it.fecha.month == fecha.month }
        .flatMap { it.movimientos }
        .filter { it.clase == ClaseMovimiento.GASTO && it.categoria?.id == categoriaId && it.movimiento.id != captura.editando }
        .map { it.monto }
        .toList()
        .sumar()
    val total = gastado + monto
    val nombre = categorias.firstOrNull { it.id == categoriaId }?.nombre ?: return null
    return when {
        total > tope.limiteMensual -> AvisoTope(nombre, excedente = total - tope.limiteMensual)
        total.centavos >= tope.limiteMensual.centavos * UMBRAL_AVISO_TOPE -> AvisoTope(nombre, restante = tope.limiteMensual - total)
        else -> null
    }
}

/** "Súper" encuentra "super": sin acentos y en minúsculas. */
private fun String.sinAcentos(): String =
    java.text.Normalizer.normalize(lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

data class SaldoCuenta(val cuenta: Cuenta, val saldo: Dinero)

/** Efectivo, débito y tarjetas con su saldo, activas y archivadas: lo que muestra Perfil → Cuentas. */
data class EstadoCuentas(
    val cuentasDeDinero: List<SaldoCuenta> = emptyList(),
    val tarjetas: List<Cuenta> = emptyList(),
    val archivadas: List<SaldoCuenta> = emptyList(),
    /** Saldo de cada cuenta; en una tarjeta es negativo cuando se debe. */
    val saldos: Map<CuentaId, Dinero> = emptyMap(),
)

/** Una sola regla para separar activas y archivadas en Inicio y en Perfil → Cuentas. */
fun estadoCuentas(cuentas: List<Cuenta>, saldos: Map<CuentaId, Dinero>): EstadoCuentas {
    val activas = cuentas.filterNot { it.archivada }
    return EstadoCuentas(
        cuentasDeDinero = activas.filter { it.tipo == TipoCuenta.ACTIVO }.map { SaldoCuenta(it, saldos[it.id] ?: Dinero.CERO) },
        tarjetas = activas.filter { it.tipo == TipoCuenta.PASIVO },
        archivadas = cuentas.filter { it.archivada && it.tipo.esDeDinero }.map { SaldoCuenta(it, saldos[it.id] ?: Dinero.CERO) },
        saldos = saldos,
    )
}

data class DiaDeMovimientos(val fecha: LocalDate, val movimientos: List<MovimientoResumido>)

/** El historial agrupado por día, en el orden en que llega. */
fun diasDe(movimientos: List<Movimiento>, cuentas: Map<CuentaId, Cuenta>): List<DiaDeMovimientos> = movimientos
    .map { it.resumir(cuentas) }
    .groupBy { it.movimiento.fecha }
    .map { (fecha, lista) -> DiaDeMovimientos(fecha, lista) }

/** Categorías para [captura]; al editar, la archivada del movimiento sigue disponible. */
fun EstadoMovimientos.categoriasPara(captura: Captura): List<Cuenta> = when (captura.clase) {
    ClaseRegistro.GASTO -> categoriasDeGasto + captura.archivadas.filter { it.tipo == TipoCuenta.GASTO }
    ClaseRegistro.INGRESO -> categoriasDeIngreso + captura.archivadas.filter { it.tipo == TipoCuenta.INGRESO }
}

/** Un gasto se puede pagar con tarjeta; un ingreso solo llega a efectivo o débito. */
fun EstadoMovimientos.cuentasPara(captura: Captura): List<Cuenta> {
    val esGasto = captura.clase == ClaseRegistro.GASTO
    return cuentasDeDinero.map { it.cuenta } + (if (esGasto) tarjetas else emptyList()) +
        captura.archivadas.filter { if (esGasto) it.tipo.esDeDinero else it.tipo == TipoCuenta.ACTIVO }
}

/** Formulario de captura abierto. `null` en el ViewModel significa hoja cerrada. */
data class Captura(
    val clase: ClaseRegistro = ClaseRegistro.GASTO,
    /** Abierta desde "+ → Por voz": la hoja empieza escuchando. */
    val porVoz: Boolean = false,
    val montoTexto: String = "",
    val cuentaId: CuentaId? = null,
    val categoriaId: CuentaId? = null,
    val fecha: LocalDate,
    val nota: String = "",
    val errores: Set<ErrorRegistro> = emptySet(),
    /** Lo que alcanza en la cuenta elegida; solo viene con [ErrorRegistro.SIN_FONDOS]. */
    val disponible: Dinero? = null,
    val errorAlGuardar: Boolean = false,
    override val guardando: Boolean = false,
    /** Movimiento que se está editando; `null` al capturar uno nuevo. */
    val editando: MovimientoId? = null,
    /** Al editar: su cuenta o categoría si ya está archivada, para poder conservarla. */
    val archivadas: List<Cuenta> = emptyList(),
    /** Plazo a meses sin intereses; solo cuenta en un gasto con tarjeta (D-022). */
    val meses: Int? = null,
    /** Sugerencia de un aviso bancario que se está confirmando; al guardar se quita de pendientes. */
    val aviso: AvisoPendiente? = null,
) : Formulario<Captura> {
    override fun marcar(guardando: Boolean, error: Boolean) = copy(guardando = guardando, errorAlGuardar = error)
}

/** Diálogo de transferencia entre cuentas propias abierto. */
data class Transferencia(
    /** Entre cuáles se puede mover; al editar, incluye las suyas aunque ya estén archivadas. */
    val cuentas: List<Cuenta> = emptyList(),
    val montoTexto: String = "",
    val desdeId: CuentaId? = null,
    val haciaId: CuentaId? = null,
    val fecha: LocalDate,
    val nota: String = "",
    val errores: Set<ErrorRegistro> = emptySet(),
    /** Lo que alcanza en la cuenta de origen; solo viene con [ErrorRegistro.SIN_FONDOS]. */
    val disponible: Dinero? = null,
    val errorAlGuardar: Boolean = false,
    override val guardando: Boolean = false,
    val editando: MovimientoId? = null,
) : Formulario<Transferencia> {
    override fun marcar(guardando: Boolean, error: Boolean) = copy(guardando = guardando, errorAlGuardar = error)

    val desde: Cuenta? get() = cuentas.firstOrNull { it.id == desdeId }
    val hacia: Cuenta? get() = cuentas.firstOrNull { it.id == haciaId }
}

/** Diálogo de nueva cuenta o edición de cuenta existente abierto. */
data class NuevaCuenta(
    val nombre: String = "",
    val saldoTexto: String = "",
    /** Opcionales: vacío = sin dato. */
    val clabe: String = "",
    val terminacion: String = "",
    val editando: SaldoCuenta? = null,
    /** Solo desde la lista de cuentas o la bienvenida; en un pago o un ingreso una tarjeta no sirve. */
    val permitirCredito: Boolean = false,
    val saldoModificado: Boolean = false,
    val errorNombre: Boolean = false,
    val errorSaldo: Boolean = false,
    val errorClabe: Boolean = false,
    val errorTerminacion: Boolean = false,
    val errorAlGuardar: Boolean = false,
    override val guardando: Boolean = false,
    /** Al editar: el diálogo muestra la confirmación de archivar en lugar de los campos. */
    val confirmandoArchivar: Boolean = false,
) : Formulario<NuevaCuenta> {
    override fun marcar(guardando: Boolean, error: Boolean) = copy(guardando = guardando, errorAlGuardar = error)
}

/**
 * Dónde se recuerda la última cuenta usada entre aperturas de la app. La app tiene una sola
 * (en el contenedor): lo que guarda Cuentas lo ve la captura de Inicio al momento.
 */
interface UltimaCuentaUsada {
    val actual: StateFlow<CuentaId?>
    fun guardar(id: CuentaId?)

    /** Para pruebas y vistas previas: solo vive mientras exista el objeto. */
    class EnMemoria(id: CuentaId? = null) : UltimaCuentaUsada {
        private val valor = MutableStateFlow(id)
        override val actual: StateFlow<CuentaId?> = valor.asStateFlow()
        override fun guardar(id: CuentaId?) {
            valor.value = id
        }
    }
}
