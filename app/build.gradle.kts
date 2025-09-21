import com.bugsnag.gradle.dsl.release
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import org.gradle.kotlin.dsl.debugImplementation
import java.io.FileInputStream
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.jetbrains.kotlin.android)
  alias(libs.plugins.google.gms.google.services)
  alias(libs.plugins.firebase.crashlytics)
  alias(libs.plugins.firebase.perf)
  alias(libs.plugins.byte.mask)
  alias(libs.plugins.org.jetbrains.kotlin.kapt)
  id("com.google.firebase.appdistribution")
  id("io.sentry.android.gradle") version "5.3.0"
}

kapt { correctErrorTypes = true }

bytemaskConfig {
  configure("debug") { enableEncryption.set(false) }
  configure("release") { enableEncryption.set(false) }
}

android {
  namespace = "live.videocall.chat"
  compileSdk = 35

  buildFeatures { buildConfig = true }

  composeOptions { kotlinCompilerExtensionVersion = "1.5.6" }

  buildFeatures { compose = true }

  defaultConfig {
    applicationId = "live.videocall.chat"
    minSdk = 24
    targetSdk = 35
    versionCode = 1
    versionName = "1.0.1"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    create("release") {
      val localProperties = Properties()
      val localPropertiesFile = rootProject.file("local.properties")

      if (localPropertiesFile.exists()) {
        FileInputStream(localPropertiesFile).use { localProperties.load(it) }
      }

      storeFile = file(localProperties["release.storeFile"] ?: "")
      storePassword = localProperties["release.storePassword"] as String?
      keyAlias = localProperties["release.keyAlias"] as String?
      keyPassword = localProperties["release.keyPassword"] as String?
    }

    create("preprod") {
      val localProperties = Properties()
      val localPropertiesFile = rootProject.file("local.properties")

      if (localPropertiesFile.exists()) {
        FileInputStream(localPropertiesFile).use { localProperties.load(it) }
      }

      storeFile = file(localProperties["release.storeFile"] ?: "")
      storePassword = localProperties["release.storePassword"] as String?
      keyAlias = localProperties["release.keyAlias"] as String?
      keyPassword = localProperties["release.keyPassword"] as String?
    }
  }

  buildTypes {
    getByName("debug") {
      configure<CrashlyticsExtension> { nativeSymbolUploadEnabled = true }
      firebaseAppDistribution {
        artifactType = "APK"
        releaseNotesFile = "/Users/punitbhansali/StudioProjects/BestieCall/release.txt"
        groups = "bestie-testers"
      }
      isMinifyEnabled = false
      isDebuggable = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      resValue("string", "app_name", "BestieCall - Debug")
    }

    create("preprod") {
      configure<CrashlyticsExtension> { nativeSymbolUploadEnabled = true }
      firebaseAppDistribution {
        artifactType = "APK"
        releaseNotesFile = "/Users/punitbhansali/StudioProjects/BestieCall/release.txt"
        groups = "bestie-testers"
      }
      isDebuggable = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      resValue("string", "app_name", "BestieCall - PreProd")
      signingConfig = signingConfigs.getByName("debug")
    }

    getByName("release") {
      configure<CrashlyticsExtension> { nativeSymbolUploadEnabled = true }
      firebaseAppDistribution {
        artifactType = "APK"
        releaseNotesFile = "/Users/punitbhansali/StudioProjects/BestieCall/release.txt"
        groups = "bestie-testers"
      }
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  kotlinOptions { jvmTarget = "11" }
}

dependencies {

  // AndroidX
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.appcompat)
  implementation(libs.androidx.activity)
  implementation(libs.androidx.constraintlayout)

  // UI
  implementation(libs.material)
  implementation(libs.gravitysnaphelper)
  implementation(libs.smoothbottombar)

  // Firebase
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.crashlytics.ktx)
  implementation(libs.firebase.perf.ktx)
  implementation(libs.firebase.messaging)
  implementation(libs.firebase.auth)
  implementation(libs.firebase.analytics)
  implementation(libs.firebase.storage)
  implementation(libs.firebase.database)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.appcheck.playintegrity)
  implementation(libs.firebase.appcheck.debug)
  implementation(libs.firebase.config)
  implementation(libs.firebase.crashlytics.ndk)

  // Google Play Services
  implementation(libs.play.services.auth.v1900)

  // UI Components
  implementation(libs.epoxy)
  kapt(libs.epoxy.processor)

  // Image Loading
  implementation(libs.glide)
  kapt("com.github.bumptech.glide:compiler:4.16.0")

  // Permissions
  implementation(libs.permissionx)

  // Data Storage
  implementation(libs.mmkv)

  // Logging
  implementation(libs.timber)

  // Testing
  testImplementation(libs.junit)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.espresso.core)

  implementation("io.appwrite:sdk-for-android:8.0.0")

  implementation(libs.androidribbon)

  implementation("com.intuit.ssp:ssp-android:1.1.1")
  implementation("com.intuit.sdp:sdp-android:1.1.1")

  val work_version = "2.9.1"
  implementation("androidx.work:work-runtime-ktx:$work_version")

  implementation("io.getstream:stream-video-android-ui-compose:1.6.1")
  implementation("io.getstream:stream-android-push-firebase:1.3.1")

  implementation(platform("androidx.compose:compose-bom:2024.11.00"))
  implementation("androidx.activity:activity-compose:1.9.3")
  implementation("androidx.compose.ui:ui")
  implementation("androidx.compose.ui:ui-tooling")
  implementation("androidx.compose.runtime:runtime")
  implementation("androidx.compose.foundation:foundation")
  implementation("androidx.compose.material:material")

  implementation("org.greenrobot:eventbus:3.3.1")
  implementation("com.airbnb.android:lottie:6.6.0")

  val room_version = "2.6.1"
  implementation("androidx.room:room-runtime:$room_version")
  implementation("androidx.room:room-ktx:$room_version")
  kapt("androidx.room:room-compiler:$room_version")

  implementation("com.github.squti:Android-Wave-Recorder:2.0.1")

  implementation("com.cashfree.pg:api:2.1.25")
  implementation("com.github.Spikeysanju:MotionToast:1.4")
  implementation("com.github.skydoves:only:1.0.8")
  implementation("com.facebook.android:facebook-core:18.0.2")
  implementation("com.github.theapache64:retrosheet:2.0.2")

  val moshi_version = "1.15.0"
  implementation("com.squareup.moshi:moshi:$moshi_version")
  kapt("com.squareup.moshi:moshi-kotlin-codegen:$moshi_version")
  // Retrofit : A type-safe HTTP client for Android and Java.

  val retrofit_version = "2.0.2"

  implementation("com.squareup.retrofit2:retrofit:$retrofit_version")
  implementation("com.squareup.retrofit2:converter-scalars:$retrofit_version")

  // Converter: Moshi : A Retrofit Converter which uses Moshi for serialization.
  implementation("com.squareup.retrofit2:converter-moshi:$retrofit_version")
  implementation("com.squareup.okhttp3:okhttp:4.12.0")
  implementation("com.github.javiersantos:MaterialStyledDialogs:3.0.1")
  implementation("androidx.compose.material:material-icons-extended-android:1.7.5")
  implementation ("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

  implementation ("androidx.lifecycle:lifecycle-extensions:2.2.0")
  implementation ("com.github.skydoves:elasticviews:2.1.0")
  implementation ("com.truecaller.android.sdk:truecaller-sdk:3.0.0")

  implementation("com.github.skydoves:firebase-messaging-lifecycle-ktx:0.2.0")
  implementation ("com.razorpay:checkout:1.6.26")
  implementation("com.msg91.lib:sendotp:1.0.0")
  implementation("com.google.android.gms:play-services-auth-api-phone:18.0.1")
  implementation("com.google.android.gms:play-services-auth:20.7.0")
  implementation("com.posthog:posthog-android:3.+")
  implementation("androidx.core:core-splashscreen:1.0.1")
  implementation("com.github.tapadoo:alerter:7.2.4")
  implementation("com.github.appsfeature:otp-view:1.1")
}

tasks.register("printDebugSHA") {
  doLast {
    val debugKeystore = "${System.getProperty("user.home")}/.android/debug.keystore"
    exec {
      commandLine(
        "keytool",
        "-list",
        "-v",
        "-keystore",
        debugKeystore,
        "-alias",
        "androiddebugkey",
        "-storepass",
        "android",
        "-keypass",
        "android",
      )
    }
  }
}

tasks.register("printReleaseSHA") {
  doLast {
    val localProperties = Properties()
    val localPropertiesFile = rootProject.file("local.properties")

    if (localPropertiesFile.exists()) {
      FileInputStream(localPropertiesFile).use { localProperties.load(it) }
    } else {
      throw GradleException(
        "local.properties file not found. Please create it in the project root directory."
      )
    }

    val releaseKeystore = localProperties["release.storeFile"] as? String
    val keyAlias = localProperties["release.keyAlias"] as? String
    val storePassword = localProperties["release.storePassword"] as? String
    val keyPassword = localProperties["release.keyPassword"] as? String

    if (
      releaseKeystore.isNullOrEmpty() ||
        keyAlias.isNullOrEmpty() ||
        storePassword.isNullOrEmpty() ||
        keyPassword.isNullOrEmpty()
    ) {
      throw GradleException("Missing required keystore information in local.properties")
    }

    exec {
      commandLine(
        "keytool",
        "-list",
        "-v",
        "-keystore",
        releaseKeystore,
        "-alias",
        keyAlias,
        "-storepass",
        storePassword,
        "-keypass",
        keyPassword,
      )
    }
  }
}


sentry {
    org.set("bestiecall")
    projectName.set("android")

    // this will upload your source code to Sentry to show it as part of the stack traces
    // disable if you don't want to expose your sources
    //includeSourceContext.set(true)

    // TEST disables upload of source context
    includeSourceContext.set(false)

    // disables uploading proguard mappings, source context, native symbols, etc.
    autoUploadProguardMapping.set(false)
    uploadNativeSymbols.set(false)
    autoUpload.set(false)
}
