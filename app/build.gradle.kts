import com.android.build.api.artifact.SingleArtifact
import javax.xml.parsers.DocumentBuilderFactory

plugins {
    alias(libs.plugins.android.application)
    // Compilador de Compose (va con la versión de Kotlin).
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.joako601.finanzas"

    lint {
        // Un string, ícono o color sin uso hace fallar `check`. checkDependencies revisa
        // también los de :feature:nube, :core:ui y :core:voz desde aquí.
        error += "UnusedResources"
        checkDependencies = true
    }
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        // Conserva el paquete de la antigua distribución nube para que la app instalada se
        // actualice sin perder su base (D-026).
        applicationId = "io.github.joako601.finanzas.nube"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 12
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Las pruebas instrumentadas instalan la app y al terminar la DESINSTALAN. Con este tipo
    // aparte corren sobre "io.github.joako601.finanzas.nube.pruebas" y nunca tocan la app debug
    // que el autor usa con sus datos.
    testBuildType = "pruebas"

    buildTypes {
        debug {
            // Permite tener instaladas la versión de desarrollo y la de release a la vez.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        create("pruebas") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".pruebas"
            versionNameSuffix = "-pruebas"
            // core:data no tiene tipo "pruebas": usa su variante debug.
            matchingFallbacks += "debug"
        }
        release {
            // R8: elimina código no usado y ofusca. Las librerías traen sus propias reglas.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    // Botones y animaciones que comparte con :feature:nube.
    implementation(project(":core:ui"))
    // Dictado en el teléfono: registrar un gasto hablando, sin red.
    implementation(project(":core:voz"))
    // Cuenta, catálogo, Mercado y asistente.
    implementation(project(":feature:nube"))

    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.lottie.compose)
    // Desbloqueo con huella o PIN en una hoja del sistema encima del splash (BiometricPrompt).
    implementation(libs.androidx.biometric)
    // Escanear tickets, recibos y estados de cuenta en el teléfono (D-029).
    implementation(libs.mlkit.document.scanner)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.mlkit.barcode.scanning)

    // Pruebas de la interfaz en el teléfono (accesibilidad). ui-test-manifest declara la
    // Activity vacía donde corre la prueba; solo va en el APK de pruebas, nunca en debug ni release.
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    // Solo para comprobar que "Borrar datos" vacía la caché de imágenes.
    androidTestImplementation(libs.coil.compose)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.core)
    "pruebasImplementation"(libs.androidx.compose.ui.test.manifest)

    // Pruebas en la JVM (sin teléfono) de la lógica de la interfaz.
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

/**
 * Guardia de permisos: lee el manifiesto FUSIONADO (el nuestro más el de cada librería)
 * y falla si aparece un permiso fuera de la lista permitida. Así, si una dependencia
 * agrega INTERNET, el build lo dice en lugar de enterarnos en la auditoría.
 *
 * Es una guardia, no la prueba final: el oráculo es el volcado de permisos del APK de
 * release con aapt2 (ver docs/verificacion.md).
 */
abstract class VerificarPermisosTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val manifiesto: RegularFileProperty

    @get:Input
    abstract val permitidos: ListProperty<String>

    @get:OutputFile
    abstract val reporte: RegularFileProperty

    @TaskAction
    fun verificar() {
        val documento = DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(manifiesto.get().asFile)
        val androidNs = "http://schemas.android.com/apk/res/android"
        val encontrados = listOf("uses-permission", "uses-permission-sdk-23").flatMap { etiqueta ->
            val nodos = documento.getElementsByTagName(etiqueta)
            (0 until nodos.length).map { (nodos.item(it) as org.w3c.dom.Element).getAttributeNS(androidNs, "name") }
        }.sorted()

        reporte.get().asFile.writeText(encontrados.joinToString(separator = "\n", postfix = "\n"))

        val noAutorizados = encontrados - permitidos.get().toSet()
        if (noAutorizados.isNotEmpty()) {
            throw GradleException(
                "Permisos no autorizados en el manifiesto fusionado: $noAutorizados. " +
                    "Revisa qué dependencia los agrega con el reporte de fusión " +
                    "(build/outputs/logs/manifest-merger-*-report.txt).",
            )
        }
    }
}

androidComponents {
    onVariants { variant ->
        val nombre = variant.name.replaceFirstChar { it.uppercase() }
        val tarea = tasks.register<VerificarPermisosTask>("verificarPermisos$nombre") {
            group = "verification"
            description = "Falla si el manifiesto fusionado de $nombre pide permisos no autorizados."
            manifiesto.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            // androidx.core declara un permiso propio con nivel "signature" para que solo
            // nuestra app pueda enviar broadcasts a sus receptores no exportados. No da
            // acceso a nada del sistema.
            // Los otros dos son los de los recordatorios (D-015): mostrar avisos y
            // reprogramarlos al reiniciar el teléfono.
            // INTERNET para Firebase, el backend y Mercado (D-026), y ACCESS_NETWORK_STATE,
            // que firebase-auth declara para saber si hay conexión antes de intentar.
            // RECORD_AUDIO: registrar hablando y buscar en el Catálogo. Se pide al tocar el
            // micrófono y el audio se procesa en el teléfono (createOnDeviceSpeechRecognizer).
            // USE_BIOMETRIC y USE_FINGERPRINT (androidx.biometric): el bloqueo de la app con huella;
            // son permisos normales y no dan acceso a la huella misma, solo a pedir la hoja del sistema.
            permitidos.set(
                variant.applicationId.map {
                    listOf(
                        "$it.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
                        "android.permission.POST_NOTIFICATIONS",
                        "android.permission.RECEIVE_BOOT_COMPLETED",
                        "android.permission.RECORD_AUDIO",
                        "android.permission.INTERNET",
                        "android.permission.ACCESS_NETWORK_STATE",
                        "android.permission.USE_BIOMETRIC",
                        "android.permission.USE_FINGERPRINT",
                    )
                },
            )
            reporte.set(layout.buildDirectory.file("reportes/permisos/${variant.name}.txt"))
        }
        tasks.named("check") { dependsOn(tarea) }
    }
}

apply(from = rootProject.file("gradle/guardia-codigo.gradle.kts"))

// Enlaces y números de la documentación contra el código (docs/README.md). Vive en :app
// porque es el único módulo que ve todo el repositorio en su `check`.
apply(from = rootProject.file("gradle/guardia-docs.gradle.kts"))
