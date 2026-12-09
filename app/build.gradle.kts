import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// ---------- Versionamento (version.properties na raiz) ----------
val versionProps = Properties().apply {
    rootProject.file("version.properties").inputStream().use { load(it) }
}
val vMajor = versionProps.getProperty("VERSION_MAJOR").toInt()
val vMinor = versionProps.getProperty("VERSION_MINOR").toInt()
val vPatch = versionProps.getProperty("VERSION_PATCH").toInt()
val appVersionName = "$vMajor.$vMinor.$vPatch"
val appVersionCode = vMajor * 10000 + vMinor * 100 + vPatch

// ---------- Assinatura de release (keystore.properties fica fora do git) ----------
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val hasReleaseKey = keystoreProps.getProperty("storeFile") != null

android {
    namespace = "br.com.arsoftwaredevelopment.stivestickers"
    compileSdk = 37

    defaultConfig {
        applicationId = "br.com.arsoftwaredevelopment.stivestickers"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName

        buildConfigField("String", "GITHUB_REPO", "\"Ald3b4r4n/stive-stickers\"")
        buildConfigField("String", "DEV_SITE", "\"https://www.antoniorafael.com.br/\"")
        buildConfigField("String", "COMPANY_SITE", "\"https://www.arsoftwaredevelopment.com.br/\"")
        // Só processadores ARM (todos os celulares). O modelo de recorte offline traz
        // bibliotecas nativas grandes; x86/x86_64 serviriam apenas a emuladores de PC.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseKey) signingConfigs.getByName("release")
            else signingConfigs.getByName("debug")
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
                // Capturas de tela: -Proborazzi.test.record=true grava os PNG em app/build/outputs/roborazzi.
                it.systemProperty("roborazzi.test.record", (findProperty("roborazzi.test.record") as String?) ?: "false")
                // O Robolectric não lida com espaços no caminho do repositório Maven local
                // (ex.: "C:/Users/Nome Sobrenome" ou "D:/Projetos/Stive Stickers"): usa uma pasta sem espaços.
                it.systemProperty(
                    "maven.repo.local",
                    (findProperty("robolectricRepo") as String?) ?: "${File(rootDir.absolutePath).toPath().root}tmp/robolectric-m2",
                )
            }
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // Bibliotecas nativas compactadas no APK: download bem menor (são extraídas na instalação).
        jniLibs.useLegacyPackaging = true
    }

    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/changelogAssets").get().asFile)
}

// Copia o CHANGELOG.md da raiz para os assets, exibido na tela "Sobre".
val copyChangelog by tasks.registering(Copy::class) {
    from(rootProject.file("CHANGELOG.md"))
    into(layout.buildDirectory.dir("generated/changelogAssets"))
}
tasks.named("preBuild") { dependsOn(copyChangelog) }

// Nome amigável do APK: StiveStickers-v1.0.0-release.apk
base.archivesName.set("StiveStickers-v$appVersionName")

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.exifinterface)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.mlkit.subject.segmentation)
    implementation(libs.mlkit.selfie.segmentation)
    implementation(libs.media3.transformer)
    implementation(libs.media3.effect)
    implementation(libs.media3.common)
    implementation(libs.media3.exoplayer)
    implementation(libs.glide.gifdecoder)

    testImplementation(libs.junit)
    // Capturas de tela das telas Compose no PC (Robolectric + Roborazzi), sem emulador.
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
