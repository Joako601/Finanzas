package io.github.joako601.finanzas.ui.cuentas

import io.github.joako601.finanzas.ui.Formulario
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.domain.libro.Cuenta
import io.github.joako601.finanzas.core.domain.libro.TipoCuenta
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.minus

data class SaldoCuenta(val cuenta: Cuenta, val saldo: Dinero)

/** Efectivo, débito y tarjetas con su saldo, activas y archivadas: lo que muestra Perfil → Cuentas. */
data class EstadoCuentas(
    val cuentasDeDinero: List<SaldoCuenta> = emptyList(),
    val tarjetas: List<Cuenta> = emptyList(),
    val archivadas: List<SaldoCuenta> = emptyList(),
    /** Con quien hay préstamos; saldo positivo = te debe (D-035). */
    val personas: List<SaldoCuenta> = emptyList(),
    /** Saldo de cada cuenta; en una tarjeta es negativo cuando se debe. */
    val saldos: Map<CuentaId, Dinero> = emptyMap(),
)

/** Una sola regla para separar activas y archivadas en Inicio y en Perfil → Cuentas. */
fun estadoCuentas(cuentas: List<Cuenta>, saldos: Map<CuentaId, Dinero>): EstadoCuentas {
    val activas = cuentas.filterNot { it.archivada }
    fun conSaldo(lista: List<Cuenta>) = lista.map { SaldoCuenta(it, saldos[it.id] ?: Dinero.CERO) }
    return EstadoCuentas(
        cuentasDeDinero = conSaldo(activas.filter { it.tipo == TipoCuenta.ACTIVO }),
        tarjetas = activas.filter { it.tipo == TipoCuenta.PASIVO },
        archivadas = conSaldo(cuentas.filter { it.archivada && it.tipo.llevaSaldo }),
        personas = conSaldo(activas.filter { it.tipo == TipoCuenta.PERSONA }),
        saldos = saldos,
    )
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
    /** Es alguien con quien hay un préstamo: sin banco, y [leDebo] da el signo del saldo (D-035). */
    val persona: Boolean = false,
    val leDebo: Boolean = false,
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
