import java.util.Properties
import java.io.FileInputStream

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        load(FileInputStream(localPropertiesFile))
    }
}

android {
    namespace = "sound.gplayeraudio"
    compileSdk = 35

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
        targetSdk = 35
        versionCode = 3
        versionName = "2.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val supportUrl = localProperties.getProperty("SUPPORT_URL") ?: ""
        buildConfigField("String", "SUPPORT_URL", "\"$supportUrl\"")


        val privacyRu = localProperties.getProperty("PRIVACY_POLICY_URL_RU") ?: ""
        val privacyEn = localProperties.getProperty("PRIVACY_POLICY_URL_EN") ?: ""
        buildConfigField("String", "PRIVACY_POLICY_URL_RU", "\"$privacyRu\"")
        buildConfigField("String", "PRIVACY_POLICY_URL_EN", "\"$privacyEn\"")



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
            isMinifyEnabled = false
            isShrinkResources = false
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

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        variant.outputs.forEach { output ->
            val vName = output.versionName.getOrElse("1.0")
            output.outputFileName.set("gaudioplayer-$vName.apk")
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.coil-kt:coil-compose:2.6.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("com.github.AdrienPoupa:jaudiotagger:2.2.3")
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)



}
