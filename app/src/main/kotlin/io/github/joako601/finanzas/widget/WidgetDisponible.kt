package io.github.joako601.finanzas.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import io.github.joako601.finanzas.Contenedor
import io.github.joako601.finanzas.ETIQUETA_LOG
import io.github.joako601.finanzas.R
import io.github.joako601.finanzas.core.domain.dinero.Dinero
import io.github.joako601.finanzas.core.ui.MONTO_OCULTO
import io.github.joako601.finanzas.recordatorios.enSegundoPlano
import io.github.joako601.finanzas.ui.perfil.PreferenciasPrivacidad
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * El disponible real en la pantalla de inicio, con registrar y dictar (D-034). Se actualiza al salir
 * de la app, que es donde cambian los datos, y cada 6 horas por el cambio de día.
 */
class WidgetDisponible : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        enSegundoPlano(context, "el widget") { actualizar(context, it) }

    companion object {
        suspend fun actualizar(context: Context, contenedor: Contenedor) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, WidgetDisponible::class.java))
            if (ids.isEmpty()) return
            // Al salir, deja terminar un guardado. En frío, deja cargar los días inhábiles: sin ellos
            // la cifra podría no ser la de Inicio.
            // shortcut: espera fija; si la caché de Mercado tarda más, usar una señal de "ya cargó".
            delay(1_000)
            val privacidad = PreferenciasPrivacidad(context)
            val cifra = try {
                cifraDelWidget(oculto = privacidad.iniciarOculto || privacidad.bloqueo) { contenedor.disponibleAlDia() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(ETIQUETA_LOG, "El widget no pudo leer el disponible", e)
                null
            } ?: context.getString(R.string.widget_sin_dato)
            fun abrir(accion: String) = PendingIntent.getActivity(
                context,
                0,
                Accesos.intento(context, accion),
                PendingIntent.FLAG_IMMUTABLE,
            )
            val vistas = RemoteViews(context.packageName, R.layout.widget_disponible).apply {
                setTextViewText(R.id.widget_cifra, cifra)
                setOnClickPendingIntent(R.id.widget_raiz, abrir(Intent.ACTION_MAIN))
                setOnClickPendingIntent(R.id.widget_registrar, abrir(Accesos.REGISTRAR))
                setOnClickPendingIntent(R.id.widget_dictar, abrir(Accesos.DICTAR))
            }
            manager.updateAppWidget(ids, vistas)
        }
    }
}

/** Con el modo discreto al abrir o el bloqueo activos no se enseña el monto, y ni siquiera se lee. */
internal suspend fun cifraDelWidget(oculto: Boolean, leer: suspend () -> Dinero?): String? =
    if (oculto) MONTO_OCULTO else leer()?.formatear()
