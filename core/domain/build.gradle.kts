import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin module: the domain must not depend on Android, so it stays testable on the JVM
// and cannot leak framework types into business rules.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    // Exposed as api: repository contracts return Flow.
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
