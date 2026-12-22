package io.github.joako601.finanzas

/**
 * Nombres de los archivos de SharedPreferences, en un solo lugar: cada clase que guarda
 * algo usa su constante y "Borrar datos" deriva su lista de aquí en vez de copiarla.
 */
internal object ArchivosPreferencias {
    /** Modo discreto, pantalla segura, bloqueo y las marcas de la bienvenida y de usar sin cuenta. */
    const val PRIVACIDAD = "privacidad"

    /** Última cuenta usada en la captura. */
    const val CAPTURA = "captura"

    /** Permiso y ajustes de avisos, y lo elegido para fechas que caen en día inhábil. */
    const val AVISOS = "finanzas_avisos"

    /** Tema claro u oscuro. */
    const val APARIENCIA = "apariencia"

    /** Qué apps de banco se leen y a qué cuenta va cada una. */
    const val LECTURA_BANCOS = "lectura_bancos"

    /** Palabras propias de cada categoría para el dictado. */
    const val DICTADO = "dictado"

    /** Fecha del último respaldo. */
    const val RESPALDO = "respaldo"

    /**
     * Lo que limpia "Borrar datos". La lectura de bancos se borra porque guarda ids de cuentas
     * que dejan de existir. Se conservan el tema y la fecha del último respaldo: el archivo
     * sigue existiendo y es justo lo que sirve para recuperar lo borrado.
     */
    val AL_BORRAR: List<String> = listOf(PRIVACIDAD, CAPTURA, AVISOS, LECTURA_BANCOS, DICTADO)
}
