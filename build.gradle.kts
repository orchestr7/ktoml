import com.akuleshov7.buildutils.*
import com.saveourtool.diktat.plugin.gradle.DiktatExtension
import com.saveourtool.diktat.plugin.gradle.DiktatGradlePlugin
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.targets.jvm.tasks.KotlinJvmTest
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

plugins {
    kotlin("multiplatform") apply false
    kotlin("plugin.serialization") version Versions.KOTLIN apply false
    id("com.akuleshov7.vercraft.plugin-gradle") version "0.8.0" apply false
    id("com.akuleshov7.buildutils.publishing-configuration")
    id("com.saveourtool.diktat") version "2.0.0"
    id("org.jetbrains.kotlinx.binary-compatibility-validator") version "0.18.1"
}

// Local makeRelease and release CI have the Git history VerCraft needs.
if (System.getenv("GITHUB_ACTIONS") == null || hasProperty("release")) {
    apply(plugin = "com.akuleshov7.vercraft.plugin-gradle")
    System.getenv("GITHUB_OUTPUT")?.let { output ->
        file(output).appendText("version=$version\n")
    }
}

apiValidation {
    ignoredProjects += "ktoml-datetime-tests"

    @OptIn(kotlinx.validation.ExperimentalBCVApi::class)
    klib {
        enabled = true
        strictValidation = providers.gradleProperty("apiStrictKlibValidation")
            .map(String::toBoolean).getOrElse(false)
    }
}

allprojects {
    repositories {
        mavenCentral()
    }

    apply<DiktatGradlePlugin>()

    configure<DiktatExtension> {
        diktatConfigFile = rootProject.file("diktat-analysis.yml")
        githubActions = findProperty("diktat.githubActions")?.toString()?.toBoolean() ?: false
        inputs {
            // using `Project#path` here, because it must be unique in gradle's project hierarchy
            if (path == rootProject.path) {
                include("$rootDir/buildSrc/src/**/*.kt", "$rootDir/*.kts", "$rootDir/buildSrc/**/*.kts")
                exclude("src/test/**/*.kt", "src/commonTest/**/*.kt")  // path matching this pattern will not be checked by diktat
            } else {
                include("src/**/*.kt", "**/*.kts")
                exclude("src/**test/**/*.kt", "src/commonTest/**/*.kt", "src/jvmTest/**/*.kt")  // path matching this pattern will not be checked by diktat
            }
        }
        debug = true
        reporters {
            plain()
        }
    }

    configureDetekt()

    plugins.withId("org.jetbrains.kotlin.multiplatform") {
        // Emit JVM metadata readable by the Kotlin 2.3 consumer tested in checkJvmConsumerCompatibility.
        extensions.configure<KotlinMultiplatformExtension> {
            compilerOptions.languageVersion.set(KotlinVersion.KOTLIN_2_4)
            compilerOptions.apiVersion.set(KotlinVersion.KOTLIN_2_4)
        }

        // JUnit 6 needs Java 17. The main JVM compilations still use Java 8.
        val testJavaVersion = JavaLanguageVersion.of(17)
        val toolchains = extensions.getByType<JavaToolchainService>()
        val testLauncher = toolchains.launcherFor { languageVersion.set(testJavaVersion) }
        val testCompiler = toolchains.compilerFor { languageVersion.set(testJavaVersion) }

        tasks.withType<KotlinJvmCompile>().matching { it.name == "compileTestKotlinJvm" }.configureEach {
            kotlinJavaToolchain.toolchain.use(testLauncher)
            compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
        }
        tasks.withType<JavaCompile>().matching { it.name == "compileJvmTestJava" }.configureEach {
            javaCompiler.set(testCompiler)
            sourceCompatibility = testJavaVersion.toString()
            targetCompatibility = testJavaVersion.toString()
        }
        tasks.withType<KotlinJvmTest>().configureEach {
            javaLauncher.set(testLauncher)
            useJUnitPlatform()
        }
    }
}

createDetektTask()
installGitHooks()
configureJvmConsumerCompatibility()

// Create a convenient 'test' task alias for 'allTests'
tasks.register("test") {
    group = "verification"
    description = "Runs all tests (alias for allTests)"
    dependsOn(subprojects.map { "${it.path}:allTests" })
}
