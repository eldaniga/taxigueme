plugins {
    alias(libs.plugins.android.application)
    // Lee app/google-services.json y conecta la app con el proyecto Firebase
    alias(libs.plugins.google.services)
    // Lee MAPS_API_KEY de secrets.properties y la pone en el manifiesto
    alias(libs.plugins.secrets)
}

android {
    namespace = "com.example.taxigueme"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.example.taxigueme"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // MVVM: ViewModel (sobrevive a giros de pantalla) y LiveData (datos observables)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)

    // Firebase (sesiones 5 y 6): la BoM coordina las versiones de cada SDK
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)       // Registro e inicio de sesión
    implementation(libs.firebase.firestore)  // Base de datos en tiempo real
    implementation(libs.firebase.analytics)  // Eventos de uso (sin datos personales)
    implementation(libs.firebase.messaging)  // Notificaciones push (FCM)

    // Google Maps (sesión 8): SupportMapFragment, marcadores y polilíneas
    implementation(libs.play.services.maps)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}

// Sesión 8: la clave real va en secrets.properties (fuera de Git). Si no existe,
// se usa local.defaults.properties, que solo tiene un marcador para poder compilar.
secrets {
    propertiesFileName = "secrets.properties"
    defaultPropertiesFileName = "local.defaults.properties"
}

// Mostrar el detalle de las APIs obsoletas al compilar
tasks.withType<JavaCompile>().configureEach {
    options.compilerArgs.add("-Xlint:deprecation")
}
