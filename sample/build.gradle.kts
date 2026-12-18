import org.jetbrains.kotlin.gradle.dsl.JvmTarget

import org.gradle.api.tasks.Copy

plugins {
    kotlin("multiplatform")
    kotlin("native.cocoapods")
    kotlin("plugin.compose")
    id("com.android.application")
    id("org.jetbrains.compose")
    id("com.google.devtools.ksp") version "2.3.15"
}

apply(from = rootProject.file("gradle/sample-build-info.gradle.kts"))

// Version comes from gradle.properties; see the note there.
val kuiklyVersion = "${providers.gradleProperty("KUIKLY_VERSION").get()}-${providers.gradleProperty("KUIKLY_KOTLIN").get()}"

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_1_8)
        }
    }

    // iOS targets
    js {
        outputModuleName.set("gearui_sample")
        browser {
            webpackTask {
                mainOutputFileName.set("gearui_sample.js")
            }
            commonWebpackConfig {
                // 只导出入口函数，不挂全局对象（与官方 demo 一致）
                output?.library = null
                devtool = "source-map"
            }
        }
        binaries.executable()
    }

    iosX64()
    iosArm64()
    iosSimulatorArm64()

    cocoapods {
        summary = "GearUI-KuiklyUI Sample - GearUI Component Demo"
        homepage = "https://github.com/gearui/gearui-kit"
        version = "1.0"
        ios.deploymentTarget = "15.0"
        podfile = project.file("iosApp/Podfile")
        framework {
            baseName = "GearUISample"
            isStatic = true
        }
    }

    sourceSets {
        val commonMain by getting {
            kotlin.srcDir(tasks.named("generateSampleBuildInfo"))
            dependencies {
                // GearUI Component Library
                implementation(project(":gearui-kit"))

                // KuiklyUI Core（用于 @Page 注解和 ComposeContainer）
                implementation("com.tencent.kuikly-open:core:$kuiklyVersion")
                implementation("com.tencent.kuikly-open:core-annotations:$kuiklyVersion")

                // Compose runtime
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material)
                implementation(compose.ui)
            }
        }

        androidMain.dependencies {
            // KuiklyUI Android 渲染支持
            implementation("com.tencent.kuikly-open:core-render-android:$kuiklyVersion")
            implementation("androidx.appcompat:appcompat:1.7.1")
        }

        val iosX64Main by getting
        val iosArm64Main by getting
        val iosSimulatorArm64Main by getting
        val iosMain by creating {
            dependsOn(commonMain)
            iosX64Main.dependsOn(this)
            iosArm64Main.dependsOn(this)
            iosSimulatorArm64Main.dependsOn(this)
        }
    }
}

android {
    namespace = "com.gearui.kit.sample"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.gearui.kit.sample"
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
        // For scripts/perf only: release's code, installable. A debuggable build runs
        // with ART optimisations off and measures the debugger, not the kit.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            matchingFallbacks += listOf("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    buildFeatures {
        compose = true
    }

    // Configure assets directory for cross-platform assets
    sourceSets {
        named("main") {
            assets.srcDirs("src/commonMain/assets")
        }
    }
}

// KSP 配置
dependencies {
    add("kspJs", "com.tencent.kuikly-open:core-ksp:$kuiklyVersion")
    add("kspAndroid", "com.tencent.kuikly-open:core-ksp:$kuiklyVersion")
    add("kspIosX64", "com.tencent.kuikly-open:core-ksp:$kuiklyVersion")
    add("kspIosArm64", "com.tencent.kuikly-open:core-ksp:$kuiklyVersion")
    add("kspIosSimulatorArm64", "com.tencent.kuikly-open:core-ksp:$kuiklyVersion")
}

val syncSharedAssetsToPodResources by tasks.registering(Copy::class) {
    // GearUI's icons are code (drawn vectors); only the sample's own images are assets.
    from(projectDir.resolve("src/commonMain/assets"))
    into(layout.buildDirectory.dir("compose/cocoapods/compose-resources"))
}

tasks.matching { it.name == "syncFramework" }.configureEach {
    finalizedBy(syncSharedAssetsToPodResources)
}

apply(from = rootProject.file("gradle/compose-js/compat.gradle"))
