package io.github.joako601.finanzas.ui.movimientos

import io.github.joako601.finanzas.ArchivosPreferencias
import android.content.Context
import androidx.core.content.edit
import io.github.joako601.finanzas.core.domain.voz.PalabrasSugeridas
import io.github.joako601.finanzas.core.domain.voz.normalizarVoz

/**
 * Palabras con las que el dictado reconoce cada categoría ("uber" → Transporte).
 * Mientras el usuario no las toque, valen las sugeridas por la app; al guardar la
 * categoría quedan las suyas. Se guardan por nombre de categoría, sin montos.
 */
interface PalabrasDictado {
    fun de(nombreCategoria: String): List<String>
    fun guardar(nombreAnterior: String?, nombre: String, palabras: List<String>)

    /** Para pruebas y vistas previas: solo vive mientras exista el objeto. */
    class EnMemoria : PalabrasDictado {
        private val propias = mutableMapOf<String, List<String>>()
        override fun de(nombreCategoria: String) = propias[normalizarVoz(nombreCategoria)] ?: PalabrasSugeridas.para(nombreCategoria)
        override fun guardar(nombreAnterior: String?, nombre: String, palabras: List<String>) {
            nombreAnterior?.let { propias.remove(normalizarVoz(it)) }
            propias[normalizarVoz(nombre)] = palabras
        }
    }
}

/** En las preferencias privadas de la app, como la última cuenta usada. */
class PreferenciaPalabrasDictado(context: Context) : PalabrasDictado {
    private val preferencias = context.getSharedPreferences(ArchivosPreferencias.DICTADO, Context.MODE_PRIVATE)

    override fun de(nombreCategoria: String): List<String> =
        preferencias.getStringSet(clave(nombreCategoria), null)?.sorted() ?: PalabrasSugeridas.para(nombreCategoria)

    override fun guardar(nombreAnterior: String?, nombre: String, palabras: List<String>) {
        preferencias.edit {
            nombreAnterior?.let { remove(clave(it)) }
            putStringSet(clave(nombre), palabras.toSet())
        }
    }

    private fun clave(nombre: String) = "palabras:" + normalizarVoz(nombre)
}

/** Lo que se agrega a mano: minúsculas, sin acentos ni signos y sin repetir. */
internal fun limpiarPalabra(texto: String): String =
    normalizarVoz(texto).replace(Regex("[^a-zñ0-9 ]"), " ").replace(Regex(" +"), " ").trim().take(30)
