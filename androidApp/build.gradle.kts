import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Public address of the Notion Worker (workers/notion). Not a secret.
val NIXURA_WORKER_URL = "https://nixura-notion.nixura-notion-worker.workers.dev"

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    // Reads androidApp/google-services.json (Firebase project config; not in git).
    alias(libs.plugins.googleServices)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.koin.android)
    implementation(libs.koin.compose)

    // Widgets: Compose Color (card shades) and coroutines (refresh scope). Both catalog entries already exist.
    implementation(libs.compose.ui)
    implementation(libs.kotlinx.coroutines.core)

    // Cloud sync while the app is closed.
    implementation(libs.androidx.work.runtime)
    // Google Calendar import: Google Identity Authorization API (calendar.readonly), Android only.
    implementation(libs.play.services.auth)
    // Accounts: Firebase Analytics (on by default, can be turned off in Settings), Google sign-in through Credential Manager, Facebook Login.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.playServices)
    implementation(libs.googleid)
    implementation(libs.facebook.login)
    implementation(libs.play.review.ktx)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "com.adhamelgendy.nixura"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.adhamelgendy.nixura"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 2
        versionName = "1.1"
        // NixUra's server: the Cloudflare Worker in workers/notion (the Notion link). Debug and release use the same
        // one; a local server can still be tried with -PnixuraApiBaseUrl=http://... (cleartext works in debug builds only).
        buildConfigField("String", "NIXURA_API_BASE_URL", "\"${(project.findProperty("nixuraApiBaseUrl") as String?) ?: NIXURA_WORKER_URL}\"")
        // Facebook Login. The app id is public; the client token goes in ~/.gradle/gradle.properties as
        // nixuraFacebookClientToken=... (Meta app > App settings > Advanced). Without it the Facebook button is hidden.
        val facebookAppId = (project.findProperty("nixuraFacebookAppId") as String?) ?: "4746669972267896"
        val facebookClientToken = (project.findProperty("nixuraFacebookClientToken") as String?).orEmpty()
        manifestPlaceholders["facebookAppId"] = facebookAppId
        manifestPlaceholders["facebookClientToken"] = facebookClientToken
        buildConfigField("boolean", "FACEBOOK_ENABLED", facebookClientToken.isNotBlank().toString())
    }
    // Play upload key. The paths and passwords live in ~/.gradle/gradle.properties (never in the repo):
    // nixuraUploadStore, nixuraUploadStorePassword, nixuraUploadKeyAlias, nixuraUploadKeyPassword (docs/PLAY_RELEASE.md).
    // Without them a release build is signed with the debug key: fine for testing R8 on a phone, refused by Play.
    val uploadStore = project.findProperty("nixuraUploadStore") as String?
    signingConfigs {
        if (uploadStore != null) {
            create("upload") {
                storeFile = file(uploadStore)
                storePassword = project.findProperty("nixuraUploadStorePassword") as String?
                keyAlias = project.findProperty("nixuraUploadKeyAlias") as String?
                keyPassword = project.findProperty("nixuraUploadKeyPassword") as String?
            }
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        debug {
            // Pseudo-locales en-XA (accented, longer) and ar-XB (mirrored) in Developer options, to find untranslated
            // Android text and clipping. The app's own text comes from Strings and follows the language they map to.
            isPseudoLocalesEnabled = true
        }
        release {
            // R8: shrinks and optimizes code, removes unused resources. Keep rules in proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("debug")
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
    buildFeatures {
        compose = true
        buildConfig = true
    }
}