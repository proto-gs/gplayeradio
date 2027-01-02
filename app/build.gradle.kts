import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        FileInputStream(localPropertiesFile).use { load(it) }
    }
}


android {
    namespace = "sound.gplayeraudio"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    signingConfigs {
        create("release") {
            storeFile = file("gaudio-key.jks")
            storePassword = localProperties.getProperty("RELEASE_STORE_PASSWORD")
            keyAlias = localProperties.getProperty("RELEASE_KEY_ALIAS")
            keyPassword = localProperties.getProperty("RELEASE_KEY_PASSWORD")
        }
    }

    defaultConfig {
        applicationId = "sound.gplayeraudio"
        minSdk = 24
        //noinspection OldTargetApi
        targetSdk = 37
        versionCode = 5
        versionName = "2.6"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val supportUrl = localProperties.getProperty("SUPPORT_URL") ?: ""
        buildConfigField("String", "SUPPORT_URL", "\"$supportUrl\"")


        val privacyRu = localProperties.getProperty("PRIVACY_POLICY_URL_RU") ?: ""
        val privacyEn = localProperties.getProperty("PRIVACY_POLICY_URL_EN") ?: ""
        buildConfigField("String", "PRIVACY_POLICY_URL_RU", "\"$privacyRu\"")
        buildConfigField("String", "PRIVACY_POLICY_URL_EN", "\"$privacyEn\"")

        buildConfigField(
            "String",
            "POLL_SCRIPT_URL",
            "\"${localProperties.getProperty("POLL_SCRIPT_URL") ?: ""}\""
        )

        buildConfigField(
            "String",
            "SUPPORT_OZON_URL",
            "\"${localProperties.getProperty("SUPPORT_OZON_URL", "")}\""
        )

        buildConfigField(
            "String",
            "SUPPORT_EMAIL",
            "\"${localProperties.getProperty("SUPPORT_EMAIL", "")}\""
        )

        val sourceCodeUrl = localProperties.getProperty("SOURCE_CODE_URL") ?: ""
        buildConfigField("String", "SOURCE_CODE_URL", "\"$sourceCodeUrl\"")

        val supportCloudTipsUrl = localProperties.getProperty("SUPPORT_CLOUDTIPS_URL") ?: ""
        val supportYooKassaUrl = localProperties.getProperty("SUPPORT_YOOKASSA_URL") ?: ""
        buildConfigField("String", "SUPPORT_CLOUDTIPS_URL", "\"$supportCloudTipsUrl\"")
        buildConfigField("String", "SUPPORT_YOOKASSA_URL", "\"$supportYooKassaUrl\"")

        val walletUsdtBep20 = localProperties.getProperty("WALLET_USDT_BEP20") ?: ""
        val walletLtc = localProperties.getProperty("WALLET_LTC") ?: ""
        val walletSol = localProperties.getProperty("WALLET_SOL") ?: ""
        buildConfigField("String", "WALLET_USDT_BEP20", "\"$walletUsdtBep20\"")
        buildConfigField("String", "WALLET_LTC", "\"$walletLtc\"")
        buildConfigField("String", "WALLET_SOL", "\"$walletSol\"")
        val walletTon = localProperties.getProperty("WALLET_TON") ?: ""
        buildConfigField("String", "WALLET_TON", "\"$walletTon\"")
        val walletUsdtTrc20 = localProperties.getProperty("WALLET_USDT_TRC20") ?: ""
        buildConfigField("String", "WALLET_USDT_TRC20", "\"$walletUsdtTrc20\"")


    }


    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }



    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

}
kotlin {
    compilerOptions {
        freeCompilerArgs.add("-XXLanguage:+PropertyParamAnnotationDefaultTargetMode")
    }
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        variant.outputs.forEach { output ->
            val vName = output.versionName.getOrElse("1.0")
            @Suppress("UnstableApiUsage")
            output.outputFileName.set("gplayeraudio-$vName.apk")
        }
    }
}
tasks.configureEach {
    if (name == "bundleRelease") {
        val vName = android.defaultConfig.versionName ?: "1.0"
        val bundleDirProvider = layout.buildDirectory.dir("outputs/bundle/release")
        doLast {
            val bundleDir = bundleDirProvider.get().asFile
            val originalAab = File(bundleDir, "app-release.aab")
            val renamedAab = File(bundleDir, "gplayeraudio-$vName.aab")
            if (originalAab.exists()) {
                originalAab.copyTo(renamedAab, overwrite = true)
                originalAab.delete()
            }
        }
    }
}


dependencies {
    val ktorVersion = "3.0.3"
    implementation("io.ktor:ktor-client-core:$ktorVersion")
    implementation("io.ktor:ktor-client-android:$ktorVersion")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.coil.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.jaudiotagger)
    implementation(libs.androidx.appcompat)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
