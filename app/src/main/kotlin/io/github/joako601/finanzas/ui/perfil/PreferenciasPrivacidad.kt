package io.github.joako601.finanzas.ui.perfil

import io.github.joako601.finanzas.ArchivosPreferencias
import android.app.KeyguardManager
import android.content.Context
import android.view.Window
import android.view.WindowManager
import androidx.core.content.edit

/** Los interruptores de Privacidad que se guardan. */
interface AjustesPrivacidad {
    var iniciarOculto: Boolean
    var ocultarEnRecientes: Boolean
    var bloqueo: Boolean
}

/**
 * Ajustes de "Privacidad y seguridad" y las marcas de la bienvenida y de usar sin cuenta, en las preferencias
 * privadas de la app. Solo interruptores: ningún monto ni nombre.
 */
class PreferenciasPrivacidad(context: Context) : AjustesPrivacidad {
    private val preferencias = context.getSharedPreferences(ArchivosPreferencias.PRIVACIDAD, Context.MODE_PRIVATE)

    /** Modo discreto: abrir la app con los montos de Inicio ocultos. */
    override var iniciarOculto: Boolean
        get() = preferencias.getBoolean("iniciar_oculto", false)
        set(valor) = preferencias.edit { putBoolean("iniciar_oculto", valor) }

    /** FLAG_SECURE: la vista previa de apps recientes sale en blanco y no se permiten capturas. */
    override var ocultarEnRecientes: Boolean
        get() = preferencias.getBoolean("ocultar_recientes", false)
        set(valor) = preferencias.edit { putBoolean("ocultar_recientes", valor) }

    /** Pedir el PIN, patrón o huella del teléfono al abrir la app. */
    override var bloqueo: Boolean
        get() = preferencias.getBoolean("bloqueo", false)
        set(valor) = preferencias.edit { putBoolean("bloqueo", valor) }

    /** La bienvenida del Día 1 ya se mostró (o se saltó). */
    var bienvenidaVista: Boolean
        get() = preferencias.getBoolean("bienvenida_vista", false)
        set(valor) = preferencias.edit { putBoolean("bienvenida_vista", valor) }

    /** Eligió "Usar sin cuenta": la app abre directo en finanzas. Se olvida al entrar con una cuenta. */
    var sinCuenta: Boolean
        get() = preferencias.getBoolean("sin_cuenta", false)
        set(valor) = preferencias.edit { putBoolean("sin_cuenta", valor) }
}

/** Solo se puede bloquear si el teléfono tiene PIN, patrón, contraseña o huella. */
fun dispositivoSeguro(context: Context): Boolean =
    context.getSystemService(KeyguardManager::class.java).isDeviceSecure

fun aplicarPantallaSegura(window: Window, activa: Boolean) {
    if (activa) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } else {
        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }
}
