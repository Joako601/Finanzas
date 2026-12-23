plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

/** Botones, animaciones y movimiento de Kren que comparten :app y :feature:nube. Sin red ni datos. */
android {
    namespace = "io.github.joako601.finanzas.core.ui"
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
    implementation(libs.lottie.compose)
    // Alinea activity y lifecycle con :app; si no, Lottie resuelve versiones viejas que nadie más usa.
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
}

apply(from = rootProject.file("gradle/guardia-dependencias.gradle.kts"))

apply(from = rootProject.file("gradle/guardia-codigo.gradle.kts"))
