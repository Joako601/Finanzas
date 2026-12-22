package io.github.joako601.finanzas.nube.mercado

import io.github.joako601.finanzas.nube.catalogo.RepositorioCatalogo
import io.github.joako601.finanzas.nube.catalogo.ResultadoCatalogo
import io.github.joako601.finanzas.nube.divisas.RepositorioDivisas
import io.github.joako601.finanzas.nube.divisas.ResultadoDivisasActuales
import java.math.BigDecimal
import java.time.LocalDate

/** Datos de ejemplo para debug sin backend. Las cifras no son reales. */
internal class FuenteMercadoFalsa(
    private val divisas: RepositorioDivisas,
    private val catalogo: RepositorioCatalogo,
) : FuenteMercado {
    override suspend fun obtener(): ResultadoFuente {
        val fecha = LocalDate.now().toString()
        val fuente = "Ejemplo sin verificar"
        return ResultadoFuente.Exito(
            ParteMercado(
                cotizaciones = (divisas.obtenerCotizacionesPrincipales() as? ResultadoDivisasActuales.Exito)?.cotizaciones,
                indicadores = listOf(
                    IndicadorEconomico(DatosMercado.CETES_28, "CETES 28 días", BigDecimal("7.25"), "%", fecha, fuente),
                    IndicadorEconomico("TASA_OBJETIVO", "Tasa objetivo Banxico", BigDecimal("7.00"), "%", fecha, fuente),
                    IndicadorEconomico("UDI", "UDI", BigDecimal("8.512345"), "MXN", fecha, fuente),
                    IndicadorEconomico("FIX", "Dólar FIX", BigDecimal("18.4521"), "MXN", fecha, fuente),
                ),
                productos = (catalogo.obtenerProductos() as? ResultadoCatalogo.Exito)?.productos,
                diasInhabiles = listOf("2026-11-16", "2026-12-12", "2026-12-25", "2027-01-01", "2027-02-01", "2027-03-15"),
            ),
        )
    }
}
