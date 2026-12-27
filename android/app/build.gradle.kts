plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
 id("org.jetbrains.kotlin.plugin.compose")
}
fun escapedProperty(name: String) = providers.gradleProperty(name).orElse("").get().replace("\\", "\\\\").replace("\"", "\\\"")
val nexusApiUrl = escapedProperty("NEXUS_API_URL").ifBlank { "https://nexus-gateway-5ws9.onrender.com" }
val nexusClientToken = escapedProperty("NEXUS_CLIENT_TOKEN")
android {
 namespace = "com.nexus.assistant"
 compileSdk = 35
 defaultConfig {
  applicationId = "com.nexus.assistant"
  minSdk = 26
  targetSdk = 35
  versionCode = 4
  versionName = "0.4.0"
  buildConfigField("String", "NEXUS_API_URL", "\"$nexusApiUrl\"")
  buildConfigField("String", "NEXUS_CLIENT_TOKEN", "\"$nexusClientToken\"")
 }
 buildFeatures { compose = true; buildConfig = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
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
 implementation("com.google.ai.edge.litertlm:litertlm-android:0.18.0")
 debugImplementation("androidx.compose.ui:ui-tooling")
}
