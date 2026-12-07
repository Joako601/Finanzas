package io.github.joako601.finanzas.nube.mercado

import io.github.joako601.finanzas.nube.catalogo.ProductoFinanciero
import io.github.joako601.finanzas.nube.divisas.TipoCambio
import io.github.joako601.finanzas.nube.red.DecimalJson
import io.github.joako601.finanzas.nube.red.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.math.BigDecimal

/** Un indicador económico de México (CETES_28, TASA_OBJETIVO, UDI, FIX). */
@Serializable
data class IndicadorEconomico(
    val clave: String,
    val nombre: String,
    val valor: @Serializable(with = DecimalJson::class) BigDecimal,
    val unidad: String,
    val fecha: String,
    val fuente: String,
)

/**
 * Lo último que se recibió del servidor para la pestaña Mercado. Inmutable; se reemplaza
 * entero en cada actualización. [uid] es la cuenta que lo pidió: la caché de otra cuenta no
 * se muestra nunca. [recibidoEn] es la hora del teléfono (epoch ms) de la última respuesta.
 * [diasInhabiles] son fechas ISO (`2026-11-16`).
 */
@Serializable
data class DatosMercado(
    val uid: String,
    val recibidoEn: Long,
    val cotizaciones: List<TipoCambio>,
    val indicadores: List<IndicadorEconomico>,
    val productos: List<ProductoFinanciero>,
    val diasInhabiles: List<String> = emptyList(),
) {
    fun indicador(clave: String): IndicadorEconomico? = indicadores.firstOrNull { it.clave == clave }

    companion object {
        const val CETES_28 = "CETES_28"
    }
}

// --- JSON de la caché: los mismos campos que el backend, más `version`. ---

private const val VERSION_CACHE = 1

internal fun DatosMercado.aJson(): String =
    JsonObject(mapOf("version" to JsonPrimitive(VERSION_CACHE)) + json.encodeToJsonElement(DatosMercado.serializer(), this).jsonObject).toString()

/** `null` si el archivo está dañado o es de otra versión: se trata como si no hubiera caché. */
internal fun datosMercadoDesdeJson(texto: String): DatosMercado? = try {
    val raiz = json.parseToJsonElement(texto).jsonObject
    if (raiz["version"]?.jsonPrimitive?.int != VERSION_CACHE) null else json.decodeFromJsonElement(DatosMercado.serializer(), raiz)
} catch (_: IllegalArgumentException) {
    // SerializationException (y NumberFormatException) heredan de IllegalArgumentException.
    null
}
