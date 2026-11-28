import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Pure Kotlin module with no Android dependency. A JVM module has no minSdk, so lint cannot check API levels
// here: compiling against the Java 8 API keeps newer JDK methods, missing on older Android, out of reach.
plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.android.lint)
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_1_8
        freeCompilerArgs.add("-Xjdk-release=1.8")
    }
}

dependencies {
    api(project(":core"))
    testImplementation(libs.junit)
}
