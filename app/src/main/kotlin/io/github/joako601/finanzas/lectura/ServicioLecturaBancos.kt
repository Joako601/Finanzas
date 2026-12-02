package io.github.joako601.finanzas.lectura

import android.app.Notification
import android.content.pm.ApplicationInfo
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.joako601.finanzas.FinanzasApp
import io.github.joako601.finanzas.core.domain.aviso.LectorAvisos
import kotlinx.coroutines.launch

/**
 * Lee los avisos de los bancos y deja movimientos sugeridos para confirmar en Inicio.
 *
 * Android lo conecta cuando el usuario concede el acceso a notificaciones. De las apps que
 * no se leen solo se recuerda el nombre (para poder activarlas); su contenido se ignora.
 * Del aviso no se guarda el texto, solo lo que [LectorAvisos] saca de él.
 */
class ServicioLecturaBancos : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val app = application as FinanzasApp
        val preferencias = app.contenedor.preferenciasLectura
        val n = sbn.notification
        if (sbn.packageName == packageName || n.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        // Los resúmenes de grupo no traen texto (visto en Nu).
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = n.extras
        val titulo = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val texto = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()
        // Solo se ofrece activar apps que hablan de dinero; del aviso no se guarda nada.
        if (CON_MONTO.containsMatchIn("$titulo $texto")) preferencias.recordarApp(sbn.packageName, nombreDeApp(sbn))
        if (!preferencias.seLee(sbn.packageName)) return

        val aviso = LectorAvisos.leer(sbn.packageName, n.channelId, titulo, texto) ?: return
        app.contenedor.alcance.launch {
            app.contenedor.repositorioAvisos.agregar("${sbn.key}|${sbn.postTime}", sbn.packageName, aviso, sbn.postTime)
        }
    }

    /** El aviso trae la información de su app: así se lee el nombre sin pedir ver las apps instaladas. */
    private fun nombreDeApp(sbn: StatusBarNotification): String {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            sbn.notification.extras.getParcelable(EXTRA_APP_INFO, ApplicationInfo::class.java)
        } else {
            @Suppress("DEPRECATION")
            sbn.notification.extras.getParcelable(EXTRA_APP_INFO)
        }
        return info?.let { runCatching { packageManager.getApplicationLabel(it).toString() }.getOrNull() } ?: sbn.packageName
    }

    private companion object {
        /** Notification.EXTRA_BUILDER_APPLICATION_INFO; oculta en el SDK pero presente en todos los avisos. */
        const val EXTRA_APP_INFO = "android.appInfo"

        val CON_MONTO = Regex("""\$\s?\d""")
    }
}
