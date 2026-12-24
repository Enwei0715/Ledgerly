plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// CI 以 GITHUB_RUN_NUMBER 當作版本號，讓每次建置都能被 App 內更新偵測到
val buildNumber = (System.getenv("BUILD_NUMBER") ?: System.getenv("GITHUB_RUN_NUMBER"))?.toIntOrNull() ?: 1
// 版本號規則見 version.properties：顯示給使用者的是「主.次.修訂」，修訂號從 1 起算
val versionLines = rootProject.file("version.properties").takeIf { it.exists() }?.readLines().orEmpty()
fun versionProp(key: String): String? = versionLines.firstOrNull { it.startsWith("$key=") }?.substringAfter('=')?.trim()
val appVersionName = "${versionProp("versionMajorMinor") ?: "2.2"}.${(buildNumber - (versionProp("patchBase")?.toIntOrNull() ?: 0)).coerceAtLeast(0)}"

android {
    namespace = "com.enwei.ledgerly"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.enwei.ledgerly"
        minSdk = 26
        targetSdk = 35
        versionCode = buildNumber
        versionName = appVersionName
        buildConfigField("String", "UPDATE_REPO", "\"Enwei0715/Ledgerly\"")
        // 帳理共用伺服器（公開新聞資料，只下載）
        buildConfigField("String", "FEED_BASE", "\"https://data.enwei.org/\"")
        buildConfigField("String", "API_BASE", "\"https://api.enwei.org/\"")
        // 內建的地點查詢金鑰：只由 CI 的 Secrets 帶入，原始碼裡沒有；沒設定時是空字串（功能自動關閉）
        buildConfigField("String", "PLACES_KEY", "\"${System.getenv("PLACES_API_KEY").orEmpty()}\"")
        buildConfigField("String", "MAPBOX_TOKEN", "\"${System.getenv("MAPBOX_TOKEN").orEmpty()}\"")
        // 好友與共用帳（Firebase，用 REST 呼叫）：設定從 google-services.json 讀出（CI 由 Secrets 寫入，不進版本庫）；沒有檔案時功能顯示「未設定」
        val fb = firebaseConfig()
        buildConfigField("String", "FB_API_KEY", "\"${fb["apiKey"].orEmpty()}\"")
        buildConfigField("String", "FB_PROJECT", "\"${fb["project"].orEmpty()}\"")
        buildConfigField("String", "FB_WEB_CLIENT", "\"${fb["webClient"].orEmpty()}\"")
    }

    // 固定簽章：每次更新的 APK 都用同一把金鑰，才能直接覆蓋安裝、保留資料。
    // 金鑰由 CI 從 GitHub Secrets 或草稿 Release「signing-key」還原（見 README），不放進版本庫。
    val keystore = file(System.getenv("KEYSTORE_FILE") ?: "release.jks")
    val hasKeystore = keystore.exists() && !System.getenv("KEYSTORE_PASSWORD").isNullOrBlank()
    signingConfigs {
        if (hasKeystore) create("release") {
            storeFile = keystore
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: "moneymanager"
            keyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotBlank() } ?: System.getenv("KEYSTORE_PASSWORD")
        }
    }

    // 兩種發佈方式：github（APK，App 內更新）與 play（上架 Google Play，更新交給 Play，不含自行下載更新的功能）
    flavorDimensions += "dist"
    productFlavors {
        create("github") {
            dimension = "dist"
            buildConfigField("Boolean", "SELF_UPDATE", "true")
            // 讀取銀行／支付通知自動記帳（含解除通知隱藏、背景定位）：只有 GitHub 版有，程式放在 src/github
            buildConfigField("Boolean", "NOTIF_IMPORT", "true")
            // 贊助連結（只在 GitHub 版顯示；空字串＝不顯示）
            buildConfigField("String", "SPONSOR_URL", "\"\"")
            ndk {
                abiFilters += listOf("arm64-v8a")
            }
        }
        create("play") {
            dimension = "dist"
            // Play 版的版本號獨立計算（version.properties 的 playVersion）；versionCode 仍是建置編號
            versionName = versionProp("playVersion") ?: "1.0.0"
            buildConfigField("Boolean", "SELF_UPDATE", "false")
            buildConfigField("Boolean", "NOTIF_IMPORT", "false")
            // Play 版不放外部贊助連結（Play 付款政策）
            buildConfigField("String", "SPONSOR_URL", "\"\"")
        }
    }

    buildTypes {
        debug {
            // 手機上已有正式版時，用 -Pledgerly.dev 建出可並存的測試版（不同套件名，不影響正式版資料）
            if (project.hasProperty("ledgerly.dev")) {
                applicationIdSuffix = ".dev"
                versionNameSuffix = "-dev"
            }
        }
    }
    // 測試版改名「帳理 測試」，和正式版分得出來
    if (project.hasProperty("ledgerly.dev")) {
        sourceSets.getByName("debug").res.srcDir("src/devLabel/res")
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (hasKeystore) signingConfigs.getByName("release") else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-opt-in=androidx.compose.material3.ExperimentalMaterial3Api")
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // BouncyCastle 只用來產生配對憑證：不需要它附帶的訊息檔與後量子演算法資料
        resources.excludes += "/org/bouncycastle/**"
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":core"))
    // Google 登入（Credential Manager），換到的 ID token 交給 Firebase Auth REST
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    // Google 雲端備份：要求 drive.appdata 權限（AuthorizationClient）
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.ui.text.google.fonts)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation("androidx.graphics:graphics-path:1.1.0")
    // 安裝時依 baseline-prof.txt 預先編譯常用程式（GitHub 直接安裝的 APK 也有效），加快啟動與捲動
    implementation(libs.androidx.profileinstaller)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation("net.zetetic:sqlcipher-android:4.17.0")
    implementation("androidx.sqlite:sqlite-ktx:2.4.0")
    implementation(libs.work.runtime)
    implementation(libs.okhttp)
    // OpenFreeMap vector tiles + 3D buildings (OpenGL ES backend for broad Android compatibility & TextureView Compose support; 12.3.1 matches Kotlin 2.0.x)
    implementation("org.maplibre.gl:android-sdk-opengl:12.3.1")
    // 用手機自己的無線偵錯解除通知隱藏：只有 GitHub 版，不可放進 Play 版
    "githubImplementation"("com.github.MuntashirAkon:libadb-android:3.1.1")
    "githubImplementation"("org.conscrypt:conscrypt-android:2.10.0")
    "githubImplementation"("org.bouncycastle:bcpkix-jdk15to18:1.81")
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)
    "githubImplementation"("com.microsoft.onnxruntime:onnxruntime-android:1.24.3")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    testImplementation(libs.junit)
    // 往來與好友同步：在電腦上用真的資料庫跑整個流程
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:${libs.versions.coroutines.get()}")
}


/** 讀 app/google-services.json：API key、專案 ID、Web client ID（Google 登入用，client_type 3）。 */
@Suppress("UNCHECKED_CAST")
fun firebaseConfig(): Map<String, String> {
    val f = file("google-services.json")
    if (!f.exists()) return emptyMap()
    return runCatching {
        val j = groovy.json.JsonSlurper().parse(f) as Map<String, Any?>
        val project = (j["project_info"] as Map<String, Any?>)["project_id"]?.toString().orEmpty()
        val clients = j["client"] as List<Map<String, Any?>>
        val c = clients.firstOrNull { ((it["client_info"] as Map<String, Any?>)["android_client_info"] as Map<String, Any?>)["package_name"] == "com.enwei.ledgerly" }
            ?: clients.first()
        val key = (c["api_key"] as List<Map<String, Any?>>).first()["current_key"]?.toString().orEmpty()
        val oauth = (c["oauth_client"] as? List<Map<String, Any?>>).orEmpty() +
            (((c["services"] as? Map<String, Any?>)?.get("appinvite_service") as? Map<String, Any?>)?.get("other_platform_oauth_client") as? List<Map<String, Any?>>).orEmpty()
        val web = oauth.firstOrNull { it["client_type"].toString() == "3" }?.get("client_id")?.toString().orEmpty()
        mapOf("apiKey" to key, "project" to project, "webClient" to web)
    }.getOrDefault(emptyMap())
}

// 電腦上的單元測試載不了 Android 版 Conscrypt 的原生程式庫（只有 GitHub 版的無線解鎖會用到）；改由 Robolectric 自帶的版本處理
configurations.matching { it.name.startsWith("github") && it.name.endsWith("UnitTestRuntimeClasspath") }.configureEach {
    exclude(group = "org.conscrypt", module = "conscrypt-android")
}
