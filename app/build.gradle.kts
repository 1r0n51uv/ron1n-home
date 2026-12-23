import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
}

// Firma della release: percorso e password stanno in keystore.properties,
// che non è versionato. Senza il file la release esce non firmata.
val firma =
  Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use(::load)
  }

android {
  namespace = "space.ron1n.home"
  compileSdk {
    version = release(37) { minorApiLevel = 2 }
  }

  defaultConfig {
    applicationId = "space.ron1n.home"
    minSdk = 26
    targetSdk = 36
    versionCode = 3
    versionName = "0.2.0"
  }

  signingConfigs {
    if (firma.containsKey("storeFile")) {
      create("release") {
        storeFile = rootProject.file(firma.getProperty("storeFile"))
        storePassword = firma.getProperty("storePassword")
        keyAlias = firma.getProperty("keyAlias")
        keyPassword = firma.getProperty("keyPassword")
      }
    }
  }

  buildTypes {
    // Versione di prova: si installa accanto a quella vera e non chiede il
    // PIN, così si può provare il pannello da remoto. La release lo chiede
    // sempre.
    debug {
      applicationIdSuffix = ".prova"
      versionNameSuffix = "-prova"
      buildConfigField("boolean", "CHIEDI_PIN", "false")
    }
    release {
      buildConfigField("boolean", "CHIEDI_PIN", "true")
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
      signingConfig = signingConfigs.findByName("release")
    }
  }

  buildFeatures {
    buildConfig = true
    compose = true
  }

  lint {
    warningsAsErrors = true
    // Gli aggiornamenti delle dipendenze sono PR a parte, non errori di build.
    disable += setOf("GradleDependency", "AndroidGradlePluginVersion", "NewerVersionAvailable", "OldTargetApi")
  }
}

dependencies {
  implementation(platform(libs.compose.bom))
  implementation(libs.androidx.core)
  implementation(libs.androidx.activity.compose)
  implementation(libs.compose.foundation)
  implementation(libs.compose.ui)
  implementation(libs.okhttp)
  implementation(libs.serialization.json)
  testImplementation(libs.junit)
}
