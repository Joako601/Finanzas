package io.github.joako601.finanzas.widget

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import io.github.joako601.finanzas.MainActivity
import io.github.joako601.finanzas.R
import kotlinx.coroutines.flow.MutableStateFlow
import io.github.joako601.finanzas.core.voz.R as RVoz

/**
 * Entradas directas a la hoja de registro desde el widget y los atajos del ícono (D-034). El intento
 * solo lleva la acción, sin datos: si otra app lo manda, lo más que logra es abrir la hoja vacía.
 */
internal object Accesos {
    const val REGISTRAR = "io.github.joako601.finanzas.REGISTRAR"
    const val DICTAR = "io.github.joako601.finanzas.DICTAR"

    /** Lo pedido desde fuera; espera aquí hasta que la app se desbloquea y muestra Inicio. */
    val pedido = MutableStateFlow<String?>(null)

    fun recibir(intento: Intent) {
        // Volver desde Recientes repite el intento original: ese ya se atendió.
        if (intento.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        if (intento.action == REGISTRAR || intento.action == DICTAR) pedido.value = intento.action
    }

    fun intento(contexto: Context, accion: String): Intent = Intent(contexto, MainActivity::class.java)
        .setAction(accion)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    /** Por código y no en XML: ahí el paquete va fijo y aquí cambia entre debug y release. */
    fun publicarAtajos(contexto: Context) {
        fun atajo(accion: String, texto: Int, icono: Int) = ShortcutInfoCompat.Builder(contexto, accion)
            .setShortLabel(contexto.getString(texto))
            .setIcon(IconCompat.createWithResource(contexto, icono))
            .setIntent(intento(contexto, accion))
            .build()
        ShortcutManagerCompat.setDynamicShortcuts(
            contexto,
            listOf(
                atajo(REGISTRAR, R.string.registrar, R.drawable.ic_agregar),
                atajo(DICTAR, R.string.acceso_dictar, RVoz.drawable.ic_microfono),
            ),
        )
    }
}
