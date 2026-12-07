package io.github.joako601.finanzas.nube.red

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonUnquotedLiteral
import kotlinx.serialization.json.jsonPrimitive
import java.math.BigDecimal
import kotlin.math.abs

/**
 * JSON del backend y de la caché. Ignora campos nuevos del servidor (agregar uno no rompe
 * versiones viejas) y escribe también los valores por omisión, para que el backend reciba
 * `"verificado": false` y `"imageUrl": null` explícitos.
 */
internal val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    // Un null en un campo con valor por omisión (p. ej. "verificado": null) vale ese valor, como antes.
    coerceInputValues = true
}

/** `null` si [cuerpo] no es JSON válido o no tiene la forma de [T]: la respuesta se trata como error. */
internal inline fun <reified T> decodificarONulo(cuerpo: String): T? = try {
    json.decodeFromString<T>(cuerpo)
} catch (_: IllegalArgumentException) {
    // SerializationException hereda de IllegalArgumentException.
    null
}

/**
 * [BigDecimal] sin pasar por `Double`: lee el texto exacto del número (o de una cadena, como
 * manda el backend algunas tasas) y lo escribe como número JSON sin redondear.
 */
internal object DecimalJson : KSerializer<BigDecimal> {
    /** Lo mismo que aceptaba el lector anterior: exponentes de hasta 4 dígitos. */
    private const val MAX_ESCALA = 9_999

    override val descriptor = PrimitiveSerialDescriptor("BigDecimal", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): BigDecimal {
        val valor = (decoder as JsonDecoder).decodeJsonElement().jsonPrimitive
        if (valor is JsonNull) throw SerializationException("Decimal requerido")
        val decimal = valor.content.toBigDecimalOrNull() ?: throw SerializationException("Decimal inválido: ${valor.content}")
        // Un exponente absurdo ("1e999999999") se volvería millones de dígitos al formatearlo.
        if (abs(decimal.scale()) > MAX_ESCALA) throw SerializationException("Decimal fuera de rango: ${valor.content}")
        return decimal
    }

    @OptIn(ExperimentalSerializationApi::class)
    override fun serialize(encoder: Encoder, value: BigDecimal) =
        (encoder as JsonEncoder).encodeJsonElement(JsonUnquotedLiteral(value.toPlainString()))
}
