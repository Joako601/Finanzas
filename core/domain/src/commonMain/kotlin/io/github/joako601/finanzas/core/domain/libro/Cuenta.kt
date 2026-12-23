package io.github.joako601.finanzas.core.domain.libro

import kotlin.jvm.JvmInline

/**
 * Clasificación contable de una cuenta.
 *
 * En partida doble, "cuenta" significa cualquier lugar donde se anota dinero: lo que
 * el usuario llama cuenta (efectivo, débito) y también lo que llama categoría (comida,
 * sueldo). La interfaz los muestra separados, pero el libro los trata igual.
 *
 * Convención de signos (la estándar de contabilidad, con cargo positivo):
 * - ACTIVO, PERSONA y GASTO aumentan con montos positivos.
 * - PASIVO, CAPITAL e INGRESO aumentan con montos negativos.
 * Así, cada movimiento suma exactamente cero.
 */
public enum class TipoCuenta {
    /** Dinero que tienes: efectivo, cuentas de débito. */
    ACTIVO,

    /** Dinero que debes: tarjetas de crédito (en una fase posterior). */
    PASIVO,

    /** Contrapartida de los saldos iniciales: lo que ya tenías antes de usar la app. */
    CAPITAL,

    /** Categorías de ingreso: quincena, aguinaldo, PTU. */
    INGRESO,

    /** Categorías de gasto: súper, transporte, servicios. */
    GASTO,

    /** Alguien con quien hay un préstamo (D-035): saldo positivo = te debe; negativo = le debes. */
    PERSONA,
    ;

    /** Cuentas donde vive el dinero, en contraste con las categorías. */
    public val esDeDinero: Boolean get() = this == ACTIVO || this == PASIVO

    /** Tiene un saldo propio que se arrastra: el dinero y lo que se debe con cada persona. */
    public val llevaSaldo: Boolean get() = esDeDinero || this == PERSONA
}

@JvmInline
public value class CuentaId(public val valor: Long)

public data class Cuenta(
    val id: CuentaId,
    val nombre: String,
    val tipo: TipoCuenta,
    val archivada: Boolean = false,
    /** Clave de un ícono local elegido para una categoría propia; `null` = se deduce del nombre (v7). */
    val icono: String? = null,
    /** CLABE de 18 dígitos, opcional; solo para tenerla a la mano. */
    val clabe: String? = null,
    /** Últimos 4 dígitos de la tarjeta, opcional. El número completo nunca se guarda. */
    val terminacion: String? = null,
) {
    init {
        require(nombre.isNotBlank()) { "La cuenta necesita nombre" }
        require(nombre.length <= LARGO_MAXIMO_NOMBRE) { "Nombre de cuenta demasiado largo" }
        require(clabe == null || clabeValida(clabe)) { "CLABE inválida" }
        require(terminacion == null || terminacionValida(terminacion)) { "La terminación son 4 dígitos" }
    }

    public companion object {
        public const val LARGO_MAXIMO_NOMBRE: Int = 60
    }
}

/** 18 dígitos y el dígito de control de Banxico: pesos 3, 7, 1 sobre los primeros 17. */
public fun clabeValida(texto: String): Boolean {
    if (texto.length != 18 || !texto.all { it in '0'..'9' }) return false
    val suma = (0 until 17).sumOf { i -> (texto[i] - '0') * PESOS_CLABE[i % 3] % 10 }
    return (10 - suma % 10) % 10 == texto[17] - '0'
}

/** Los últimos 4 dígitos de una tarjeta. */
public fun terminacionValida(texto: String): Boolean = texto.length == 4 && texto.all { it in '0'..'9' }

private val PESOS_CLABE = intArrayOf(3, 7, 1)
