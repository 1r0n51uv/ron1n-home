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

// Indirizzo e chiave pubblica di Nuvio, da local.properties. Senza, l'app si
// compila lo stesso e il widget di Nuvio non c'è.
val locali =
  Properties().apply {
    val file = rootProject.file("local.properties")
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
    versionCode = 14
    versionName = "0.12.0"
    buildConfigField("String", "NUVIO_URL", "\"${locali.getProperty("NUVIO_URL", "")}\"")
    buildConfigField("String", "NUVIO_CHIAVE", "\"${locali.getProperty("NUVIO_CHIAVE", "")}\"")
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
    // Versione di prova: si installa accanto a quella vera e parte con il
    // PIN spento, così si può provare il pannello da remoto. La release parte
    // con il PIN acceso; in entrambe si cambia in Opzioni.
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
