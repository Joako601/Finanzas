package io.github.joako601.finanzas.ui.movimientos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.dinero.sumar
import io.github.joako601.finanzas.core.domain.libro.ClaseMovimiento
import io.github.joako601.finanzas.core.domain.libro.ClaseRegistro
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import io.github.joako601.finanzas.core.domain.libro.ErrorCategoria
import io.github.joako601.finanzas.core.domain.libro.ErrorRegistro
import io.github.joako601.finanzas.core.domain.libro.Movimiento
import io.github.joako601.finanzas.core.domain.libro.MovimientoId
import io.github.joako601.finanzas.core.domain.libro.MovimientoResumido
import io.github.joako601.finanzas.core.domain.libro.Registro
import io.github.joako601.finanzas.core.domain.libro.RepositorioLibro
import io.github.joako601.finanzas.core.domain.libro.ResultadoRegistro
import io.github.joako601.finanzas.core.domain.libro.ServicioLibro
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.resumir
import io.github.joako601.finanzas.core.domain.libro.totalEnCuentas
import io.github.joako601.finanzas.ui.componentes.limpiarMonto
import io.github.joako601.finanzas.ui.hoy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.Flow
import io.github.joako601.finanzas.core.domain.metas.TopeCategoria
import io.github.joako601.finanzas.core.domain.aviso.AvisoPendiente
import io.github.joako601.finanzas.core.domain.voz.MovimientoDictado
import io.github.joako601.finanzas.core.domain.voz.interpretarMovimiento
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    /** Línea de crédito de cada tarjeta, para no gastar más de lo disponible. */
    val lineas: Map<CuentaId, Dinero> = emptyMap(),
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
    val monto = Dinero.parsear(montoCalculado(captura.montoTexto))?.takeIf { it.esPositivo } ?: return null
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

/** Aviso efímero para celebrar un ingreso o gasto recién registrado. */
data class AvisoMovimientoGuardado(val id: Long, val clase: ClaseRegistro)

data class DiaDeMovimientos(val fecha: LocalDate, val movimientos: List<MovimientoResumido>)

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
    val guardando: Boolean = false,
    /** Movimiento que se está editando; `null` al capturar uno nuevo. */
    val editando: MovimientoId? = null,
    /** Al editar: su cuenta o categoría si ya está archivada, para poder conservarla. */
    val archivadas: List<Cuenta> = emptyList(),
    /** Plazo a meses sin intereses; solo cuenta en un gasto con tarjeta (D-022). */
    val meses: Int? = null,
    /** Sugerencia de un aviso bancario que se está confirmando; al guardar se quita de pendientes. */
    val aviso: AvisoPendiente? = null,
)

/** Diálogo de transferencia entre cuentas propias abierto. */
data class Transferencia(
    val montoTexto: String = "",
    val desdeId: CuentaId? = null,
    val haciaId: CuentaId? = null,
    val fecha: LocalDate,
    val nota: String = "",
    val errores: Set<ErrorRegistro> = emptySet(),
    /** Lo que alcanza en la cuenta de origen; solo viene con [ErrorRegistro.SIN_FONDOS]. */
    val disponible: Dinero? = null,
    val errorAlGuardar: Boolean = false,
    val guardando: Boolean = false,
    val editando: MovimientoId? = null,
    val archivadas: List<Cuenta> = emptyList(),
)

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
    val guardando: Boolean = false,
    /** Al editar: el diálogo muestra la confirmación de archivar en lugar de los campos. */
    val confirmandoArchivar: Boolean = false,
)

/** Dónde se recuerda la última cuenta usada entre aperturas de la app. */
interface UltimaCuentaUsada {
    fun leer(): CuentaId?
    fun guardar(id: CuentaId?)

    /** Para pruebas y vistas previas: solo vive mientras exista el objeto. */
    class EnMemoria(private var id: CuentaId? = null) : UltimaCuentaUsada {
        override fun leer(): CuentaId? = id
        override fun guardar(id: CuentaId?) {
            this.id = id
        }
    }
}
