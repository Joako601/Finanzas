package io.github.joako601.finanzas.recordatorios

import io.github.joako601.finanzas.Contenedor
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import io.github.joako601.finanzas.ETIQUETA_LOG
import io.github.joako601.finanzas.FinanzasApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

/**
 * Corre [tarea] fuera del hilo principal. `goAsync` mantiene vivo el receptor
 * mientras termina la corrutina; el sistema da ~10 s antes de un ANR, así que se corta
 * antes (consultar la base y publicar un aviso tarda mucho menos).
 */
internal fun BroadcastReceiver.enSegundoPlano(context: Context, nombre: String, tarea: suspend (Contenedor) -> Unit) {
    val pendiente = goAsync()
    val contenedor = (context.applicationContext as FinanzasApp).contenedor
    contenedor.alcance.launch {
        try {
            withTimeout(LIMITE_RECEPTOR_MS) { tarea(contenedor) }
        } catch (e: TimeoutCancellationException) {
            Log.w(ETIQUETA_LOG, "Tardó demasiado $nombre", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(ETIQUETA_LOG, "Falló $nombre", e)
            // Un error transitorio en segundo plano no debe cerrar el proceso ni omitir pendiente.finish().
        } finally {
            pendiente.finish()
        }
    }
}

private fun BroadcastReceiver.ejecutarProgramador(context: Context) =
    enSegundoPlano(context, "el programador de avisos") { it.programador.ejecutar() }

private const val LIMITE_RECEPTOR_MS = 8_000L

/** Recibe la alarma programada. No exportado: solo nuestra PendingIntent lo invoca. */
class ReceptorAlarma : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = ejecutarProgramador(context)
}

/**
 * Reprograma cuando el sistema pierde o mueve las alarmas: reinicio del teléfono,
 * cambio de hora o de zona horaria, y actualización de la app (Android borra las
 * alarmas de una app al actualizarla).
 *
 * Está exportado porque así lo exige recibir estos avisos del sistema, pero todos son
 * "broadcasts protegidos": ninguna otra app puede enviarlos. Aun así se valida la
 * acción, y reprogramar es inofensivo e idempotente.
 */
class ReceptorSistema : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in ACCIONES) ejecutarProgramador(context)
    }

    private companion object {
        val ACCIONES = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
