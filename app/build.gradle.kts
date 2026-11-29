import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.dataveda.crashguard"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dataveda.crashguard"
        minSdk = 26
        targetSdk = 35
        versionCode = 12
        versionName = "1.11.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            // Signing secrets are NOT stored in git. Put them in the project's local.properties
            // (git-ignored) or in environment variables:
            //   RAKSHA_STORE_PASSWORD=...   RAKSHA_KEY_ALIAS=rakshakavach   RAKSHA_KEY_PASSWORD=...
            val ksFile = file("rakshakavach-release.jks")
            val localProps = Properties().apply {
                val f = rootProject.file("local.properties")
                if (f.exists()) f.inputStream().use { load(it) }
            }
            fun secret(name: String): String? = System.getenv(name) ?: localProps.getProperty(name)
            val storePass = secret("RAKSHA_STORE_PASSWORD")
            val keyPass = secret("RAKSHA_KEY_PASSWORD") ?: storePass
            if (ksFile.exists() && storePass != null) {
                storeFile = ksFile
                storePassword = storePass
                keyAlias = secret("RAKSHA_KEY_ALIAS") ?: "rakshakavach"
                keyPassword = keyPass
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            val relSign = signingConfigs.findByName("release")
            if (relSign?.storeFile?.exists() == true) {
                signingConfig = relSign
            }
        }
        release {
            isMinifyEnabled = false
            val relSign = signingConfigs.findByName("release")
            if (relSign?.storeFile?.exists() == true) {
                signingConfig = relSign
            }
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    implementation(libs.play.services.location)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
