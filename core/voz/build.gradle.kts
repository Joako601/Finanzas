plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

/**
 * Dictado procesado solo en el teléfono. Lo usan la hoja de registro (las dos distribuciones)
 * y la búsqueda del Catálogo (nube). Sin red ni librerías nuevas: solo SpeechRecognizer del sistema.
 */
android {
    namespace = "io.github.joako601.finanzas.core.voz"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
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
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
}

apply(from = rootProject.file("gradle/guardia-dependencias.gradle.kts"))

apply(from = rootProject.file("gradle/guardia-codigo.gradle.kts"))
