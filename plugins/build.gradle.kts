import org.gradle.api.GradleException
import java.io.File

plugins {
    id("base")
}

val isWindows = System.getProperty("os.name").lowercase().contains("win")

fun findExecutableOnPath(name: String): File? {
    val pathEnv = System.getenv("PATH") ?: return null
    val candidates = if (isWindows && !name.endsWith(".exe", ignoreCase = true)) listOf("$name.exe", name) else listOf(name)
    for (dir in pathEnv.split(File.pathSeparator)) {
        if (dir.isBlank()) continue
        for (candidate in candidates) {
            val file = File(dir, candidate)
            if (file.isFile && file.canExecute()) return file
        }
    }
    return null
}

fun findVisualStudioTool(relativePath: String): File? {
    if (!isWindows) return null
    val programFilesX86 = System.getenv("ProgramFiles(x86)") ?: return null
    val vswhere = File(programFilesX86, "Microsoft Visual Studio/Installer/vswhere.exe")
    if (!vswhere.isFile) return null
    val installPath =
        runCatching {
            providers
                .exec {
                    commandLine(vswhere.absolutePath, "-latest", "-property", "installationPath")
                    isIgnoreExitValue = true
                }.standardOutput.asText.get()
                .trim()
        }.getOrNull()
    return if (installPath.isNullOrBlank()) null else File(installPath, relativePath).takeIf { it.isFile }
}

val cmakeExecutable: File? =
    (providers.gradleProperty("cmakePath").orNull ?: providers.environmentVariable("CMAKE_EXECUTABLE").orNull)
        ?.let(::File)
        ?.takeIf(File::isFile)
        ?: findExecutableOnPath("cmake")
        ?: findVisualStudioTool("Common7/IDE/CommonExtensions/Microsoft/CMake/CMake/bin/cmake.exe")

val ctestExecutable: File? =
    cmakeExecutable?.parentFile?.resolve(if (isWindows) "ctest.exe" else "ctest")?.takeIf(File::isFile)
        ?: findExecutableOnPath("ctest")

val asaApiDir: String? =
    providers.gradleProperty("asaApiDir").orNull
        ?: providers.environmentVariable("ASA_API_DIR").orNull

val cmakeBuildDir = layout.buildDirectory.dir("cmake")
val cmakeConfig = providers.gradleProperty("cmakeConfig").orElse("Release")

val configurePlugin =
    tasks.register<Exec>("configurePlugin") {
        group = "build"
        description = "Configure the C++ AsaApi plugin project with CMake."

        val cmake = cmakeExecutable
        doFirst {
            if (cmake == null) {
                throw GradleException("CMake not found. Install CMake or Visual Studio C++ CMake tools, or pass -PcmakePath=<path>.")
            }
        }

        inputs.file(layout.projectDirectory.file("CMakeLists.txt"))
        outputs.dir(cmakeBuildDir)

        val args =
            mutableListOf(
                cmake?.absolutePath ?: "cmake",
                "-S",
                layout.projectDirectory.asFile.absolutePath,
                "-B",
                cmakeBuildDir.get().asFile.absolutePath,
            )
        if (isWindows) {
            args += listOf("-A", "x64")
        }
        if (!asaApiDir.isNullOrBlank()) {
            args += "-DASA_API_DIR=$asaApiDir"
        }
        commandLine(args)
    }

val buildPlugin =
    tasks.register<Exec>("buildPlugin") {
        group = "build"
        description = "Build the C++ AsaApi plugin targets with CMake."
        dependsOn(configurePlugin)

        val cmake = cmakeExecutable
        commandLine(
            cmake?.absolutePath ?: "cmake",
            "--build",
            cmakeBuildDir.get().asFile.absolutePath,
            "--config",
            cmakeConfig.get(),
        )
    }

val testPlugin =
    tasks.register<Exec>("testPlugin") {
        group = "verification"
        description = "Run CTest unit tests for aasm_rcon_core."
        dependsOn(buildPlugin)

        val ctest = ctestExecutable
        doFirst {
            if (ctest == null) {
                throw GradleException("CTest not found alongside CMake.")
            }
        }
        commandLine(
            ctest?.absolutePath ?: "ctest",
            "--test-dir",
            cmakeBuildDir.get().asFile.absolutePath,
            "-C",
            cmakeConfig.get(),
            "--output-on-failure",
        )
    }

if (cmakeExecutable != null) {
    tasks.named("assemble") {
        dependsOn(buildPlugin)
    }
    tasks.named("check") {
        dependsOn(testPlugin)
    }
}
