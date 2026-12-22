plugins {
    id("com.android.application")
}

// 127.0.0.1 works over a USB cable with "adb reverse". Override with -PapiUrl=http://192.168.x.x:8090.
val apiUrl = providers.gradleProperty("apiUrl").getOrElse("http://127.0.0.1:8090")

android {
    namespace = "dev.funnynews.widget"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.funnynews.widget"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "API_URL", "\"$apiUrl\"")
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        warningsAsErrors = false
        abortOnError = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
}
