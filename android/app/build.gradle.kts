plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
 id("org.jetbrains.kotlin.plugin.compose")
}
val nexusApiUrl = providers.gradleProperty("NEXUS_API_URL").orElse("").get().replace("\\", "\\\\").replace("\"", "\\\"")
android {
 namespace = "com.nexus.assistant"
 compileSdk = 35
 defaultConfig {
  applicationId = "com.nexus.assistant"
  minSdk = 26
  targetSdk = 35
  versionCode = 2
  versionName = "0.2.0"
  buildConfigField("String", "NEXUS_API_URL", "\"$nexusApiUrl\"")
 }
 buildFeatures { compose = true; buildConfig = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.activity:activity-compose:1.10.0")
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.ui:ui-tooling-preview")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
 implementation("org.json:json:20240303")
 debugImplementation("androidx.compose.ui:ui-tooling")
}