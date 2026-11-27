package io.github.joako601.finanzas.nube.catalogo

import io.github.joako601.finanzas.nube.R
import java.math.BigDecimal
import java.net.URI
import java.net.URISyntaxException

/** Campos del formulario de producto, en el orden en que se muestran. */
internal enum class CampoProducto { NOMBRE, ENTIDAD, CATEGORIA, COSTO, PERIODICIDAD, TASA, DETALLE, FUENTE, IMAGEN }

/**
 * Lo que el administrador va escribiendo. Los números se guardan como texto para no
 * pelear con el teclado; [validar] usa las mismas reglas que `GuardarProductoRequest`
 * del backend, así casi nunca llega un 400.
 */
internal data class BorradorProducto(
    val nombre: String = "",
    val entidad: String = "",
    val categoria: String = "",
    val costo: String = "",
    val periodicidad: String = "",
    val tasa: String = "",
    val detalle: String = "",
    val fuente: String = "",
    val imageUrl: String = "",
    val verificado: Boolean = false,
) {
    /** Errores por campo (texto de `strings_catalogo.xml`); vacío si se puede guardar. */
    fun validar(): Map<CampoProducto, Int> = buildMap {
        obligatorio(CampoProducto.NOMBRE, nombre, 120)
        obligatorio(CampoProducto.ENTIDAD, entidad, 80)
        obligatorio(CampoProducto.CATEGORIA, categoria, 60)
        obligatorio(CampoProducto.PERIODICIDAD, periodicidad, 40)
        obligatorio(CampoProducto.DETALLE, detalle, 280)
        obligatorio(CampoProducto.FUENTE, fuente, 160)
        when {
            costo.isBlank() -> put(CampoProducto.COSTO, R.string.admin_error_obligatorio)
            costoPesos() == null -> put(CampoProducto.COSTO, R.string.admin_error_costo)
        }
        if (tasa.isNotBlank() && tasaAnual() == null) put(CampoProducto.TASA, R.string.admin_error_tasa)
        if (imageUrl.isNotBlank() && !esUrlHttps(imageUrl.trim())) put(CampoProducto.IMAGEN, R.string.admin_error_url)
    }

    /** Pesos enteros ≥ 0; acepta "1,250" y "1250". */
    fun costoPesos(): Long? = costo.trim().replace(",", "").takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
        ?.toLongOrNull()

    /** 0–500 con hasta 2 decimales; acepta coma o punto decimal. */
    fun tasaAnual(): BigDecimal? {
        val valor = tasa.trim().replace(',', '.').toBigDecimalOrNull() ?: return null
        return valor.takeIf { it.signum() >= 0 && it <= BigDecimal(500) && it.scale() <= 2 }
    }

    /** Para la vista previa: lo que aún no es válido se muestra vacío o en cero. */
    fun aProducto(id: Long = 0): ProductoFinanciero = ProductoFinanciero(
        id = id,
        nombre = nombre.trim(),
        categoria = categoria.trim(),
        entidad = entidad.trim(),
        costoReferenciaPesos = costoPesos() ?: 0,
        periodicidad = periodicidad.trim(),
        detalleReferencia = detalle.trim(),
        fuenteReferencia = fuente.trim(),
        imageUrl = imageUrl.trim().takeIf(::esUrlHttps),
        tasaAnualReferencia = tasaAnual()?.toDouble(),
        verificado = verificado,
    )

    /** Cuerpo de `POST/PUT /api/v1/admin/productos`. Solo llamar si [validar] está vacío. */
    fun aJson(): String = buildString {
        append('{')
        append("\"nombre\":").append(texto(nombre)).append(',')
        append("\"categoria\":").append(texto(categoria)).append(',')
        append("\"entidad\":").append(texto(entidad)).append(',')
        append("\"costoReferenciaPesos\":").append(costoPesos() ?: 0).append(',')
        append("\"periodicidad\":").append(texto(periodicidad)).append(',')
        append("\"tasaAnualReferencia\":").append(tasaAnual()?.toPlainString() ?: "null").append(',')
        append("\"detalleReferencia\":").append(texto(detalle)).append(',')
        append("\"fuenteReferencia\":").append(texto(fuente)).append(',')
        append("\"imageUrl\":").append(imageUrl.trim().takeIf { it.isNotEmpty() }?.let(::texto) ?: "null").append(',')
        append("\"verificado\":").append(verificado)
        append('}')
    }

    private fun MutableMap<CampoProducto, Int>.obligatorio(campo: CampoProducto, valor: String, maximo: Int) {
        val limpio = valor.trim()
        when {
            limpio.isEmpty() -> put(campo, R.string.admin_error_obligatorio)
            limpio.length > maximo -> put(campo, R.string.admin_error_muy_largo)
        }
    }

    companion object {
        fun desde(producto: ProductoFinanciero): BorradorProducto = BorradorProducto(
            nombre = producto.nombre,
            entidad = producto.entidad,
            categoria = producto.categoria,
            costo = producto.costoReferenciaPesos.toString(),
            periodicidad = producto.periodicidad,
            tasa = producto.tasaAnualReferencia?.let { BigDecimal.valueOf(it).stripTrailingZeros().toPlainString() }.orEmpty(),
            detalle = producto.detalleReferencia,
            fuente = producto.fuenteReferencia,
            imageUrl = producto.imageUrl.orEmpty(),
            verificado = producto.verificado,
        )

        /** Máximo de caracteres por campo, para el contador del formulario. */
        fun maximo(campo: CampoProducto): Int = when (campo) {
            CampoProducto.NOMBRE -> 120
            CampoProducto.ENTIDAD -> 80
            CampoProducto.CATEGORIA -> 60
            CampoProducto.PERIODICIDAD -> 40
            CampoProducto.DETALLE -> 280
            CampoProducto.FUENTE -> 160
            CampoProducto.IMAGEN -> 500
            CampoProducto.COSTO -> 9
            CampoProducto.TASA -> 6
        }
    }
}

private fun esUrlHttps(url: String): Boolean = url.length <= 500 && try {
    val uri = URI(url)
    uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
} catch (_: URISyntaxException) {
    false
}

/** Cadena JSON con comillas y escapes. */
private fun texto(valor: String): String = buildString {
    append('"')
    valor.trim().forEach { c ->
        when {
            c == '"' -> append("\\\"")
            c == '\\' -> append("\\\\")
            c == '\n' -> append("\\n")
            c.code < 0x20 -> append("\\u%04x".format(c.code))
            else -> append(c)
        }
    }
    append('"')
}
