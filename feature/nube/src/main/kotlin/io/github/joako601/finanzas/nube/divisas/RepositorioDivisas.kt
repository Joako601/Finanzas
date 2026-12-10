package io.github.joako601.finanzas.nube.divisas

/** Resultado de consultar las cotizaciones principales frente a MXN. */
sealed interface ResultadoDivisasActuales {
    data class Exito(val cotizaciones: List<TipoCambio>) : ResultadoDivisasActuales
    data object SinConexion : ResultadoDivisasActuales
    data object SesionExpirada : ResultadoDivisasActuales
    data object ErrorServidor : ResultadoDivisasActuales
}

/** Contrato de acceso a divisas (remoto hacia Spring Boot o falso para pruebas/demo). */
interface RepositorioDivisas {
    suspend fun obtenerCotizacionesPrincipales(): ResultadoDivisasActuales
}
