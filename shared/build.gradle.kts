import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.plugins.ExtensionAware
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("kotlinx-serialization")
}

val platform = providers.gradleProperty("alkitabPlatform").orNull

if (platform != "ios") {
    apply(plugin = "com.android.kotlin.multiplatform.library")
}

kotlin {
    if (platform != "ios") {
        (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
            namespace = "com.alkitab.shared"
            compileSdk = 37
            minSdk = 24
            compilerOptions.jvmTarget.set(JvmTarget.JVM_17)

            withHostTestBuilder {}.configure {}
        }
    }

    if (platform != "android" && System.getProperty("os.name").startsWith("Mac", ignoreCase = true)) {
        listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
            target.binaries.framework {
                baseName = "AlKitab"
                isStatic = true
            }
        }
    }

    if (platform != "ios") {
        jvm {
            compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
            implementation(libs.kotlinxSerialization)
        }
        findByName("jvmTest")?.resources?.srcDir("assets")
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
