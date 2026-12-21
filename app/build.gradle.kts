import com.android.build.api.artifact.SingleArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Chave de assinatura fixa: vem de variaveis de ambiente (segredos do CI), nunca do repositorio.
val keystorePath = System.getenv("OWNLOFT_KEYSTORE_FILE").orEmpty()
val keystorePassword = System.getenv("OWNLOFT_KEYSTORE_PASSWORD").orEmpty()
val hasReleaseKey = keystorePath.isNotEmpty() && keystorePassword.isNotEmpty()

android {
    namespace = "app.ownloft"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.ownloft"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "2.0.0"
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("ownloft") {
                storeFile = file(keystorePath)
                storePassword = keystorePassword
                keyAlias = "ownloft"
                keyPassword = keystorePassword
            }
        }
    }

    buildTypes {
        debug {
            if (hasReleaseKey) signingConfig = signingConfigs.getByName("ownloft")
        }
        release {
            if (hasReleaseKey) signingConfig = signingConfigs.getByName("ownloft")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.guava)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.androidx.test.core)
}

/**
 * Garante que a aplicacao nunca pede acesso a Internet: falha o build se a
 * permissao INTERNET aparecer no manifesto final (incluindo a vinda de bibliotecas).
 */
abstract class VerifyNoInternetPermissionTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @TaskAction
    fun verify() {
        val manifest = mergedManifest.get().asFile.readText()
        val forbidden = listOf("android.permission.INTERNET\"", "android.permission.ACCESS_NETWORK_STATE\"")
        val found = forbidden.filter { manifest.contains(it) }
        if (found.isNotEmpty()) {
            throw GradleException("Permissoes de rede proibidas no manifesto: $found")
        }
        logger.lifecycle("Ownloft: manifesto sem permissoes de rede.")
    }
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val verify = tasks.register<VerifyNoInternetPermissionTask>("verify${name}NoInternet") {
            mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        }
        tasks.matching { it.name == "assemble$name" }.configureEach { dependsOn(verify) }
    }
}
