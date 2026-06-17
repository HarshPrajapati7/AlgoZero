import org.gradle.api.Project

fun Project.stringPropertyOrEmpty(name: String): String = (findProperty(name) as String?)?.trim().orEmpty()

fun Project.longPropertyOrDefault(name: String, default: Long): Long =
    (findProperty(name) as String?)?.trim()?.toLongOrNull() ?: default

fun Project.booleanPropertyOrDefault(name: String, default: Boolean): Boolean =
    (findProperty(name) as String?)?.trim()?.toBooleanStrictOrNull() ?: default

fun buildConfigString(value: String): String {
    val escaped = value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
    return "\"$escaped\""
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.cryptoupi"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cryptoupi"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField(
            "boolean",
            "LIVE_MODE_ENABLED",
            project.booleanPropertyOrDefault("CRYPTOUPI_LIVE_MODE_ENABLED", false).toString(),
        )
        buildConfigField(
            "String",
            "ALGOD_URL",
            buildConfigString(project.stringPropertyOrEmpty("CRYPTOUPI_ALGOD_URL")),
        )
        buildConfigField(
            "String",
            "ALGOD_TOKEN",
            buildConfigString(project.stringPropertyOrEmpty("CRYPTOUPI_ALGOD_TOKEN")),
        )
        buildConfigField(
            "String",
            "ALGOD_TOKEN_HEADER",
            buildConfigString(
                project.stringPropertyOrEmpty("CRYPTOUPI_ALGOD_TOKEN_HEADER")
                    .ifBlank { "X-Algo-API-Token" },
            ),
        )
        buildConfigField(
            "long",
            "ESCROW_APP_ID",
            "${project.longPropertyOrDefault("CRYPTOUPI_ESCROW_APP_ID", 0L)}L",
        )
        buildConfigField(
            "String",
            "SETTLEMENT_MNEMONIC",
            buildConfigString(project.stringPropertyOrEmpty("CRYPTOUPI_SETTLEMENT_MNEMONIC")),
        )
        buildConfigField(
            "String",
            "PAYER_MNEMONIC",
            buildConfigString(project.stringPropertyOrEmpty("CRYPTOUPI_PAYER_MNEMONIC")),
        )
        buildConfigField(
            "String",
            "OWNER_PUBLIC_KEY_HEX",
            buildConfigString(project.stringPropertyOrEmpty("CRYPTOUPI_OWNER_PUBLIC_KEY_HEX")),
        )
        buildConfigField(
            "String",
            "GENESIS_HASH_B64",
            buildConfigString(project.stringPropertyOrEmpty("CRYPTOUPI_GENESIS_HASH_B64")),
        )
        buildConfigField(
            "String",
            "DEFAULT_PAYEE_ADDRESS",
            buildConfigString(project.stringPropertyOrEmpty("CRYPTOUPI_DEFAULT_PAYEE_ADDRESS")),
        )
        buildConfigField(
            "String",
            "DEFAULT_PAYMENT_ALGO",
            buildConfigString(
                project.stringPropertyOrEmpty("CRYPTOUPI_DEFAULT_PAYMENT_ALGO")
                    .ifBlank { "0.001" },
            ),
        )
        buildConfigField(
            "long",
            "STARTING_NONCE",
            "${project.longPropertyOrDefault("CRYPTOUPI_STARTING_NONCE", 1L)}L",
        )
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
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
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.02")

    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.runtime:runtime-saveable")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.algorand:algosdk:2.10.1")
    implementation("org.bouncycastle:bcprov-jdk15to18:1.78")

    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")
}
