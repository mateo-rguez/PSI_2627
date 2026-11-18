// Módulo :core — Kotlin/JVM puro. Aquí vive TODA la lógica del juego y de los agentes.
// No depende de Android, así que se puede testear y simular desde el PC:
//   ./gradlew :core:test
//   ./gradlew :core:run --args="1000"
plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}


java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
}

application {
    mainClass.set("com.psi.stairsteps.core.sim.SimulatorKt")
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(kotlin("test"))
}
