import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin so the protocol is unit-testable on the JVM. HTTP transport is abstracted behind
// HttpTransport; the Android app provides the concrete implementation and the cleartext policy.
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
    implementation(project(":core:domain"))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
