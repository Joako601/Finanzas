package io.github.joako601.finanzas.ui.escaneo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FotosDelEscanerTest {

    @get:Rule
    val carpeta = TemporaryFolder()

    private lateinit var cache: File
    private lateinit var foto: File
    private lateinit var siguiente: File

    @Before
    fun fotos() {
        cache = carpeta.newFolder("cache")
        val escaner = File(cache, "mlkit_docscan_ui_client").apply { mkdirs() }
        foto = File(escaner, "ticket 1.jpg").apply { writeText("foto") }
        siguiente = File(escaner, "ticket 2.jpg").apply { writeText("foto") }
    }

    @Test
    fun borra_la_foto_leida_y_no_la_siguiente() {
        borrarFoto(cache, foto.toURI().toString())

        assertFalse(foto.exists())
        assertTrue(siguiente.exists())
    }

    @Test
    fun nunca_borra_algo_fuera_de_la_cache() {
        val ajena = carpeta.newFile("galeria.jpg")

        borrarFoto(cache, ajena.toURI().toString())
        borrarFoto(cache, "file://${cache.path}/../galeria.jpg")
        borrarFoto(cache, "content://galeria/1")

        assertTrue(ajena.exists())
    }

    @Test
    fun borrar_datos_quita_las_que_quedaron() {
        val otra = File(cache, "otra_cosa").apply { writeText("se queda") }

        borrarFotosDelEscaner(cache)

        assertFalse(foto.exists() || siguiente.exists())
        assertTrue(otra.exists())
    }
}
