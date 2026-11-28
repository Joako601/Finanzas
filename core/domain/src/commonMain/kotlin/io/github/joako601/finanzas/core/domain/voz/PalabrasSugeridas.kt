package io.github.joako601.finanzas.core.domain.voz

/**
 * Palabras que la app propone para reconocer cada categoría del catálogo inicial al dictar
 * ("uber" → Transporte). El usuario puede quitar estas y agregar las suyas desde
 * Perfil → Categorías; una categoría propia empieza sin sugerencias.
 */
public object PalabrasSugeridas {

    public fun para(nombreCategoria: String): List<String> = SUGERIDAS[normalizarVoz(nombreCategoria)].orEmpty()

    private val SUGERIDAS: Map<String, List<String>> = mapOf(
        "super y despensa" to listOf("super", "despensa", "mandado", "walmart", "soriana", "chedraui", "costco", "oxxo"),
        "comida fuera" to listOf("comida", "restaurante", "tacos", "cafe", "starbucks", "rappi", "uber eats", "didi food"),
        "transporte" to listOf("uber", "didi", "taxi", "metro", "metrobus", "camion", "pasaje", "estacionamiento", "caseta"),
        "gasolina" to listOf("gasolina", "combustible", "pemex"),
        "renta o hipoteca" to listOf("renta", "hipoteca"),
        "luz, agua y gas" to listOf("luz", "agua", "gas", "cfe"),
        "internet y telefono" to listOf("internet", "telefono", "celular", "recarga", "telcel", "telmex", "izzi", "totalplay"),
        "salud" to listOf("doctor", "medico", "farmacia", "medicina", "consulta", "dentista", "hospital"),
        "educacion" to listOf("colegiatura", "escuela", "curso", "libro", "inscripcion"),
        "ropa y calzado" to listOf("ropa", "zapatos", "tenis", "playera", "pantalon"),
        "entretenimiento" to listOf("cine", "concierto", "fiesta", "boletos", "videojuego", "bar"),
        "suscripciones" to listOf("netflix", "spotify", "disney", "amazon prime", "hbo", "youtube", "suscripcion"),
        "mascotas" to listOf("veterinario", "croquetas", "perro", "gato"),
        "regalos" to listOf("regalo", "cumpleanos"),
        "impuestos y predial" to listOf("predial", "impuesto", "sat", "tenencia"),
        "sueldo" to listOf("sueldo", "salario", "quincena", "nomina"),
        "aguinaldo" to listOf("aguinaldo"),
        "ptu" to listOf("ptu", "utilidades", "reparto de utilidades"),
        "ventas y trabajos extra" to listOf("venta", "trabajo extra", "freelance", "proyecto"),
        "reembolsos" to listOf("reembolso", "devolucion"),
    )
}

/** Minúsculas y sin acentos ("Crédito" → "credito"); la ñ se queda. Sirve en commonMain sin java.text. */
public fun normalizarVoz(texto: String): String = buildString(texto.length) {
    texto.lowercase().forEach { c ->
        append(
            when (c) {
                'á', 'à', 'ä' -> 'a'
                'é', 'è', 'ë' -> 'e'
                'í', 'ì', 'ï' -> 'i'
                'ó', 'ò', 'ö' -> 'o'
                'ú', 'ù', 'ü' -> 'u'
                else -> c
            },
        )
    }
}.trim()
