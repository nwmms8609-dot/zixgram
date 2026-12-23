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
    versionCode = 650
    versionName = "6.5"

    val envApiId = (System.getenv("TELEGRAM_API_ID")
      ?: project.findProperty("TELEGRAM_API_ID")?.toString()
      ?: "").replace("\"", "\\\"")
    val envApiHash = (System.getenv("TELEGRAM_API_HASH")
      ?: project.findProperty("TELEGRAM_API_HASH")?.toString()
      ?: "").replace("\"", "\\\"")
    buildConfigField("String", "ENV_TELEGRAM_API_ID", "\"$envApiId\"")
    buildConfigField("String", "ENV_TELEGRAM_API_HASH", "\"$envApiHash\"")
    val geminiKey = (System.getenv("GEMINI_API_KEY") ?: project.findProperty("GEMINI_API_KEY")?.toString() ?: "").replace("\"", "\\\"")
    buildConfigField("String", "GEMINI_API_KEY", "\"$geminiKey\"")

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
  implementation(libs.kyant.backdrop)
  implementation(libs.kyant.capsule)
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

// ---------------------------------------------------------------------------
// Glass coverage enforcement.
//
// Interactive controls must be liquid glass (ui/components: GlassCircleButton,
// ZixSwitch, ZixLiquidBottomBar, ZixMorphMenu/Sheet, ZixGlassDialog,
// Modifier.zixGlass, ...), not stock Material3. verifyGlassCoverage scans
// every Kotlin file under src/main OUTSIDE ui/components and fails the build
// when a file uses one of the Material3 controls below more times than its
// entry in glass-coverage-baseline.txt (a file with no entry has a baseline
// of zero for every control). Only NEW violations are printed; the existing
// baseline debt stays silent. It runs on preBuild, so it gates both
// assembleDebug and assembleRelease before any compilation.
//
// When a control is converted to glass, lower (or delete) its baseline count
// so the debt can only shrink. Regenerate counts, preserving the documented
// exception reasons, with:
//   ./gradlew :app:verifyGlassCoverage -PglassUpdateBaseline=true
// Raising a count is a deliberate, reviewed exception (content / lists /
// admin dialogs) and needs a "# reason:" line in the baseline file.
// See GLASS_COVERAGE.md at the repo root for the full audit.
// ---------------------------------------------------------------------------
val glassForbiddenControls = listOf(
  "Button", "IconButton", "TextButton", "OutlinedButton", "FilledTonalButton",
  "FloatingActionButton", "Switch", "Checkbox", "RadioButton", "Slider",
  "FilterChip", "AssistChip", "SegmentedButton", "NavigationBar"
)
val glassProjectDir = layout.projectDirectory.asFile
val glassBaselineFile = layout.projectDirectory.file("glass-coverage-baseline.txt").asFile
val glassSourceRoots = listOf("src/main/java", "src/main/kotlin")
  .map { layout.projectDirectory.dir(it).asFile }
  .filter { it.exists() }
val glassUpdateBaseline = providers.gradleProperty("glassUpdateBaseline")
  .map { it.toBoolean() }
  .orElse(false)

val verifyGlassCoverage = tasks.register("verifyGlassCoverage") {
  notCompatibleWithConfigurationCache("Scans source files via script closures")
  group = "verification"
  description = "Fails if Material3 controls outside ui/components exceed glass-coverage-baseline.txt."
  inputs.files(glassBaselineFile)
  inputs.files(fileTree("src/main") { include("**/*.kt") })
  // No outputs on purpose: the check always runs and can never be skipped
  // as up-to-date while a new Material3 control slips in.
  doLast {
    // Blank out comments and string/char literals (keeping newlines, so line
    // numbers stay true) so mentions in prose never count as call sites.
    fun stripCommentsAndStrings(src: String): String {
      val out = StringBuilder(src.length)
      var i = 0
      val n = src.length
      while (i < n) {
        val c = src[i]
        val next = if (i + 1 < n) src[i + 1] else ' '
        when {
          c == '/' && next == '/' -> {
            while (i < n && src[i] != '\n') { out.append(' '); i++ }
          }
          c == '/' && next == '*' -> {
            var depth = 1
            out.append("  "); i += 2
            while (i < n && depth > 0) {
              when {
                src[i] == '/' && i + 1 < n && src[i + 1] == '*' -> { depth++; out.append("  "); i += 2 }
                src[i] == '*' && i + 1 < n && src[i + 1] == '/' -> { depth--; out.append("  "); i += 2 }
                else -> { out.append(if (src[i] == '\n') '\n' else ' '); i++ }
              }
            }
          }
          src.startsWith("\"\"\"", i) -> {
            out.append("   "); i += 3
            while (i < n && !src.startsWith("\"\"\"", i)) {
              out.append(if (src[i] == '\n') '\n' else ' '); i++
            }
            if (i < n) { out.append("   "); i += 3 }
          }
          c == '"' -> {
            out.append(' '); i++
            while (i < n && src[i] != '"' && src[i] != '\n') {
              if (src[i] == '\\' && i + 1 < n) { out.append("  "); i += 2 }
              else { out.append(' '); i++ }
            }
            if (i < n && src[i] == '"') { out.append(' '); i++ }
          }
          c == '\'' && i + 2 < n && src[i + 2] == '\'' && src[i + 1] != '\n' -> {
            out.append("   "); i += 3
          }
          c == '\'' && i + 3 < n && src[i + 1] == '\\' && src[i + 3] == '\'' -> {
            out.append("    "); i += 4
          }
          else -> { out.append(c); i++ }
        }
      }
      return out.toString()
    }

    val declarationPrefix = Regex("""\b(fun|class|object)\s+\z""")
    fun callLines(text: String, pattern: Regex): List<Int> {
      val lines = mutableListOf<Int>()
      for (match in pattern.findAll(text)) {
        val before = text.substring(maxOf(0, match.range.first - 30), match.range.first)
        if (declarationPrefix.containsMatchIn(before)) continue
        lines += text.take(match.range.first).count { it == '\n' } + 1
      }
      return lines
    }

    // Current usage: relative path -> control -> line numbers of call sites.
    val current = sortedMapOf<String, Map<String, List<Int>>>()
    var scannedFiles = 0
    for (root in glassSourceRoots) {
      val files = root.walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .sortedBy { it.path }
      for (file in files) {
        val rel = file.relativeTo(glassProjectDir).path.replace('\\', '/')
        if (rel.contains("/ui/components/")) continue
        scannedFiles++
        val raw = file.readText(Charsets.UTF_8)
        // Aliased imports (import ...material3.Button as M3Button) count too.
        val aliases = Regex("""import\s+androidx\.compose\.material3\.(\w+)\s+as\s+(\w+)""")
          .findAll(raw)
          .filter { it.groupValues[1] in glassForbiddenControls }
          .associate { it.groupValues[2] to it.groupValues[1] }
        val text = stripCommentsAndStrings(raw).lines()
          .joinToString("\n") { if (it.trimStart().startsWith("import ")) "" else it }
        val usage = mutableMapOf<String, MutableList<Int>>()
        for (control in glassForbiddenControls) {
          val lines = mutableListOf<Int>()
          lines += callLines(text, Regex("""(?<![\w.])""" + Regex.escape(control) + """\s*(?=[({])"""))
          lines += callLines(
            text,
            Regex("""androidx\.compose\.material3\.""" + Regex.escape(control) + """\s*(?=[({])""")
          )
          for ((alias, target) in aliases) {
            if (target == control) {
              lines += callLines(text, Regex("""(?<![\w.])""" + Regex.escape(alias) + """\s*(?=[({])"""))
            }
          }
          if (lines.isNotEmpty()) usage[control] = lines.sorted().toMutableList()
        }
        if (usage.isNotEmpty()) current[rel] = usage
      }
    }

    // Baseline: relative path -> control -> allowed count, plus reasons.
    val baseline = mutableMapOf<String, Map<String, Int>>()
    val reasons = mutableMapOf<String, String>()
    if (glassBaselineFile.exists()) {
      var pendingReason: String? = null
      for (line in glassBaselineFile.readLines(Charsets.UTF_8)) {
        val trimmed = line.trim()
        when {
          trimmed.startsWith("# reason:") -> pendingReason = trimmed.removePrefix("# reason:").trim()
          trimmed.isEmpty() || trimmed.startsWith("#") -> Unit
          else -> {
            val parts = trimmed.split("|", limit = 2)
            if (parts.size == 2) {
              val path = parts[0].trim()
              baseline[path] = parts[1].split(",")
                .mapNotNull { entry ->
                  val kv = entry.trim().split("=", limit = 2)
                  val count = kv.getOrNull(1)?.trim()?.toIntOrNull()
                  if (kv.size == 2 && count != null) kv[0].trim() to count else null
                }
                .toMap()
              pendingReason?.let { reasons[path] = it }
            }
            pendingReason = null
          }
        }
      }
    }

    if (glassUpdateBaseline.get()) {
      val sb = StringBuilder()
      sb.appendLine("# Glass coverage baseline — Material3 controls allowed outside ui/components.")
      sb.appendLine("# Enforced by :app:verifyGlassCoverage (runs on preBuild, i.e. before")
      sb.appendLine("# assembleDebug/assembleRelease). A build FAILS only when a file exceeds")
      sb.appendLine("# the count below for a control, or a new file uses a listed control.")
      sb.appendLine("# Lower a count (or delete the line) whenever a control is converted to")
      sb.appendLine("# glass; never raise a count without a reason. Regenerate the counts")
      sb.appendLine("# (preserving reasons) with: ./gradlew :app:verifyGlassCoverage -PglassUpdateBaseline=true")
      sb.appendLine("# Format:  <path relative to app/> | Control=count, Control=count")
      sb.appendLine("# The \"# reason:\" line above an entry documents why the exception exists")
      sb.appendLine("# (content / lists / admin dialogs). See GLASS_COVERAGE.md for the audit.")
      sb.appendLine()
      var total = 0
      for ((path, usage) in current) {
        val reason = reasons[path]
          ?: "טרם הומר לזכוכית — חריג זמני (יש לתעד סיבה: תוכן/רשימה/דיאלוג אדמין)"
        sb.appendLine("# reason: $reason")
        val counts = glassForbiddenControls
          .filter { usage.containsKey(it) }
          .joinToString(", ") { "$it=${usage.getValue(it).size}" }
        sb.appendLine("$path | $counts")
        total += usage.values.sumOf { it.size }
      }
      sb.appendLine()
      val totals = glassForbiddenControls
        .map { control -> control to current.values.sumOf { it[control]?.size ?: 0 } }
        .filter { it.second > 0 }
        .joinToString(", ") { "${it.first}=${it.second}" }
      sb.appendLine("# Total baseline: $total call sites in ${current.size} files: $totals")
      glassBaselineFile.writeText(sb.toString(), Charsets.UTF_8)
      println("verifyGlassCoverage: baseline updated — $total call sites in ${current.size} files.")
      return@doLast
    }

    val violations = mutableListOf<String>()
    for ((path, usage) in current) {
      for (control in glassForbiddenControls) {
        val lines = usage[control] ?: continue
        val allowed = baseline[path]?.get(control) ?: 0
        if (lines.size > allowed) {
          violations += "  $path: $control used ${lines.size}x, baseline allows $allowed " +
            "(+${lines.size - allowed} new) at line(s) ${lines.joinToString(", ")}"
        }
      }
    }
    if (violations.isNotEmpty()) {
      throw GradleException(
        "Glass coverage: ${violations.size} NEW Material3 control usage(s) outside ui/components:\n" +
          violations.joinToString("\n") + "\n" +
          "Use the glass components in ui/components instead (GlassCircleButton, ZixSwitch, " +
          "ZixLiquidBottomBar, ZixMorphMenu/ZixMorphSheet, ZixGlassDialog, Modifier.zixGlass). " +
          "Only for a deliberate exception (content / lists / admin dialogs), raise the count in " +
          "app/glass-coverage-baseline.txt together with a \"# reason:\" line — see GLASS_COVERAGE.md."
      )
    }
    val baselineTotal = current.values.sumOf { usage -> usage.values.sumOf { it.size } }
    println(
      "verifyGlassCoverage: OK — $scannedFiles files scanned outside ui/components, " +
        "$baselineTotal baseline Material3 call sites, no new violations."
    )
  }
}

// preBuild runs before assembleDebug and assembleRelease, so no APK is built
// with a new stock Material3 control outside ui/components.
tasks.named("preBuild") { dependsOn(verifyGlassCoverage) }
