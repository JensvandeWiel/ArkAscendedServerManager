import org.gradle.kotlin.dsl.maven

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

val githubUsernameEnvKey = "GITHUB_USERNAME"
val githubTokenEnvKey = "GITHUB_TOKEN"
val githubUsernameGradlePropertyKey = "gpr.user"
val githubTokenGradlePropertyKey = "gpr.key"

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

val envFile = file(".env")
val envProperties = mutableMapOf<String, String>()
if (envFile.exists()) {
    val properties = java.util.Properties()
    envFile.inputStream().use(properties::load)
    properties.forEach { key, value ->
        envProperties[key.toString()] = value.toString()
    }
}

// Source precedence: environment -> gradle.properties -> optional .env fallback.
fun resolveCredential(envKey: String, gradlePropertyKey: String): String? {
    return providers.environmentVariable(envKey).orNull
        ?: providers.gradleProperty(gradlePropertyKey).orNull
        ?: envProperties[envKey]
        ?: envProperties[gradlePropertyKey]
}

val githubUsername = resolveCredential(githubUsernameEnvKey, githubUsernameGradlePropertyKey)
val githubToken = resolveCredential(githubTokenEnvKey, githubTokenGradlePropertyKey)

if ((githubUsername.isNullOrBlank()) != (githubToken.isNullOrBlank())) {
    throw GradleException("GitHubPackages credentials are incomplete. Set both $githubUsernameEnvKey and $githubTokenEnvKey (or $githubUsernameGradlePropertyKey and $githubTokenGradlePropertyKey).")
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/JensvandeWiel/kotlin-steamcmd")
            if (!githubUsername.isNullOrBlank() && !githubToken.isNullOrBlank()) {
                credentials {
                    username = githubUsername
                    password = githubToken
                }
            }
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
rootProject.name = "ArkAscendedServerManager"
include("ui")
include("core")
include("core-native")
include("overseer")
include("plugins")
include("verification")
include("app-api")
include("app-core")

// Use the sibling inisaur checkout for local development when present. This lets
// app changes that rely on an unreleased inisaur fix compile locally; CI keeps
// using the published artifact. Pass -PusePublishedInisaur to force the release
// artifact locally (useful to verify a new inisaur release before tagging).
val localInisaur = file("../inisaur")
val usePublishedInisaur = providers.gradleProperty("usePublishedInisaur").isPresent
if (!usePublishedInisaur && localInisaur.resolve("build.gradle.kts").exists()) {
    includeBuild(localInisaur) {
        dependencySubstitution {
            substitute(module("eu.wynq:inisaur")).using(project(":"))
        }
    }
}

/** Checks out the pinned commit of the public rui mirror; safe to run again. */
abstract class RuiMirrorCheckout : ValueSource<String, RuiMirrorCheckout.Parameters> {
    interface Parameters : ValueSourceParameters {
        val cache: Property<File>
        val ref: Property<String>
    }

    @get:javax.inject.Inject
    abstract val exec: ExecOperations

    override fun obtain(): String {
        val ref = parameters.ref.get()
        require(ref.matches(Regex("[0-9a-f]{40}"))) { "ruiMirrorRef must be a full commit SHA, not '$ref'" }
        val target = parameters.cache.get().resolve(ref)
        if (target.resolve("settings.gradle.kts").exists()) return target.absolutePath

        val partial = parameters.cache.get().resolve("$ref.partial")
        partial.deleteRecursively()
        partial.mkdirs()
        git(partial, "init", "--quiet")
        git(partial, "fetch", "--quiet", "--depth", "1", "https://github.com/JensvandeWiel/rui-compose.git", ref)
        git(partial, "checkout", "--quiet", "--detach", "FETCH_HEAD")
        check(partial.renameTo(target)) { "Could not move $partial to $target" }
        return target.absolutePath
    }

    private fun git(
        directory: File,
        vararg arguments: String,
    ) {
        exec.exec {
            workingDir = directory
            // A git hook sets these, and with them git would change the repository being pushed instead.
            environment.keys.removeAll(setOf("GIT_DIR", "GIT_WORK_TREE", "GIT_INDEX_FILE", "GIT_COMMON_DIR"))
            commandLine(listOf("git") + arguments)
        }
    }
}

// rui is, in order: the published artifact (-PusePublishedRui), -PruiDir=<path>, the sibling checkout,
// or the public mirror at ruiMirrorRef. -PruiFromMirror skips the sibling checkout, as CI would.
if (!providers.gradleProperty("usePublishedRui").isPresent) {
    val explicitRui = providers.gradleProperty("ruiDir").orNull
    val localRui = file("../rui/packages/compose")
    val ruiDirectory =
        when {
            explicitRui != null -> file(explicitRui)
            !providers.gradleProperty("ruiFromMirror").isPresent &&
                localRui.resolve("settings.gradle.kts").exists() -> localRui
            else ->
                file(
                    providers
                        .of(RuiMirrorCheckout::class) {
                            parameters.cache.set(file(".gradle/rui-compose"))
                            parameters.ref.set(providers.gradleProperty("ruiMirrorRef"))
                        }.get(),
                )
        }
    includeBuild(ruiDirectory) {
        name = "rui-compose"
    }
}

// Use the sibling kotlin-steamcmd checkout for local development when present.
// Pass -PusePublishedSteamCmd to force the published artifact locally.
val localSteamCmd = file("../kotlin-steamcmd")
val usePublishedSteamCmd = providers.gradleProperty("usePublishedSteamCmd").isPresent
if (!usePublishedSteamCmd && localSteamCmd.resolve("build.gradle.kts").exists()) {
    includeBuild(localSteamCmd) {
        dependencySubstitution {
            substitute(module("eu.wynq:kotlin-steamcmd")).using(project(":"))
        }
    }
}
