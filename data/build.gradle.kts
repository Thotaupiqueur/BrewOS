plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "dev.thotaupiqueur.brewos.data"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 26
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    api(project(":domain"))
    testImplementation(libs.junit)
}
