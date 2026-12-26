import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

abstract class CompileArm64DspTask : DefaultTask() {
    @get:InputDirectory
    abstract val cppSourceDir: DirectoryProperty

    @get:Input
    abstract val sdkRootPath: Property<String>

    @get:Input
    abstract val ndkDirOverride: Property<String>

    @get:OutputDirectory
    abstract val outputJniDir: DirectoryProperty

    private fun elfMachine(file: File): Int? {
        if (!file.isFile) return null
        val hdr = ByteArray(20)
        val read = runCatching { file.inputStream().use { it.read(hdr) } }.getOrDefault(-1)
        if (read < 20) return null
        val isElf = hdr[0] == 0x7F.toByte() &&
            hdr[1] == 'E'.code.toByte() &&
            hdr[2] == 'L'.code.toByte() &&
            hdr[3] == 'F'.code.toByte()
        if (!isElf) return null
        return (hdr[18].toInt() and 0xFF) or ((hdr[19].toInt() and 0xFF) shl 8)
    }

    private fun resolveArm64Toolchain(): Pair<File, File> {
        val sdkDir = sdkRootPath.get().takeIf { it.isNotBlank() }?.let(::File)
        val candidates = buildList {
            ndkDirOverride.get().takeIf { it.isNotBlank() }?.let { add(File(it)) }
            System.getenv("ANDROID_NDK_HOME")?.takeIf { it.isNotBlank() }?.let { add(File(it)) }
            System.getenv("ANDROID_NDK_ROOT")?.takeIf { it.isNotBlank() }?.let { add(File(it)) }
            sdkDir?.resolve("ndk")?.listFiles()
                ?.filter { it.isDirectory }
                ?.sortedByDescending { it.name }
                ?.let { addAll(it) }
            sdkDir?.resolve("ndk-bundle")?.takeIf { it.isDirectory }?.let { add(it) }
        }.distinctBy { it.absolutePath }

        for (ndkDir in candidates) {
            val prebuilts = ndkDir.resolve("toolchains/llvm/prebuilt").listFiles()
                ?.filter { it.isDirectory }
                .orEmpty()
            for (prebuilt in prebuilts) {
                val binDir = prebuilt.resolve("bin")
                val sysroot = prebuilt.resolve("sysroot")
                if (!binDir.isDirectory || !sysroot.isDirectory) continue
                val arm64Clang = binDir.listFiles().orEmpty().firstOrNull { f ->
                    (f.name == "clang" || f.name.startsWith("clang-")) &&
                        !f.name.endsWith(".sh") &&
                        elfMachine(f) == 0xB7
                }
                if (arm64Clang != null) return prebuilt to arm64Clang
            }
        }
        throw GradleException(
            "No ARM64 (aarch64) Android NDK clang binary found under SDK=${sdkDir?.absolutePath}. " +
                "Please install an ARM64 NDK in Android Code Studio."
        )
    }

    private fun execTool(binDir: File, args: List<String>) {
        val pb = ProcessBuilder(args).redirectErrorStream(true)
        pb.environment()["PATH"] = "${binDir.absolutePath}${File.pathSeparator}${System.getenv("PATH").orEmpty()}"
        val proc = pb.start()
        val out = proc.inputStream.bufferedReader().readText()
        val code = proc.waitFor()
        if (code != 0) {
            throw GradleException("Native DSP build command failed (exit $code): ${args.joinToString(" ")}\n$out")
        }
    }

    private fun compilerCommand(candidate: File, fallbackElf: File, fallbackFlags: List<String> = emptyList()): List<String> {
        if (elfMachine(candidate) == 0xB7) return listOf(candidate.absolutePath)
        if (candidate.isFile) {
            val firstLine = runCatching { candidate.bufferedReader().use { it.readLine() } }.getOrNull().orEmpty()
            if (firstLine.startsWith("#!")) {
                val interp = firstLine.removePrefix("#!").trim().substringBefore(' ')
                return if (File(interp).isFile) {
                    listOf(candidate.absolutePath)
                } else {
                    listOf("/system/bin/sh", candidate.absolutePath)
                }
            }
        }
        return listOf(fallbackElf.absolutePath) + fallbackFlags
    }

    @TaskAction
    fun compile() {
        val (prebuiltDir, arm64ClangElf) = resolveArm64Toolchain()
        val binDir = prebuiltDir.resolve("bin")
        val sysroot = prebuiltDir.resolve("sysroot").absolutePath
        val cPrefix = compilerCommand(binDir.resolve("clang"), arm64ClangElf)
        val cxxPrefix = compilerCommand(binDir.resolve("clang++"), arm64ClangElf, listOf("--driver-mode=g++"))

        val srcDir = cppSourceDir.get().asFile
        val objDir = temporaryDir.resolve("objs").apply { deleteRecursively(); mkdirs() }
        val outAbiDir = outputJniDir.get().asFile.resolve("arm64-v8a").apply { deleteRecursively(); mkdirs() }
        val outSo = outAbiDir.resolve("libworshiphim_dsp.so")

        val commonFlags = listOf(
            "--target=aarch64-none-linux-android26",
            "--sysroot=$sysroot",
            "-DANDROID",
            "-I${srcDir.absolutePath}",
            "-I${srcDir.resolve("kissfft").absolutePath}",
            "-fdata-sections",
            "-ffunction-sections",
            "-funwind-tables",
            "-fstack-protector-strong",
            "-no-canonical-prefixes",
            "-fPIC",
            "-O3",
            "-ffast-math"
        )

        val cSources = listOf(
            srcDir.resolve("kissfft/kiss_fft.c") to objDir.resolve("kiss_fft.o"),
            srcDir.resolve("kissfft/kiss_fftr.c") to objDir.resolve("kiss_fftr.o")
        )
        val cppSources = listOf(
            srcDir.resolve("StftProcessor.cpp") to objDir.resolve("StftProcessor.o"),
            srcDir.resolve("native-lib.cpp") to objDir.resolve("native-lib.o")
        )

        for ((src, obj) in cSources) {
            execTool(binDir, cPrefix + commonFlags + listOf("-c", src.absolutePath, "-o", obj.absolutePath))
        }
        for ((src, obj) in cppSources) {
            execTool(binDir, cxxPrefix + commonFlags + listOf("-std=c++17", "-c", src.absolutePath, "-o", obj.absolutePath))
        }

        val allObjs = (cSources + cppSources).map { it.second.absolutePath }
        execTool(
            binDir,
            cxxPrefix + listOf(
                "--target=aarch64-none-linux-android26",
                "--sysroot=$sysroot",
                "-fuse-ld=lld",
                "-shared",
                "-Wl,-soname,libworshiphim_dsp.so",
                "-Wl,--gc-sections",
                "-Wl,-z,max-page-size=16384",
                "-static-libstdc++"
            ) + allObjs + listOf("-llog", "-lm", "-o", outSo.absolutePath)
        )
    }
}

val hostArch = System.getProperty("os.arch").orEmpty().lowercase()
val isArm64Host = hostArch == "aarch64" || hostArch == "arm64"

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}
val detectedSdkRootDir: File? = if (isArm64Host) {
    listOfNotNull(
        localProps.getProperty("sdk.dir"),
        System.getenv("ANDROID_SDK_ROOT"),
        System.getenv("ANDROID_HOME"),
        "/data/user/0/com.tom.rv2ide/files/home/android-sdk",
        "/data/data/com.tom.rv2ide/files/home/android-sdk"
    ).map(::File).firstOrNull { it.isDirectory }
} else null

val detectedArm64NdkDir: File? = if (isArm64Host) {
    buildList {
        localProps.getProperty("ndk.dir")?.takeIf { it.isNotBlank() }?.let { add(File(it)) }
        System.getenv("ANDROID_NDK_HOME")?.takeIf { it.isNotBlank() }?.let { add(File(it)) }
        detectedSdkRootDir?.resolve("ndk")?.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedByDescending { it.name }
            ?.let { addAll(it) }
    }.firstOrNull { ndkDir ->
        ndkDir.resolve("toolchains/llvm/prebuilt").listFiles().orEmpty().any { prebuilt ->
            val stripBin = prebuilt.resolve("bin/llvm-strip")
            val hdr = ByteArray(20)
            val n = if (stripBin.isFile) {
                runCatching { stripBin.inputStream().use { it.read(hdr) } }.getOrDefault(-1)
            } else -1
            n >= 20 &&
                hdr[0] == 0x7F.toByte() &&
                hdr[1] == 'E'.code.toByte() &&
                hdr[2] == 'L'.code.toByte() &&
                hdr[3] == 'F'.code.toByte() &&
                (((hdr[18].toInt() and 0xFF) or ((hdr[19].toInt() and 0xFF) shl 8)) == 0xB7)
        }
    }
} else null

android {
    namespace = "com.casipong.worshiphim.music"
    compileSdk = 36
    if (detectedArm64NdkDir != null) {
        ndkPath = detectedArm64NdkDir.absolutePath
    }

    val jamendoClientId = localProps.getProperty("JAMENDO_CLIENT_ID")
        ?: System.getenv("JAMENDO_CLIENT_ID")
        ?: ""
    // Read HF_TOKEN strictly from local.properties for local Debug builds ONLY (never embedded in Release APKs).
    val debugOnlyHfToken = localProps.getProperty("HF_TOKEN", "").trim()
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")

    defaultConfig {
        applicationId = "com.casipong.worshiphim.music"
        minSdk = 26
        targetSdk = 35
        versionCode = 9
        versionName = "4.0.0.1"

        buildConfigField("String", "JAMENDO_CLIENT_ID", "\"$jamendoClientId\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    signingConfigs {
        create("release") {
            val keystoreFile = System.getenv("KEYSTORE_FILE")
                ?.takeIf { it.isNotBlank() }
                ?.let { file(it) }
            if (keystoreFile != null && keystoreFile.isFile) {
                storeFile = keystoreFile
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            buildConfigField("String", "HF_TOKEN", "\"$debugOnlyHfToken\"")
        }
        release {
            isMinifyEnabled = false
            buildConfigField("String", "HF_TOKEN", "\"\"")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val releaseSigning = signingConfigs.getByName("release")
            if (releaseSigning.storeFile != null) {
                signingConfig = releaseSigning
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    if (!isArm64Host) {
        externalNativeBuild {
            cmake {
                path = file("src/main/cpp/CMakeLists.txt")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = false
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget("17"))
        }
    }
}

if (isArm64Host) {
    androidComponents {
        onVariants { variant ->
            val taskName = "compile${variant.name.replaceFirstChar { it.uppercase() }}Arm64Dsp"
            val dspTask = tasks.register<CompileArm64DspTask>(taskName) {
                cppSourceDir.set(layout.projectDirectory.dir("src/main/cpp"))
                sdkRootPath.set(detectedSdkRootDir?.absolutePath.orEmpty())
                ndkDirOverride.set(localProps.getProperty("ndk.dir").orEmpty())
            }
            variant.sources.jniLibs?.addGeneratedSourceDirectory(
                dspTask,
                CompileArm64DspTask::outputJniDir
            )
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.fletchmckee.liquid)
    implementation(libs.zxing.core)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.datasource.okhttp)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui.compose)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.ktor.client.android)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.ktor3)

    implementation(libs.newpipe.extractor)
    implementation(libs.okhttp)
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.27.0")
}
