// Guardia de código (docs/reglas-de-codigo.md). Cada módulo la aplica con
//     apply(from = rootProject.file("gradle/guardia-codigo.gradle.kts"))
// y queda registrada la tarea `verificarCodigo`, que corre con `check`.
//
// Qué vigila en el código de producción (no en las pruebas):
// - Imports sin uso: el compilador de Kotlin no avisa de ellos.
// - Clases que crecen hasta ser "god classes": líneas del cuerpo y funciones públicas.
// - Funciones y archivos demasiado largos.
// - Paquetes de `ui/` que se importan en círculo: así ninguno puede salir a su propio módulo.
//
// Los límites son un trinquete: el máximo que hoy tiene el código, para que nada crezca
// más. Al partir una clase o función grande, se bajan; nunca se suben sin una decisión
// escrita en docs/decisiones.md.
//
// Es un análisis por texto (llaves y regex), no un parser: suficiente para medir tamaño.
// Ignora comentarios y cadenas al contar llaves para no confundirse con "{" dentro de ellas.

/** Límites actuales. Ver docs/reglas-de-codigo.md antes de cambiarlos. */
object LimitesCodigo {
    const val LINEAS_CLASE = 373
    const val FUNCIONES_PUBLICAS_CLASE = 20
    const val LINEAS_FUNCION = 273
    const val LINEAS_ARCHIVO = 1074
}

/** Nombres que Kotlin usa sin escribirlos (delegados y operadores): su import no se ve en el texto. */
val usosImplicitos = setOf(
    "getValue", "setValue", "provideDelegate", "plus", "minus", "times", "div", "rem", "compareTo",
    "invoke", "iterator", "next", "hasNext", "component1", "component2", "get", "set", "contains",
    "rangeTo", "unaryMinus", "not", "plusAssign", "minusAssign", "inc", "dec",
)

abstract class VerificarCodigoTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val fuentes: ConfigurableFileCollection

    @get:Input
    abstract val raiz: Property<String>

    @get:Input
    abstract val implicitos: SetProperty<String>

    @get:OutputFile
    abstract val reporte: RegularFileProperty

    @TaskAction
    fun verificar() {
        val faltas = mutableListOf<String>()
        val importa = mutableMapOf<String, MutableSet<String>>()
        fuentes.asFileTree.matching { include("**/*.kt") }.files.sortedBy { it.path }.forEach { archivo ->
            val ruta = archivo.path.removePrefix(raiz.get() + "/")
            val texto = archivo.readText()
            val codigo = sinComentariosNiCadenas(texto, conservarCadenas = false)
            faltas += importsSinUso(ruta, texto, sinComentariosNiCadenas(texto, conservarCadenas = true))
            Regex("""^package ([\w.]+\.ui)\.(\w+)""", RegexOption.MULTILINE).find(texto)?.let { p ->
                val (ui, propio) = p.destructured
                Regex("""^import ${Regex.escape(ui)}\.([a-z]\w*)\.""", RegexOption.MULTILINE).findAll(texto)
                    .map { it.groupValues[1] }.filter { it != propio }
                    .toCollection(importa.getOrPut(propio) { mutableSetOf() })
            }
            val lineas = texto.count { it == '\n' }
            if (lineas > LimitesCodigo.LINEAS_ARCHIVO) faltas += "$ruta: $lineas líneas (máximo ${LimitesCodigo.LINEAS_ARCHIVO})"
            faltas += clasesGrandes(ruta, codigo)
            faltas += funcionesLargas(ruta, codigo)
        }
        faltas += circulos(importa)
        val salida = reporte.get().asFile
        salida.parentFile.mkdirs()
        salida.writeText(faltas.joinToString("\n"))
        if (faltas.isNotEmpty()) {
            throw GradleException(
                "Guardia de código (docs/reglas-de-codigo.md):\n" + faltas.joinToString("\n") { "  - $it" },
            )
        }
    }

    /** Los paquetes que llegan de vuelta a sí mismos siguiendo sus imports. */
    private fun circulos(importa: Map<String, Set<String>>): List<String> {
        fun alcanza(desde: String): Set<String> {
            val vistos = mutableSetOf<String>()
            val pendientes = ArrayDeque(importa[desde].orEmpty())
            while (pendientes.isNotEmpty()) {
                val actual = pendientes.removeFirst()
                if (vistos.add(actual)) pendientes += importa[actual].orEmpty()
            }
            return vistos
        }
        val enCirculo = importa.keys.filter { it in alcanza(it) }.sorted()
        return if (enCirculo.isEmpty()) emptyList() else listOf("ui/: paquetes que se importan en círculo: ${enCirculo.joinToString()}")
    }

    private fun importsSinUso(ruta: String, texto: String, codigo: String): List<String> {
        val cuerpo = codigo.lines().filterNot { it.startsWith("import ") || it.startsWith("package ") }.joinToString("\n")
        return Regex("""^import ([\w.]+)(?: as (\w+))?\s*$""", RegexOption.MULTILINE).findAll(texto).mapNotNull { m ->
            val nombre = m.groupValues[2].ifEmpty { m.groupValues[1].substringAfterLast('.') }
            // Un enlace KDoc ([Nombre] o [Nombre.algo]) también usa el import.
            val usado = nombre in implicitos.get() ||
                Regex("""(?<![\w])${Regex.escape(nombre)}(?![\w])""").containsMatchIn(cuerpo) ||
                Regex("""\[${Regex.escape(nombre)}[\].]""").containsMatchIn(texto)
            if (usado) null else "$ruta: import sin uso ${m.groupValues[1]}"
        }.toList()
    }

    private fun clasesGrandes(ruta: String, codigo: String): List<String> =
        Regex("""^(?:\w+ )*(?:class|object) (\w+)""", RegexOption.MULTILINE).findAll(codigo).mapNotNull { m ->
            val cuerpo = cuerpoDesde(codigo, m.range.last + 1, saltarParentesis = true) ?: return@mapNotNull null
            val lineas = cuerpo.count { it == '\n' }
            val publicas = Regex("""^    (?:override |suspend |public |open |operator |inline )*fun """, RegexOption.MULTILINE)
                .findAll(cuerpo).count()
            when {
                lineas > LimitesCodigo.LINEAS_CLASE ->
                    "$ruta: la clase ${m.groupValues[1]} tiene $lineas líneas (máximo ${LimitesCodigo.LINEAS_CLASE})"
                publicas > LimitesCodigo.FUNCIONES_PUBLICAS_CLASE ->
                    "$ruta: la clase ${m.groupValues[1]} tiene $publicas funciones públicas (máximo ${LimitesCodigo.FUNCIONES_PUBLICAS_CLASE})"
                else -> null
            }
        }.toList()

    private fun funcionesLargas(ruta: String, codigo: String): List<String> =
        Regex("""^\s*(?:\w+ )*fun (?:<[^>]+> )?([\w.]+)\(""", RegexOption.MULTILINE).findAll(codigo).mapNotNull { m ->
            val cuerpo = cuerpoDesde(codigo, m.range.last, saltarParentesis = true) ?: return@mapNotNull null
            val lineas = cuerpo.count { it == '\n' }
            if (lineas > LimitesCodigo.LINEAS_FUNCION) {
                "$ruta: la función ${m.groupValues[1]} tiene $lineas líneas (máximo ${LimitesCodigo.LINEAS_FUNCION})"
            } else {
                null
            }
        }.toList()

    /**
     * El bloque `{ ... }` que sigue a [desde], saltando antes la lista de parámetros si la hay.
     * Devuelve null si lo que sigue no es un bloque (función de expresión, clase sin cuerpo).
     */
    private fun cuerpoDesde(codigo: String, desde: Int, saltarParentesis: Boolean): String? {
        var i = desde
        if (saltarParentesis) {
            while (i < codigo.length && codigo[i].isWhitespace()) i++
            if (i < codigo.length && codigo[i] == '<') i = cierre(codigo, i, '<', '>') ?: return null
            while (i < codigo.length && codigo[i].isWhitespace()) i++
            if (i < codigo.length && codigo[i] == '(') i = cierre(codigo, i, '(', ')') ?: return null
        }
        // Entre la firma y la llave solo puede haber tipo de retorno, herencia o `where`; un `=` o
        // una línea en blanco significan que no hay bloque.
        val llave = codigo.indexOf('{', i)
        if (llave < 0) return null
        val entre = codigo.substring(i, llave)
        if ('=' in entre || "\n\n" in entre || Regex("""\n\s*(?:fun|val|var|class|object|@)\b""").containsMatchIn(entre)) return null
        val fin = cierre(codigo, llave, '{', '}') ?: return null
        return codigo.substring(llave, fin)
    }

    private fun cierre(codigo: String, inicio: Int, abre: Char, cierra: Char): Int? {
        var nivel = 0
        for (j in inicio until codigo.length) {
            if (codigo[j] == abre) nivel++
            if (codigo[j] == cierra) nivel--
            if (nivel == 0) return j + 1
        }
        return null
    }

    /**
     * Cambia por espacios el contenido de los comentarios y, si no [conservarCadenas], también el
     * de cadenas y caracteres; conserva los saltos de línea para que las cuentas de líneas no cambien.
     */
    private fun sinComentariosNiCadenas(texto: String, conservarCadenas: Boolean): String {
        val salida = StringBuilder(texto.length)
        var i = 0
        fun copiarBlanco(hasta: Int) {
            while (i < hasta && i < texto.length) {
                salida.append(if (texto[i] == '\n') '\n' else ' ')
                i++
            }
        }
        while (i < texto.length) {
            when {
                texto.startsWith("//", i) -> copiarBlanco(texto.indexOf('\n', i).let { if (it < 0) texto.length else it })
                texto.startsWith("/*", i) -> copiarBlanco(texto.indexOf("*/", i + 2).let { if (it < 0) texto.length else it + 2 })
                conservarCadenas && (texto[i] == '"' || texto[i] == '\'') -> {
                    // Copiar la cadena entera, para que un "//" dentro de ella no parezca comentario.
                    val delim = if (texto.startsWith("\"\"\"", i)) "\"\"\"" else texto[i].toString()
                    var fin = i + delim.length
                    while (fin < texto.length && !texto.startsWith(delim, fin)) fin += if (delim.length == 1 && texto[fin] == '\\') 2 else 1
                    fin = minOf(texto.length, fin + delim.length)
                    salida.append(texto, i, fin); i = fin
                }
                texto.startsWith("\"\"\"", i) -> {
                    salida.append("\"\"\""); i += 3
                    copiarBlanco(texto.indexOf("\"\"\"", i).let { if (it < 0) texto.length else it })
                    salida.append("\"\"\""); i += 3
                }
                texto[i] == '"' -> {
                    salida.append('"'); i++
                    var fin = i
                    while (fin < texto.length && texto[fin] != '"' && texto[fin] != '\n') fin += if (texto[fin] == '\\') 2 else 1
                    copiarBlanco(fin)
                    if (i < texto.length && texto[i] == '"') { salida.append('"'); i++ }
                }
                texto[i] == '\'' && i + 2 < texto.length && (texto[i + 2] == '\'' || texto[i + 1] == '\\') -> {
                    val fin = texto.indexOf('\'', i + 2) + 1
                    copiarBlanco(fin)
                }
                else -> { salida.append(texto[i]); i++ }
            }
        }
        return salida.toString()
    }
}

val tareaGuardiaCodigo = tasks.register<VerificarCodigoTask>("verificarCodigo") {
    group = "verification"
    description = "Imports sin uso y tamaño de clases, funciones y archivos (docs/reglas-de-codigo.md)."
    fuentes.from(fileTree("src") { include("main/**/*.kt", "commonMain/**/*.kt", "jvmMain/**/*.kt", "androidMain/**/*.kt") })
    raiz.set(rootDir.path)
    implicitos.set(usosImplicitos)
    reporte.set(layout.buildDirectory.file("reportes/codigo/verificarCodigo.txt"))
}

tasks.named("check") { dependsOn(tareaGuardiaCodigo) }
