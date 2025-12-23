import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.CInteropProcess
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

// 为iOS编译C++源文件的任务（兼容配置缓存）
abstract class CompileNativeTask : DefaultTask() {
    @get:InputFile
    abstract val cppSource: RegularFileProperty

    @get:InputFile
    abstract val headerFile: RegularFileProperty

    @get:OutputFile
    abstract val objectFile: RegularFileProperty

    @get:OutputFile
    abstract val staticLibrary: RegularFileProperty

    @get:Input
    abstract val targetSdk: Property<String>

    @get:Input
    abstract val targetArch: Property<String>

    @TaskAction
    fun compile() {
        val outputDir = objectFile.get().asFile.parentFile
        outputDir.mkdirs()

        // 编译C++到.o文件，使用正确的iOS SDK
        project.exec {
            workingDir = cppSource.get().asFile.parentFile
            commandLine(
                "clang++",
                "-c", cppSource.get().asFile.name,
                "-o", objectFile.get().asFile.absolutePath,
                "-target", "${targetArch.get()}-apple-${targetSdk.get()}",
                "-std=c++17",
                "-fPIC"
            )
        }

        // 创建静态库
        project.exec {
            workingDir = outputDir
            commandLine("ar", "rcs", staticLibrary.get().asFile.name, objectFile.get().asFile.name)
        }
    }
}

// 为iOS真机编译
val compileNativeLibForIosDevice by tasks.registering(CompileNativeTask::class) {
    val srcDir = layout.projectDirectory.dir("src/nativeInterop/cpp")
    val outputDir = layout.buildDirectory.dir("native/ios/device")

    cppSource.set(srcDir.file("native_lib.cpp"))
    headerFile.set(srcDir.file("native_lib.h"))
    objectFile.set(outputDir.map { it.file("native_lib.o") })
    staticLibrary.set(outputDir.map { it.file("libnative_lib.a") })
    targetSdk.set("ios")
    targetArch.set("arm64")
}

// 为iOS模拟器编译
val compileNativeLibForIosSimulator by tasks.registering(CompileNativeTask::class) {
    val srcDir = layout.projectDirectory.dir("src/nativeInterop/cpp")
    val outputDir = layout.buildDirectory.dir("native/ios/simulator")

    cppSource.set(srcDir.file("native_lib.cpp"))
    headerFile.set(srcDir.file("native_lib.h"))
    objectFile.set(outputDir.map { it.file("native_lib.o") })
    staticLibrary.set(outputDir.map { it.file("libnative_lib.a") })
    targetSdk.set("ios-simulator")
    targetArch.set("arm64")
}

// 兼容旧任务名
val compileNativeLibForIos by tasks.registering {
    dependsOn(compileNativeLibForIosDevice, compileNativeLibForIosSimulator)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    // iOS真机目标
    iosArm64().apply {
        binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
        compilations.getByName("main") {
            val native_lib by cinterops.creating {
                definitionFile.set(project.file("src/nativeInterop/cinterop/native_lib.def"))
                includeDirs("src/nativeInterop/cpp")

                // 使用真机编译的静态库
                val libDir = project.file("build/native/ios/device").absolutePath
                extraOpts("-libraryPath", libDir)
            }

            cinterops.all {
                tasks.named(interopProcessingTaskName).configure {
                    dependsOn(compileNativeLibForIosDevice)
                }
            }
        }
    }

    // iOS模拟器目标
    iosSimulatorArm64().apply {
        binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
        compilations.getByName("main") {
            val native_lib by cinterops.creating {
                definitionFile.set(project.file("src/nativeInterop/cinterop/native_lib.def"))
                includeDirs("src/nativeInterop/cpp")

                // 使用模拟器编译的静态库
                val libDir = project.file("build/native/ios/simulator").absolutePath
                extraOpts("-libraryPath", libDir)
            }

            cinterops.all {
                tasks.named(interopProcessingTaskName).configure {
                    dependsOn(compileNativeLibForIosSimulator)
                }
            }
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
        }
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

android {
    namespace = "com.ending0421.kmpnativebridge"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    externalNativeBuild {
        cmake {
            path = file("src/nativeInterop/cpp/CMakeLists.txt")
        }
    }

    defaultConfig {
        applicationId = "com.ending0421.kmpnativebridge"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    debugImplementation(compose.uiTooling)
}

