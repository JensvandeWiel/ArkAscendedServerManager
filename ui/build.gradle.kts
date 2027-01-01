import dev.nucleusframework.desktop.application.dsl.ReleaseChannel
import dev.nucleusframework.desktop.application.dsl.ReleaseType
import dev.nucleusframework.desktop.application.dsl.TargetFormat
import org.gradle.api.artifacts.component.ModuleComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.attributes.Usage
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.testing.Test
import org.gradle.internal.os.OperatingSystem
import org.gradle.language.jvm.tasks.ProcessResources
import org.gradle.nativeplatform.OperatingSystemFamily

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.composeHotReload)
    alias(libs.plugins.nucleus)
    alias(libs.plugins.serialization)
}

fun operatingSystemFamilyName(): String = OperatingSystem.current().familyName

inline fun <reified T : Enum<T>> parseEnumOption(
    value: String,
    optionName: String,
): T {
    val normalized =
        value
            .trim()
            .lowercase()
            .replace("-", "")
            .replace("_", "")
    return enumValues<T>().firstOrNull {
        it.name.lowercase().replace("_", "") == normalized
    } ?: error("Unsupported $optionName='$value'. Expected one of: ${enumValues<T>().joinToString { it.name }}")
}

val nativeRuntimeConfig =
    configurations.create("nativeRuntime") {
        isCanBeConsumed = false
        isCanBeResolved = true
        attributes {
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage::class.java, Usage.NATIVE_RUNTIME))
            attribute(
                OperatingSystemFamily.OPERATING_SYSTEM_ATTRIBUTE,
                objects.named(OperatingSystemFamily::class.java, operatingSystemFamilyName()),
            )
        }
    }

configurations.configureEach {
    // Compose resolves the all-platform Skiko runtime jar, but Nucleus
    // only unpacks the per-platform runtime jar into the packaged app directory.
    exclude(group = "org.jetbrains.skiko", module = "skiko-awt-runtime-all")
    exclude(group = "org.jetbrains.skiko", module = "skiko-ganesh-awt-runtime-all")
    exclude(group = "org.jetbrains.skiko", module = "skiko-platform-awt-runtime-all")
}

dependencies {
    implementation(libs.skiko.awt.runtime.windows.x64)
    implementation(libs.skiko.ganesh.runtime.windows.x64)
    implementation(libs.skiko.platform.runtime.windows.x64)
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.components.resources)
    implementation(libs.compose.uiToolingPreview)
    implementation(libs.androidx.lifecycle.viewmodelCompose)
    implementation(libs.androidx.lifecycle.runtimeCompose)

    implementation(compose.desktop.currentOs) {
        exclude(group = "org.jetbrains.compose.material")
    }

    implementation(libs.kotlinx.coroutinesSwing)
    implementation(libs.nucleus.decoratedWindowJbr)
    implementation(libs.jna.jpms)
    implementation(libs.decompose.core)
    implementation(libs.decompose.extensions)
    implementation(libs.serialization.json)
    implementation(libs.kotlinLogging)
    implementation(libs.slf4jApi)
    implementation(libs.logbackClassic)
    implementation(libs.logbackCore)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.compose.uiTest)
    implementation(project(":app-core"))
    add("nativeRuntime", project(":core-native"))
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.compose)
    implementation(libs.nucleus.updaterRuntime)
    implementation(libs.semver)
    implementation(libs.rui)
    implementation(libs.rui.window)
    implementation(libs.rui.markdown)
}

interface ArchiveServices {
    @get:javax.inject.Inject
    val files: FileSystemOperations

    @get:javax.inject.Inject
    val archives: ArchiveOperations
}

// Nucleus unpacks only skiko-windows-x64.dll, but the packaged launcher loads every Skiko native from the app folder.
tasks
    .matching { it.name == "createReleaseDistributable" }
    .configureEach {
        val services = objects.newInstance<ArchiveServices>()
        val nativeJars =
            configurations.runtimeClasspath.get().filter {
                it.name.startsWith("skiko-ganesh-awt-runtime-windows") ||
                    it.name.startsWith("skiko-platform-awt-runtime-windows")
            }
        val appDirectory = layout.buildDirectory.dir("compose/binaries/main-release/app/ArkAscendedServerManager/app")
        val repository = rootProject.layout.projectDirectory
        val licenseFiles = listOf("LICENSE", "LICENSE-EXCEPTION.md", "THIRD-PARTY-NOTICES.md").map(repository::file)
        val ruiLicenses = repository.dir("licenses")
        doLast {
            services.files.copy {
                from(nativeJars.map { services.archives.zipTree(it) }) { include("*.dll") }
                into(appDirectory)
            }
            services.files.copy {
                from(licenseFiles)
                from(ruiLicenses)
                into(appDirectory.get().dir("licenses"))
            }
        }
    }

// The names the license check reads: every library on the app's classpath, as group:artifact:version.
tasks.register("writeRuntimeDependencies") {
    val root = configurations.runtimeClasspath.flatMap { it.incoming.resolutionResult.rootComponent }
    val output = layout.buildDirectory.file("reports/runtime-dependencies.txt")
    outputs.file(output)
    outputs.upToDateWhen { false }
    doLast {
        val seen = mutableSetOf<ResolvedComponentResult>()
        val queue = ArrayDeque(listOf(root.get()))
        while (queue.isNotEmpty()) {
            val component = queue.removeFirst()
            if (seen.add(component)) {
                queue.addAll(component.dependencies.filterIsInstance<ResolvedDependencyResult>().map { it.selected })
            }
        }
        val names =
            seen
                .mapNotNull { it.id as? ModuleComponentIdentifier }
                .map { "${it.group}:${it.module}:${it.version}" }
                .sorted()
        output.get().asFile.writeText(names.joinToString("\n", postfix = "\n"))
    }
}

val verifyPackagedSkikoRuntime =
    tasks.register("verifyPackagedSkikoRuntime") {
        group = "verification"
        description = "Checks the packaged app contains Skiko natives and the bundled JVM."
        dependsOn("createReleaseDistributable")
        notCompatibleWithConfigurationCache("Checks packaged files produced by createReleaseDistributable")
        doLast {
            val appRoot =
                layout.buildDirectory
                    .dir("compose/binaries/main-release/app/ArkAscendedServerManager")
                    .get()
                    .asFile
            val required =
                listOf(
                    "app/skiko-windows-x64.dll",
                    "app/skiko-ganesh-windows-x64.dll",
                    "app/skiko-platform-windows-x64.dll",
                    "app/icudtl.dat",
                    "runtime/bin/server/jvm.dll",
                    "app/licenses/LICENSE",
                    "app/licenses/LICENSE-EXCEPTION.md",
                    "app/licenses/THIRD-PARTY-NOTICES.md",
                    "app/licenses/rui-LICENSE.txt",
                    "app/licenses/rui-NOTICE.txt",
                )
            val missing = required.filterNot { File(appRoot, it).isFile }
            check(missing.isEmpty()) {
                "Packaged app is missing required runtime files: ${missing.joinToString()}"
            }
        }
    }

tasks
    .matching {
        it.name == "packageReleaseNsis" || it.name == "packageReleaseDistributionForCurrentOS"
    }.configureEach {
        dependsOn(verifyPackagedSkikoRuntime)
    }

val nativeLibsDir = layout.buildDirectory.dir("native-libs")
val generatedNativeResourcesDir = layout.buildDirectory.dir("generated/resources/native")
val appVersion = rootProject.version.toString()
val installerVersion = appVersion.substringBefore('+').substringBefore('-').ifBlank { "0.0.0" }
val generatedBuildInfoDir = layout.buildDirectory.dir("generated/resources/build-info")
val generatedChangelogDir = layout.buildDirectory.dir("generated/resources/changelog")
val configuredReleaseChannel =
    parseEnumOption<ReleaseChannel>(
        providers.gradleProperty("releaseChannel").orElse("latest").get(),
        "releaseChannel",
    )
val configuredReleaseType =
    parseEnumOption<ReleaseType>(
        providers.gradleProperty("releaseType").orElse("release").get(),
        "releaseType",
    )

abstract class GenerateBuildInfoTask : DefaultTask() {
    @get:Input
    abstract val appVersion: Property<String>

    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun generate() {
        val file = outputFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText("version=${appVersion.get()}\n")
    }
}

val generateBuildInfo =
    tasks.register<GenerateBuildInfoTask>("generateBuildInfo") {
        appVersion.set(rootProject.version.toString())
        outputFile.set(generatedBuildInfoDir.map { it.file("app-build-info.properties") })
    }

val generateAppChangelog =
    tasks.register("generateAppChangelog") {
        val changelogFile = rootProject.layout.projectDirectory.file("CHANGELOG.md")
        val outputFile = generatedChangelogDir.map { it.file("app-changelog.md") }

        // Only a release build writes it.
        inputs.files(changelogFile)
        outputs.file(outputFile)

        doLast {
            val file = outputFile.get().asFile
            file.parentFile.mkdirs()
            file.writeText(
                changelogFile.asFile
                    .takeIf { it.exists() }
                    ?.readText()
                    .orEmpty(),
            )
        }
    }

sourceSets {
    named("main") {
        resources.srcDir(generatedBuildInfoDir)
        resources.srcDir(generatedChangelogDir)
        resources.srcDir(generatedNativeResourcesDir)
    }
}

val generateNativeResources =
    tasks.register<Sync>("generateNativeResources") {
        from(nativeRuntimeConfig)
        into(generatedNativeResourcesDir)
    }

tasks.named<ProcessResources>("processResources") {
    dependsOn(generateBuildInfo)
    dependsOn(generateAppChangelog)
    dependsOn(generateNativeResources)
}

val syncNativeLibs =
    tasks.register<Sync>("syncNativeLibs") {
        from(nativeRuntimeConfig)
        into(nativeLibsDir)
    }

tasks.withType<JavaExec>().configureEach {
    dependsOn(syncNativeLibs)
    systemProperty("jna.library.path", nativeLibsDir.get().asFile.absolutePath)
}

tasks.withType<Test>().configureEach {
    dependsOn(syncNativeLibs)
    systemProperty("jna.library.path", nativeLibsDir.get().asFile.absolutePath)
}

nucleus.application {
    mainClass = "eu.wynq.arkascendedservermanager.ui.MainKt"

    nativeDistributions {
        targetFormats(TargetFormat.Nsis)
        packageName = "ArkAscendedServerManager"
        packageVersion = installerVersion
        modules("java.instrument", "java.management", "java.sql", "jdk.security.auth", "jdk.unsupported")
        publish {
            github {
                enabled = true
                owner = "JensvandeWiel"
                repo = "ArkAscendedServerManager"
                channel = configuredReleaseChannel
                releaseType = configuredReleaseType
            }
        }

        windows {
            iconFile.set(project.file("src/main/resources/images/aasm.ico"))
            nsis {
                oneClick = false
                createDesktopShortcut = true
                createStartMenuShortcut = true
                installerIcon.set(project.file("packaging/aasm.ico"))
                uninstallerIcon.set(project.file("packaging/aasm.ico"))
                installerHeader.set(project.file("packaging/aasm_banner.png"))
                allowToChangeInstallationDirectory = true
                license.set(project.file("../LICENSE"))
                deleteAppDataOnUninstall = true
            }
        }
    }
    buildTypes {
        release {
            proguard {
                isEnabled = false
            }
        }
    }
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}
