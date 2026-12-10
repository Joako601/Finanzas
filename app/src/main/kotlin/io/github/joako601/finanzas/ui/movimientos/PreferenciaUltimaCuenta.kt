package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.ArchivosPreferencias
import android.content.Context
import androidx.core.content.edit
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * La última cuenta usada, en las preferencias privadas de la app. Es solo un id interno
 * (no un monto ni un nombre), igual que la fecha del último respaldo.
 */
class PreferenciaUltimaCuenta(context: Context) : UltimaCuentaUsada {
    private val preferencias = context.getSharedPreferences(ArchivosPreferencias.CAPTURA, Context.MODE_PRIVATE)

    private val valor = MutableStateFlow(preferencias.getLong(CLAVE, SIN_VALOR).takeIf { it != SIN_VALOR }?.let(::CuentaId))
    override val actual: StateFlow<CuentaId?> = valor.asStateFlow()

    override fun guardar(id: CuentaId?) {
        valor.value = id
        preferencias.edit { if (id == null) remove(CLAVE) else putLong(CLAVE, id.valor) }
    }

    private companion object {
        const val CLAVE = "ultima_cuenta"
        const val SIN_VALOR = Long.MIN_VALUE
    }
}
