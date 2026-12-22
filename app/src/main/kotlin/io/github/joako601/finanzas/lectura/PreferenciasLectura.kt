package io.github.joako601.finanzas.lectura

import io.github.joako601.finanzas.ArchivosPreferencias
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import io.github.joako601.finanzas.core.domain.aviso.LectorAvisos
import io.github.joako601.finanzas.core.domain.libro.CuentaId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** A qué cuenta de Kren va lo que avisa cada banco. Se aprende al guardar la primera sugerencia. */
interface CuentasPorBanco {
    fun de(paquete: String): CuentaId?
    fun guardar(paquete: String, id: CuentaId)

    class EnMemoria : CuentasPorBanco {
        private val mapa = mutableMapOf<String, CuentaId>()
        override fun de(paquete: String) = mapa[paquete]
        override fun guardar(paquete: String, id: CuentaId) {
            mapa[paquete] = id
        }
    }
}

/** Una app que mandó avisos: candidata a leerse como banco. Solo se guarda su nombre. */
data class AppQueAvisa(val paquete: String, val nombre: String, val leida: Boolean, val verificada: Boolean = false)

/**
 * Qué apps se leen y lo aprendido de ellas, en las preferencias privadas de la app.
 *
 * - Nu se lee siempre (formato verificado).
 * - Las demás, solo si el usuario las activa. Para elegirlas se guarda el nombre de cada
 *   app que manda un aviso con un monto en pesos, nunca su contenido. Así la lista no se
 *   llena de apps que no manejan dinero.
 */
class PreferenciasLectura(context: Context) : CuentasPorBanco {
    private val contexto = context.applicationContext
    private val preferencias = contexto.getSharedPreferences(ArchivosPreferencias.LECTURA_BANCOS, Context.MODE_PRIVATE).also {
        it.edit { remove("apps_vistas") }
    }

    private val _apps = MutableStateFlow(leerApps())

    /** Apps que han avisado, Nu primero y luego por nombre. */
    val apps: StateFlow<List<AppQueAvisa>> = _apps

    /** Vuelve a leer la lista tras "Borrar datos", que limpia el archivo por fuera de esta clase. */
    fun recargar() {
        _apps.value = leerApps()
    }

    fun seLee(paquete: String): Boolean = paquete in LectorAvisos.verificados || paquete in elegidas()

    fun cambiarLectura(paquete: String, leer: Boolean) {
        val nuevas = if (leer) elegidas() + paquete else elegidas() - paquete
        preferencias.edit { putStringSet(ELEGIDAS, nuevas) }
        _apps.value = leerApps()
    }

    /** Lo llama el servicio con cada aviso que menciona un monto; escribe solo si la app es nueva. */
    fun recordarApp(paquete: String, nombre: String) {
        val vistas = preferencias.getStringSet(VISTAS, emptySet()).orEmpty()
        if (vistas.any { it.substringBefore(SEPARADOR) == paquete }) return
        preferencias.edit { putStringSet(VISTAS, vistas + "$paquete$SEPARADOR$nombre") }
        _apps.value = leerApps()
    }

    override fun de(paquete: String): CuentaId? =
        preferencias.getLong(CUENTA + paquete, SIN_VALOR).takeIf { it != SIN_VALOR }?.let(::CuentaId)

    override fun guardar(paquete: String, id: CuentaId) {
        preferencias.edit { putLong(CUENTA + paquete, id.valor) }
    }

    /** Tras restaurar un respaldo: los ids son de los datos anteriores. Las apps elegidas se conservan. */
    fun olvidarCuentas() {
        preferencias.edit { preferencias.all.keys.filter { it.startsWith(CUENTA) }.forEach(::remove) }
    }

    /** Si ya se mostró la invitación de Inicio a leer los avisos; desde Perfil se activa igual. */
    var invitacionDescartada: Boolean
        get() = preferencias.getBoolean(INVITACION_DESCARTADA, false)
        set(valor) = preferencias.edit { putBoolean(INVITACION_DESCARTADA, valor) }

    /** Si el usuario concedió a Kren el acceso a notificaciones en los ajustes de Android. */
    fun accesoConcedido(): Boolean =
        contexto.packageName in NotificationManagerCompat.getEnabledListenerPackages(contexto)

    /** El ajuste de Android, directo en Kren desde Android 11; antes, la lista de apps. */
    fun intentAcceso(): Intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            ComponentName(contexto, ServicioLecturaBancos::class.java).flattenToString(),
        )
    } else {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    private fun elegidas(): Set<String> = preferencias.getStringSet(ELEGIDAS, emptySet()).orEmpty()

    private fun leerApps(): List<AppQueAvisa> {
        val elegidas = elegidas()
        val vistas = preferencias.getStringSet(VISTAS, emptySet()).orEmpty()
            .map { AppQueAvisa(it.substringBefore(SEPARADOR), it.substringAfter(SEPARADOR), it.substringBefore(SEPARADOR) in elegidas) }
            .filter { it.paquete !in LectorAvisos.verificados }
            .sortedBy { it.nombre.lowercase() }
        // Los verificados aparecen siempre, aunque todavía no hayan mandado ningún aviso.
        return LectorAvisos.verificados.map { (paquete, nombre) -> AppQueAvisa(paquete, nombre, leida = true, verificada = true) } + vistas
    }

    private companion object {
        const val ELEGIDAS = "apps_elegidas"
        /** Clave nueva: la versión anterior guardaba todas las apps, con o sin montos. */
        const val VISTAS = "apps_con_montos"
        const val CUENTA = "cuenta_"
        const val SEPARADOR = '\t'
        const val SIN_VALOR = Long.MIN_VALUE
        const val INVITACION_DESCARTADA = "invitacion_descartada"
    }
}
