// Guardia de documentación (docs/README.md). `:app` la aplica con
//     apply(from = rootProject.file("gradle/guardia-docs.gradle.kts"))
// y queda registrada la tarea `verificarDocs`, que corre con `check`.
//
// Qué vigila en los .md del repositorio:
// - Enlaces relativos rotos: el archivo debe existir y, si el enlace lleva `#ancla`, el
//   encabezado también (con el mismo slug que genera GitHub).
// - Decisiones: cada D-xxx citada existe en docs/decisiones.md, y "D-001 a D-0NN" nombra la última.
// - "esquema vN" coincide con la versión de FinanzasDatabase.
// - Cada módulo de settings.gradle.kts tiene su README.md.
//
// Es un análisis por texto, sin dependencias: suficiente para que la documentación no se
// quede atrás del código sin que nadie lo note.

abstract class VerificarDocsTask : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val documentos: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val baseDeDatos: RegularFileProperty

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val settings: RegularFileProperty

    @get:Input
    abstract val raiz: Property<String>

    @get:OutputFile
    abstract val reporte: RegularFileProperty

    private val enlaceMd = Regex("""!?\[[^\]]*]\(([^)\s]+)(?:\s+"[^"]*")?\)""")
    private val enlaceHtml = Regex("""(?:src|href|srcset)="([^"]+)"""")
    private val codigoEnLinea = Regex("`[^`]*`")

    @TaskAction
    fun verificar() {
        val raizDir = File(raiz.get())
        val archivos = documentos.files.filter { it.isFile }.sortedBy { it.path }
        val problemas = mutableListOf<String>()
        val anclasPorArchivo = HashMap<File, Set<String>>()
        fun anclas(f: File) = anclasPorArchivo.getOrPut(f.canonicalFile) { anclasDe(f) }

        val decisiones = File(raizDir, "docs/decisiones.md")
        val adrs = Regex("""^## D-(\d{3})""", RegexOption.MULTILINE)
            .findAll(decisiones.readText()).map { it.groupValues[1].toInt() }.toSet()
        val ultima = adrs.maxOrNull() ?: 0
        val version = Regex("""version\s*=\s*(\d+)""").find(baseDeDatos.get().asFile.readText())
            ?.groupValues?.get(1)?.toInt()

        for (archivo in archivos) {
            val nombre = archivo.relativeTo(raizDir).path
            sinCodigo(archivo).forEach { (n, linea) ->
                val donde = "$nombre:$n"
                val texto = linea.replace(codigoEnLinea, "")
                (enlaceMd.findAll(texto) + enlaceHtml.findAll(texto)).forEach { m ->
                    revisarEnlace(m.groupValues[1].substringBefore(' '), archivo, ::anclas)
                        ?.let { problemas += "$donde: $it" }
                }
                Regex("""D-(\d{3})""").findAll(linea).forEach {
                    if (it.groupValues[1].toInt() !in adrs) problemas += "$donde: ${it.value} no existe en docs/decisiones.md"
                }
                Regex("""D-001 a D-(\d{3})""").findAll(linea).forEach {
                    if (it.groupValues[1].toInt() != ultima) {
                        problemas += "$donde: dice ${it.value}, pero la última es D-%03d".format(ultima)
                    }
                }
                Regex("""esquema v(\d+)""", RegexOption.IGNORE_CASE).findAll(linea).forEach {
                    if (it.groupValues[1].toInt() != version) {
                        problemas += "$donde: dice ${it.value}, pero FinanzasDatabase va en la versión $version"
                    }
                }
            }
        }

        Regex("""include\(":([^"]+)"\)""").findAll(settings.get().asFile.readText()).forEach {
            val dir = it.groupValues[1].replace(':', '/')
            if (!File(raizDir, "$dir/README.md").isFile) problemas += "El módulo :${it.groupValues[1]} no tiene $dir/README.md"
        }

        reporte.get().asFile.writeText(
            "Documentos revisados: ${archivos.size}\n" + problemas.joinToString("\n", postfix = "\n"),
        )
        if (problemas.isNotEmpty()) {
            throw GradleException("La documentación no cuadra con el repositorio:\n  " + problemas.joinToString("\n  "))
        }
    }

    /** Devuelve el problema del enlace o null si está bien. Los externos no se revisan. */
    private fun revisarEnlace(destino: String, origen: File, anclas: (File) -> Set<String>): String? {
        if (Regex("^[a-z]+:").containsMatchIn(destino)) return null
        val ruta = destino.substringBefore('#')
        val ancla = destino.substringAfter('#', "").let { java.net.URLDecoder.decode(it, "UTF-8") }
        val archivo = if (ruta.isEmpty()) origen else File(origen.parentFile, java.net.URLDecoder.decode(ruta, "UTF-8"))
        if (!archivo.exists()) return "enlace roto a $destino"
        if (ancla.isNotEmpty() && archivo.isFile && archivo.name.endsWith(".md") && ancla !in anclas(archivo)) {
            return "el ancla #$ancla no existe en ${archivo.name}"
        }
        return null
    }

    /** Renglones fuera de los bloques ``` con su número, para no leer comentarios de bash como encabezados. */
    private fun sinCodigo(archivo: File): List<Pair<Int, String>> {
        var enBloque = false
        return archivo.readLines().mapIndexedNotNull { i, linea ->
            if (linea.trimStart().startsWith("```")) {
                enBloque = !enBloque
                null
            } else if (enBloque) null else (i + 1) to linea
        }
    }

    /** Slugs de los encabezados como los genera GitHub, con -1, -2… para los repetidos. */
    private fun anclasDe(archivo: File): Set<String> {
        val vistos = HashMap<String, Int>()
        return sinCodigo(archivo).mapNotNull { (_, linea) ->
            Regex("""^#{1,6}\s+(.*)$""").find(linea)?.groupValues?.get(1)
        }.map { titulo ->
            val base = titulo
                .replace(Regex("""\[([^\]]*)]\([^)]*\)"""), "$1")
                .lowercase()
                .replace(Regex("""[^\p{L}\p{N}\p{M} _-]"""), "")
                .replace(' ', '-')
            val n = vistos.merge(base, 1, Int::plus)!! - 1
            if (n == 0) base else "$base-$n"
        }.toSet()
    }
}

val tareaGuardiaDocs = tasks.register<VerificarDocsTask>("verificarDocs") {
    group = "verification"
    description = "Falla si un enlace de la documentación está roto o si los docs no cuadran con el código."
    val raizRepo = rootProject.layout.projectDirectory
    documentos.from(
        rootProject.fileTree(raizRepo) {
            include("*.md", "docs/**/*.md", ".github/**/*.md", "app/README.md", "core/*/README.md", "feature/*/README.md", "herramientas/*/README.md")
            // Notas locales que no están en git (ver .git/info/exclude).
            exclude("PENDIENTES.md", "docs/Ideas-visuales/**", "**/build/**", ".gradle/**", ".git/**", ".claude/**", "negocio/**")
        },
    )
    baseDeDatos.set(raizRepo.file("core/data/src/main/kotlin/io/github/joako601/finanzas/core/data/FinanzasDatabase.kt"))
    settings.set(raizRepo.file("settings.gradle.kts"))
    raiz.set(raizRepo.asFile.absolutePath)
    reporte.set(layout.buildDirectory.file("reportes/docs/verificarDocs.txt"))
}

tasks.named("check") { dependsOn(tareaGuardiaDocs) }
