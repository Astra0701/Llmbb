plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
  namespace = "app.puregram"; compileSdk = 35
  defaultConfig { applicationId = "app.puregram"; minSdk = 26; targetSdk = 35; versionCode = 4; versionName = "0.4" }
  val ks = System.getenv("KEYSTORE_FILE")
  if (!ks.isNullOrEmpty()) {
    signingConfigs.create("release") {
      storeFile = file(ks); storePassword = System.getenv("KEYSTORE_PASSWORD")
      keyAlias = System.getenv("KEY_ALIAS"); keyPassword = System.getenv("KEY_PASSWORD")
    }
    buildTypes.getByName("release").signingConfig = signingConfigs.getByName("release")
  }
  androidResources { noCompress += "tflite" }
  compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
  kotlinOptions { jvmTarget = "17" }
}
dependencies {
  implementation("org.tensorflow:tensorflow-lite:2.16.1")
  testImplementation("junit:junit:4.13.2")
}
