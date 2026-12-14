import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.instrumentation.AsmClassVisitorFactory
import com.android.build.api.instrumentation.ClassContext
import com.android.build.api.instrumentation.ClassData
import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationParameters
import com.android.build.api.instrumentation.InstrumentationScope
import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import org.objectweb.asm.ClassVisitor
import org.objectweb.asm.MethodVisitor
import org.objectweb.asm.Opcodes

abstract class StripDeprecatedShortEdgesCutoutVisitorFactory :
  AsmClassVisitorFactory<InstrumentationParameters.None> {

  override fun isInstrumentable(classData: ClassData): Boolean {
    return classData.className == "androidx.activity.EdgeToEdgeApi28"
  }

  override fun createClassVisitor(
    classContext: ClassContext,
    nextClassVisitor: ClassVisitor
  ): ClassVisitor {
    val apiVersion = instrumentationContext.apiVersion.get()
    return object : ClassVisitor(apiVersion, nextClassVisitor) {
      override fun visitMethod(
        access: Int,
        name: String?,
        descriptor: String?,
        signature: String?,
        exceptions: Array<out String>?
      ): MethodVisitor? {
        val mv = super.visitMethod(access, name, descriptor, signature, exceptions) ?: return null
        // Android 15 deprecated WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES (1).
        // In release builds with minSdk < 28, R8 API-model outlining extracts EdgeToEdgeApi28's
        // layoutInDisplayCutoutMode = SHORT_EDGES field write into an obfuscated root-package
        // synthetic outline helper (e.g. w.r), which Google Play Console flags.
        // Because Hermes CX locks orientation to portrait (SCREEN_ORIENTATION_NOSENSOR) and API 30+
        // overrides adjustLayoutInDisplayCutoutMode in EdgeToEdgeApi30 with LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS,
        // leaving API 28-29 at LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT preserves portrait cutout rendering
        // while completely eliminating LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES from the DEX.
        if (name == "adjustLayoutInDisplayCutoutMode" && descriptor == "(Landroid/view/Window;)V") {
          return object : MethodVisitor(apiVersion) {
            override fun visitCode() {
              mv.visitCode()
              mv.visitInsn(Opcodes.RETURN)
              mv.visitMaxs(0, 2)
              mv.visitEnd()
            }
          }
        }
        return mv
      }
    }
  }
}

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.cybersulu.hermescx"
    minSdk = 24
    targetSdk = 36
    versionCode = 16
    versionName = "16.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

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
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
      ndk {
        debugSymbolLevel = "SYMBOL_TABLE"
      }
    }
    debug { signingConfig = signingConfigs.getByName("debugConfig") }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  lint {
    checkReleaseBuilds = false
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

androidComponents {
  onVariants { variant ->
    variant.instrumentation.transformClassesWith(
      StripDeprecatedShortEdgesCutoutVisitorFactory::class.java,
      InstrumentationScope.ALL
    ) {}
    variant.instrumentation.setAsmFramesComputationMode(
      FramesComputationMode.COPY_FRAMES
    )
  }

  // Ensure pre-stripped AndroidX/Compose native libraries (e.g. libandroidx.graphics.path.so)
  // always emit their ELF dynamic symbol & unwind tables (.so.sym / .so.dbg) when NDK objcopy
  // skips them, so release App Bundles embed BUNDLE-METADATA/com.android.tools.build.debugsymbols.
  onVariants(selector().withBuildType("release")) { variant ->
    val mergedNativeLibs = variant.artifacts.get(SingleArtifact.MERGED_NATIVE_LIBS)
    val variantCap = variant.name.replaceFirstChar { it.uppercase() }
    tasks.matching {
      it.name == "extract${variantCap}NativeSymbolTables" ||
        it.name == "extract${variantCap}NativeDebugMetadata"
    }.configureEach {
      inputs.dir(mergedNativeLibs)
      val symbolExt = if (name.endsWith("SymbolTables")) "sym" else "dbg"
      doLast {
        val outRoot = outputs.files.singleFile
        val libRoot = File(mergedNativeLibs.get().asFile, "lib")
        if (libRoot.isDirectory) {
          libRoot.listFiles()?.filter { it.isDirectory }?.forEach { abiDir ->
            abiDir.listFiles()?.filter { it.isFile && it.name.endsWith(".so") }?.forEach { soFile ->
              val targetSymbolFile = File(File(outRoot, abiDir.name), "${soFile.name}.$symbolExt")
              if (!targetSymbolFile.exists() || targetSymbolFile.length() == 0L) {
                targetSymbolFile.parentFile?.mkdirs()
                soFile.copyTo(targetSymbolFile, overwrite = true)
              }
            }
          }
        }
      }
    }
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
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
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
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}

// Disable KSP processing on unit test targets since unit tests do not contain Room entities or code-gen annotations.
// This prevents KSP from triggering IntelliJ Platform headless AWT EventQueue NullPointerException during test execution.
tasks.matching { it.name.startsWith("ksp") && it.name.contains("UnitTest") }.configureEach {
  enabled = false
}
