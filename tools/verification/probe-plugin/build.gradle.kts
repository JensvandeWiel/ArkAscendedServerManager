import java.io.File
import java.net.URI
import java.util.zip.ZipFile

plugins {
    base
}

group = "eu.wynq.arkascendedservermanager"
version = "0.1.0"

val asaApiVersion = providers.gradleProperty("asaApiVersion").orElse("2.11").get()
val pluginName = "AasmVerificationProbe"
val projectDirFile: File = projectDir
val depsDir = File(projectDirFile, ".deps")

val localSourceDir: File? = providers.gradleProperty("asaApiSourceDir").orNull?.let { File(it) }
val localLibFile: File? = providers.gradleProperty("asaApiLib").orNull?.let { File(it) }

fun findHeadersDir(root: File): File? {
    val candidates = listOf(
        File(root, "AsaApi/Core/Public"),
        File(root, "Core/Public"),
        root,
    )
    return candidates.firstOrNull { File(it, "API/ARK/Ark.h").isFile }
}

val headersDir: File = localSourceDir?.let { root ->
    findHeadersDir(root) ?: error("AsaApi headers (API/ARK/Ark.h) not found under $root")
} ?: File(depsDir, "asaapi-src/AsaApi-$asaApiVersion/AsaApi/Core/Public")

val releaseDir = File(depsDir, "asaapi-release-$asaApiVersion")
val asaApiLib: File = localLibFile ?: File(releaseDir, "Lib/AsaApi.lib")
val shimDir = File(depsDir, "shim")

val outputDir = layout.buildDirectory.dir("plugin/$pluginName")
val pluginDll = outputDir.map { it.file("$pluginName.dll") }

fun downloadIfMissing(url: String, destination: File) {
    if (destination.isFile) return
    destination.parentFile.mkdirs()
    println("Downloading $url")
    URI(url).toURL().openStream().use { input ->
        destination.outputStream().use { output -> input.copyTo(output) }
    }
}

fun extractZip(zipFile: File, destination: File, entryFilter: (String) -> Boolean = { true }) {
    destination.mkdirs()
    val canonicalDestination = destination.canonicalFile
    ZipFile(zipFile).use { zip ->
        zip.entries().asSequence().filter { !it.isDirectory && entryFilter(it.name) }.forEach { entry ->
            val target = File(destination, entry.name).canonicalFile
            require(target.startsWith(canonicalDestination)) { "Zip entry escapes destination: ${entry.name}" }
            target.parentFile.mkdirs()
            zip.getInputStream(entry).use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
        }
    }
}

val prepareAsaApi = tasks.register("prepareAsaApi") {
    group = "build"
    description = "Download/extract AsaApi $asaApiVersion headers and AsaApi.lib into .deps and prepare the fmt shim."

    doLast {
        depsDir.mkdirs()
        val fmtShimDir = File(shimDir, "fmt")
        fmtShimDir.mkdirs()
        File(fmtShimDir, "format.h").writeText("#include \"Logger/spdlog/fmt/bundled/format.h\"\n")

        if (localSourceDir == null) {
            val sourceZip = File(depsDir, "AsaApi-$asaApiVersion-src.zip")
            if (!File(headersDir, "API/ARK/Ark.h").isFile) {
                downloadIfMissing(
                    "https://github.com/ArkServerApi/AsaApi/archive/refs/tags/$asaApiVersion.zip",
                    sourceZip,
                )
                extractZip(sourceZip, File(depsDir, "asaapi-src"))
            }
            check(File(headersDir, "API/ARK/Ark.h").isFile) {
                "AsaApi headers not found at $headersDir after extraction"
            }
        }

        if (localLibFile == null) {
            if (!asaApiLib.isFile) {
                val releaseZip = File(depsDir, "AsaApi_$asaApiVersion.zip")
                downloadIfMissing(
                    "https://github.com/ArkServerApi/AsaApi/releases/download/$asaApiVersion/AsaApi_$asaApiVersion.zip",
                    releaseZip,
                )
                extractZip(releaseZip, releaseDir) { entry -> entry.startsWith("Lib/") }
            }
            check(asaApiLib.isFile) { "AsaApi.lib not found at $asaApiLib after extraction" }
        }
    }
}

val nativeFieldClasses = listOf(
    "game_mode" to "AShooterGameMode",
    "game_state" to "AShooterGameState",
    "game_user_settings" to "UShooterGameUserSettings",
    "game_settings_data" to "UPrimalGameSettingsData",
)
val nativeFieldManifest = layout.buildDirectory.file("generated/AasmNativeFields.inc")

val generateNativeFieldManifest = tasks.register("generateNativeFieldManifest") {
    group = "build"
    description = "Generate the generic native field manifest from the AsaApi headers."
    dependsOn(prepareAsaApi)

    val headerFiles = nativeFieldClasses.map { (_, className) ->
        File(headersDir, "API/ARK/$className.h")
    }
    inputs.files(headerFiles)
    inputs.property("asaApiVersion", asaApiVersion)
    outputs.file(nativeFieldManifest)

    doLast {
        val accessorRegex = Regex(
            """^\s*(.+?)&?\s+(\w+)Field\(\)\s*\{\s*return \*GetNativePointerField<\s*(.+?)\s*>\(this,\s*"([^"]+)"\);\s*\}""",
        )
        val arrayRegex = Regex("""FieldArray<\s*([^,]+?)\s*,\s*(\d+)\s*>""")
        val scalarTypes = mapOf(
            "bool" to "BoolProperty",
            "int" to "IntProperty",
            "float" to "FloatProperty",
            "double" to "DoubleProperty",
            "unsigned int" to "UInt32Property",
            "__int64" to "Int64Property",
        )
        val arrayElementTypes = mapOf(
            "bool" to "BoolProperty",
            "int" to "IntProperty",
            "float" to "FloatProperty",
            "double" to "DoubleProperty",
            "unsigned int" to "UInt32Property",
            "__int64" to "Int64Property",
            "unsigned char" to "ByteProperty",
        )

        val lines = mutableListOf(
            "// Generated from AsaApi $asaApiVersion headers by :generateNativeFieldManifest.",
            "// Do not edit by hand.",
            "static const NativeFieldDescriptor kNativeFields[] = {",
        )
        for ((label, className) in nativeFieldClasses) {
            val header = File(headersDir, "API/ARK/$className.h")
            check(header.isFile) { "AsaApi header not found: $header" }
            val headerLines = header.readLines(Charsets.UTF_8)
            headerLines.forEach { rawLine ->
                val line = rawLine.trim()
                val match = accessorRegex.find(line) ?: return@forEach
                val rawType = match.groupValues[3]
                val key = match.groupValues[4]
                val type = rawType.trim().removeSuffix("*").trim()
                val fieldName = key.substringAfter("$className.", missingDelimiterValue = "")
                if (fieldName.isEmpty()) return@forEach
                val arrayMatch = arrayRegex.matchEntire(type)
                val (propertyType, arrayDim) = when {
                    arrayMatch != null -> {
                        val (elementType, dim) = arrayMatch.destructured
                        val mapped = arrayElementTypes[elementType.trim()] ?: return@forEach
                        mapped to dim.toInt()
                    }
                    scalarTypes.containsKey(type) -> scalarTypes.getValue(type) to 1
                    else -> return@forEach
                }
                val escapedLabel = label.replace("\\", "\\\\").replace("\"", "\\\"")
                val escapedClass = className.replace("\\", "\\\\").replace("\"", "\\\"")
                val escapedField = fieldName.replace("\\", "\\\\").replace("\"", "\\\"")
                val escapedKey = key.replace("\\", "\\\\").replace("\"", "\\\"")
                lines += """    { "$escapedLabel", "$escapedClass", "$escapedField", "$propertyType", $arrayDim, "$escapedKey" },"""
            }
        }
        lines += "};"
        val output = nativeFieldManifest.get().asFile
        output.parentFile.mkdirs()
        output.writeText(lines.joinToString("\n") + "\n")
        println("Generated ${output.absolutePath} with ${lines.size - 4} native fields")
    }
}

val buildProbePlugin = tasks.register("buildProbePlugin") {
    group = "build"
    description = "Build $pluginName.dll against AsaApi $asaApiVersion with MSVC."
    dependsOn(prepareAsaApi, generateNativeFieldManifest)

    inputs.file(File(projectDirFile, "src/ProbePlugin.cpp"))
    inputs.file(File(projectDirFile, "PluginInfo.json"))
    inputs.file(nativeFieldManifest)
    inputs.property("asaApiVersion", asaApiVersion)
    outputs.file(pluginDll)

    doLast {
        if (!System.getProperty("os.name").contains("Windows", ignoreCase = true)) {
            error("The ASA verification probe currently builds on Windows with MSVC only.")
        }

        val vswhere = File("${System.getenv("ProgramFiles(x86)")}\\Microsoft Visual Studio\\Installer\\vswhere.exe")
        check(vswhere.isFile) {
            "vswhere.exe not found; install Visual Studio with the Desktop development with C++ workload."
        }
        val vswhereProcess = ProcessBuilder(
            vswhere.absolutePath,
            "-latest",
            "-products",
            "*",
            "-requires",
            "Microsoft.VisualStudio.Component.VC.Tools.x86.x64",
            "-property",
            "installationPath",
        ).redirectErrorStream(true).start()
        val vsPath = vswhereProcess.inputStream.bufferedReader().readText().trim()
        check(vswhereProcess.waitFor() == 0 && vsPath.isNotBlank()) {
            "No Visual Studio C++ toolchain installation found."
        }
        val vcvars = File(vsPath, "VC/Auxiliary/Build/vcvars64.bat")
        check(vcvars.isFile) { "vcvars64.bat not found at $vcvars" }

        val outDir = outputDir.get().asFile
        outDir.mkdirs()
        val compileDir = layout.buildDirectory.dir("obj/$pluginName").get().asFile
        compileDir.mkdirs()
        outDir.listFiles()?.filter { it.extension in setOf("obj", "lib", "exp", "pdb") }?.forEach { it.delete() }
        val source = File(projectDirFile, "src/ProbePlugin.cpp")
        val dll = pluginDll.get().asFile
        val command = buildString {
            append("call \"${vcvars.absolutePath}\" >nul && ")
            append("cl /nologo /std:c++20 /EHsc /MD /O2 /LD /DNDEBUG /D_WINDOWS /D_USRDLL ")
            append("/DUNICODE /D_UNICODE /DPROJECT_NAME=\"$pluginName\" ")
            append("/I\"${headersDir.absolutePath}\" ")
            append("/I\"${File(headersDir, "API/UE").absolutePath}\" ")
            append("/I\"${shimDir.absolutePath}\" ")
            append("/I\"${nativeFieldManifest.get().asFile.parentFile.absolutePath}\" ")
            append("\"${source.absolutePath}\" ")
            append("/Fe:\"${dll.absolutePath}\" ")
            append("/link /LIBPATH:\"${asaApiLib.parentFile.absolutePath}\" AsaApi.lib")
        }
        val process = ProcessBuilder("cmd.exe", "/c", command)
            .directory(compileDir)
            .inheritIO()
            .start()
        val exitCode = process.waitFor()
        if (exitCode != 0) error("Plugin build failed with exit code $exitCode")

        outDir.listFiles()?.filter { it.extension in setOf("obj", "lib", "exp", "pdb") }?.forEach { it.delete() }
        File(projectDirFile, "PluginInfo.json").copyTo(File(outDir, "PluginInfo.json"), overwrite = true)
        println("Built $dll")
        println("Install files: $outDir")
    }
}

tasks.named("build") {
    dependsOn(buildProbePlugin)
}
