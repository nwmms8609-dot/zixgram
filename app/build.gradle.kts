import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) } // tgcalls.aar requires compiling against API 37+

  defaultConfig {
    applicationId = "com.aistudio.zix.ycqcqb"
    minSdk = 26
    targetSdk = 36
    versionCode = 400
    versionName = "4.0"

    val envApiId = (System.getenv("TELEGRAM_API_ID")
      ?: project.findProperty("TELEGRAM_API_ID")?.toString()
      ?: "").replace("\"", "\\\"")
    val envApiHash = (System.getenv("TELEGRAM_API_HASH")
      ?: project.findProperty("TELEGRAM_API_HASH")?.toString()
      ?: "").replace("\"", "\\\"")
    buildConfigField("String", "ENV_TELEGRAM_API_ID", "\"$envApiId\"")
    buildConfigField("String", "ENV_TELEGRAM_API_HASH", "\"$envApiHash\"")

    // arm64-v8a only: shipping TDLib/ML Kit native libraries for four
    // ABIs cost ~118MB of APK that no modern phone ever loads. The app
    // now targets 64-bit ARM phones (the user's POCO included); it will
    // not install on 32-bit or x86 emulator images.
    ndk {
      abiFilters += listOf("arm64-v8a")
    }

    // UI languages are Hebrew + English; drop the dozens of library
    // locales (Firebase/ML Kit/Media3) from the APK resources.
    resourceConfigurations.addAll(listOf("he", "en"))

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      // Real release build: not debuggable, so ART can AOT-compile and
      // optimize the app. The APKs shipped before 3.0 were debug builds,
      // which is the single biggest reason the app felt slow.
      isDebuggable = false
      isJniDebuggable = false
      isCrunchPngs = true
      // R8 stays on: proguard-rules.pro already keeps TDLib (JNI), ZXing,
      // media3, ML Kit and the Firebase data classes, the Firebase/Compose
      // AARs ship their own consumer rules, and the app uses no reflection
      // on its own classes (no Class.forName / Firestore toObject).
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      // The one exception is our own CI: when ZIX_SIGN_RELEASE_WITH_STABLE_KEY
      // is set, sign the release APK with the same stable keystore that
      // signed every debug APK so far, so Android accepts it as an update
      // over the installed app instead of "app not installed". Without the
      // variable (AI Studio, local builds) the release config above is used
      // exactly as before.
      signingConfig = if (System.getenv("ZIX_SIGN_RELEASE_WITH_STABLE_KEY") == "true") {
        signingConfigs.getByName("debugConfig")
      } else {
        signingConfigs.getByName("release")
      }
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  packaging {
    jniLibs {
      // Compress native libraries inside the APK (extracted once at
      // install). The voice engine + TDLib + ML Kit .so files were
      // stored uncompressed, so every megabyte of .so was a megabyte
      // of download. This trades a slightly slower install for a much
      // smaller APK file.
      useLegacyPackaging = true
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
    // tgcalls.aar (WebRTC classes) requires core library desugaring.
    isCoreLibraryDesugaringEnabled = true
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation(libs.firebase.storage)
  implementation(libs.firebase.messaging)
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  // org.webrtc / org.jni_zero Java classes for libtgcallsjni.so,
  // built from Telegram X's :tgcalls module by build-tgcalls.yml and
  // dropped into app/libs by build-apk.yml. Optional at compile time
  // (our bridge code does not reference org.webrtc directly); without
  // it the APK still builds and calls simply stay without audio.
  if (file("libs/tgcalls.aar").exists()) {
    implementation(files("libs/tgcalls.aar"))
  }
  implementation(libs.tdlib.core)
  implementation(libs.tdlib.ktx)
  implementation(libs.zxing.core)
  implementation(libs.androidx.media3.exoplayer)
  implementation(libs.androidx.media3.ui)
  implementation(libs.mlkit.language.id)
  implementation(libs.mlkit.translate)
  implementation(libs.androidx.biometric)
  // Installs the Baseline Profiles that ship inside Compose/AndroidX, so
  // startup and scrolling code is AOT-compiled on first install.
  implementation(libs.androidx.profileinstaller)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
