plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "app.volumekeys"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.volumekeys"
        minSdk = 28
        targetSdk = 36
        versionCode = 4
        versionName = "1.3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions { animationsDisabled = true }
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.06.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.06.01"))
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Optional host-only Android rendering tests. No Robolectric code ships in the APK.
if (providers.gradleProperty("hostUi").isPresent) {
    android {
        sourceSets.getByName("test").java.srcDir("src/hostUi/java")
        testOptions.unitTests.isIncludeAndroidResources = true
        testOptions.unitTests.all {
            it.maxHeapSize = "2g"
            it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
            providers.gradleProperty("hostTestHome").orNull?.let { path -> it.systemProperty("user.home", path) }
            it.testLogging { events("passed", "failed", "skipped") }
        }
    }
    dependencies {
        testImplementation("org.robolectric:robolectric:4.15.1")
        testImplementation(platform("androidx.compose:compose-bom:2025.06.01"))
        testImplementation("androidx.compose.ui:ui-test-junit4")
        testImplementation("androidx.test.ext:junit:1.2.1")
    }
}
