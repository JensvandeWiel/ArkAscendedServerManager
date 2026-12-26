group = "eu.wynq.arkascendedservermanager"

val configuredVersion = providers.gradleProperty("releaseVersion")
    .orElse(providers.environmentVariable("RELEASE_VERSION"))
    .orElse("0.0.0")
    .map { it.removePrefix("v") }

version = configuredVersion.get()

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.composeHotReload) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.serialization) apply false
    alias(libs.plugins.nucleus) apply false
    alias(libs.plugins.rust) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

tasks.register<Exec>("installGitHooks") {
    group = "verification"
    description = "Configure git to use the tracked .githooks directory."
    commandLine("git", "config", "core.hooksPath", ".githooks")
}

subprojects {
    plugins.withId("org.jetbrains.kotlin.jvm") {
        apply(plugin = "org.jlleitschuh.gradle.ktlint")
        apply(plugin = "dev.detekt")

        extensions.configure<dev.detekt.gradle.extensions.DetektExtension>("detekt") {
            buildUponDefaultConfig.set(true)
            config.setFrom(rootProject.file("detekt.yml"))
            val baselineFile = file("detekt-baseline.xml")
            if (baselineFile.exists()) {
                baseline.set(baselineFile)
            }
        }

        extensions.configure<org.jlleitschuh.gradle.ktlint.KtlintExtension>("ktlint") {
            filter {
                exclude { it.file.path.contains("${File.separator}build${File.separator}") }
            }
        }

        tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
            compilerOptions {
                allWarningsAsErrors.set(true)
            }
        }
    }
}
