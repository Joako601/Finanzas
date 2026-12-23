package io.github.joako601.finanzas.nube.divisas

import java.math.BigDecimal

/**
 * Implementación local de demostración y pruebas unitarias de [RepositorioDivisas].
 */
class RepositorioDivisasFalso : RepositorioDivisas {

    private val tasasContraMxn = mapOf(
        "USD" to BigDecimal("19.8500"),
        "EUR" to BigDecimal("21.4200"),
        "CAD" to BigDecimal("14.3100"),
        "MXN" to BigDecimal.ONE,
    )

    override suspend fun obtenerCotizacionesPrincipales(): ResultadoDivisasActuales =
        ResultadoDivisasActuales.Exito(
            listOf("USD", "EUR", "CAD").map { base ->
                TipoCambio(
                    monedaBase = base,
                    monedaDestino = "MXN",
                    fecha = FECHA_DEMO,
                    tasa = tasasContraMxn.getValue(base),
                    fuente = "Demostración local",
                    desdeCache = true,
                )
            },
        )

    private companion object {
        const val FECHA_DEMO = "2026-11-23"
    }
}
