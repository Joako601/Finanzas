package io.github.joako601.finanzas.core.domain.dinero

import kotlin.math.log10

/**
 * Cuánto pesa este monto frente a [total]: 0 = casi nada, 1 = todo lo que hay.
 * Con $27,000 disponibles, $30 pesa 0.02, $236 pesa 0.14 y $8,000 pesa 0.74.
 */
public fun Dinero.pesoFrenteA(total: Dinero): Float =
    if (total.esPositivo) pesoDeFraccion(absoluto().centavos.toDouble() / total.centavos) else 1f

/** El mismo peso para una parte ya calculada (0 a 1). Logarítmico: así se sienten también los montos chicos. */
public fun pesoDeFraccion(fraccion: Double): Float =
    (log10(1 + 99 * fraccion.coerceIn(0.0, 1.0)) / 2).toFloat()
