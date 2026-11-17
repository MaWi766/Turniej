plugins {
    alias(libs.plugins.android.application)
    id("com.google.devtools.ksp")
}

android {
    namespace = "pl.mawi.TeleTurniej"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "pl.mawi.TeleTurniej"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true   // generuje klasę dla każdego XML, więc zamiast document.getElementById piszesz binding.nazwaPola
    }
}

dependencies {val roomVersion = "2.8.4"
    implementation("androidx.room:room-runtime:$roomVersion")   // baza SQLite
    implementation("androidx.room:room-ktx:$roomVersion")       // Room + korutyny i Flow
    ksp("androidx.room:room-compiler:$roomVersion")             // generator kodu bazy

    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")  // ViewModel
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")    // lifecycleScope
    implementation("androidx.fragment:fragment-ktx:1.8.5")              // activityViewModels()
    implementation("androidx.navigation:navigation-fragment-ktx:2.8.5") // przechodzenie między ekranami
    implementation("androidx.navigation:navigation-ui-ktx:2.8.5")       // spięcie z dolnym menu
    implementation("androidx.recyclerview:recyclerview:1.3.2")          // wydajne listy
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}