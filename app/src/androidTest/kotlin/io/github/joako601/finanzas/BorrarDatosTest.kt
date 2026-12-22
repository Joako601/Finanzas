package io.github.joako601.finanzas

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import coil3.imageLoader
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** "Borrar datos" también quita lo que vive fuera de la base: Mercado, imágenes y fotos de tickets. */
@RunWith(AndroidJUnit4::class)
class BorrarDatosTest {

    private val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as FinanzasApp

    @Test
    fun borrar_datos_no_deja_archivos_de_mercado_imagenes_ni_fotos() {
        val archivos = listOf(
            File(app.noBackupFilesDir, "mercado/mercado.json"),
            File(app.noBackupFilesDir, "mercado/alertas.txt"),
            File(app.cacheDir, "mlkit_docscan_ui_client/ticket.jpg"),
        )
        archivos.forEach {
            it.parentFile?.mkdirs()
            it.writeText("dato")
        }
        val imagenes = checkNotNull(app.imageLoader.diskCache)
        checkNotNull(imagenes.openEditor("foto")).run {
            imagenes.fileSystem.write(data) { writeUtf8("imagen") }
            imagenes.fileSystem.write(metadata) { writeUtf8("") }
            commit()
        }
        checkNotNull(imagenes.openSnapshot("foto")).close()

        runBlocking { app.contenedor.borrarDatosLocales() }

        archivos.forEach { assertFalse("quedó ${it.name}", it.exists()) }
        assertNull(imagenes.openSnapshot("foto"))
    }
}
