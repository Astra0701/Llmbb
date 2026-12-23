plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
  namespace = "app.puregram"; compileSdk = 35
  defaultConfig { applicationId = "app.puregram"; minSdk = 26; targetSdk = 35; versionCode = 5; versionName = "0.5" }
  val ks = System.getenv("KEYSTORE_FILE")
  if (!ks.isNullOrEmpty()) {
    signingConfigs.create("release") {
      storeFile = file(ks); storePassword = System.getenv("KEYSTORE_PASSWORD")
      keyAlias = System.getenv("KEY_ALIAS"); keyPassword = System.getenv("KEY_PASSWORD")
    }
    buildTypes.getByName("release").signingConfig = signingConfigs.getByName("release")
  }
  androidResources { noCompress += listOf("tflite", "onnx") }
  compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
  kotlinOptions { jvmTarget = "17" }
}
dependencies {
  implementation("org.tensorflow:tensorflow-lite:2.16.1")
  implementation("com.microsoft.onnxruntime:onnxruntime-android:1.21.1")
  implementation("com.quickbirdstudios:opencv:4.5.3")
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
  testImplementation("junit:junit:4.13.2")
}
