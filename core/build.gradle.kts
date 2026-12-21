import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

// Logique musicale commune (sans interface) : compilée en Wasm pour l'appli,
// et pour la JVM afin de lancer les tests rapidement.
kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }
    jvm()

    sourceSets {
        jvmTest.dependencies {
            implementation(libs.junit)
        }
    }
}
