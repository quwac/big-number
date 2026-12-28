@file:OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)

plugins {
    kotlin("multiplatform") version "2.4.21"
    id("com.android.kotlin.multiplatform.library") version "9.5.3"
    id("dev.detekt") version "2.0.0-alpha.8"
    id("com.vanniktech.maven.publish") version "0.37.0"
}

group = "dev.quwac"
version = providers.gradleProperty("version").getOrElse("0.1.0-SNAPSHOT")

dependencies {
    detektPlugins("dev.detekt:detekt-rules-ktlint-wrapper:2.0.0-alpha.8")
}

configurations.matching { it.name == "detekt" || it.name == "detektPlugins" }.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("org.lz4:lz4-java")).using(module("at.yawk.lz4:lz4-java:1.16.0"))
    }
}

val isMacOs = System.getProperty("os.name").startsWith("Mac", ignoreCase = true)
val xcodeAvailable = if (isMacOs) {
    providers.exec {
        commandLine("/usr/bin/xcrun", "xcodebuild", "-version")
        isIgnoreExitValue = true
    }.result.map { it.exitValue == 0 }
} else {
    providers.provider { false }
}

val nodeJsRoot = org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsRootPlugin.apply(rootProject)
rootProject.extensions.configure<org.jetbrains.kotlin.gradle.targets.js.npm.NpmExtension> {
    override("body-parser", "1.20.9")
    override("diff", "8.0.3")
    override("fast-uri", "3.1.9")
    override("follow-redirects", "1.16.3")
    override("glob@^10.0.0", "14.0.6")
    override("minimatch@^9.0.0", "11.0.10")
    override("serialize-javascript", "7.1.3")
}
nodeJsRoot.versions.webpack.version = "5.112.0"

kotlin {
    jvm()
    js {
        browser()
        nodejs()
    }
    wasmJs {
        browser()
        nodejs()
    }
    wasmWasi {
        nodejs()
    }
    android {
        namespace = "dev.quwac.bignumber"
        compileSdk = 32
        minSdk = 21
        withHostTestBuilder {}
    }
    androidNativeArm32()
    androidNativeArm64()
    androidNativeX86()
    androidNativeX64()
    iosArm64()
    iosSimulatorArm64()
    iosX64()
    linuxArm64()
    linuxX64()
    macosArm64()
    mingwX64()
    tvosArm64()
    tvosSimulatorArm64()
    watchosArm64()
    watchosDeviceArm64()
    watchosSimulatorArm64()
    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

mapOf(
    "kotlinUpgradeYarnLock" to "kotlinUpgradePackageLock",
    "kotlinWasmUpgradeYarnLock" to "kotlinWasmUpgradePackageLock",
).forEach { (legacyTaskName, packageTaskName) ->
    if (tasks.findByName(legacyTaskName) == null) {
        tasks.register(legacyTaskName) {
            dependsOn(packageTaskName)
        }
    }
}

val xcodeTestTargets = listOf(
    "iosSimulatorArm64",
    "iosX64",
    "macosArm64",
    "tvosSimulatorArm64",
    "watchosSimulatorArm64",
)
val xcodeExecutableTestTasks = xcodeTestTargets.flatMap { target ->
    val capitalizedTarget = target.replaceFirstChar { it.uppercase() }
    listOf("${target}Test", "linkDebugTest$capitalizedTarget")
}.toSet()

tasks.matching { it.name in xcodeExecutableTestTasks }.configureEach {
    onlyIf("Xcode is required to link or run Apple platform tests") { xcodeAvailable.get() }
}

detekt {
    toolVersion = "2.0.0-alpha.8"
    source.setFrom(files("src", "build.gradle.kts", "settings.gradle.kts"))
    config.setFrom(layout.projectDirectory.file("config/detekt/detekt.yml"))
    buildUponDefaultConfig = true
    basePath.set(rootDir)
}

// The wrapper bundles old LZ4 and Guava classes. Use its rules with the separately resolved libraries.
val detektPlugins = configurations.getByName("detektPlugins")
val ktlintWrapper = detektPlugins.filter { it.name.startsWith("detekt-rules-ktlint-wrapper-") }
val detektRules = tasks.register<Jar>("detektRules") {
    archiveFileName.set("detekt-ktlint-rules.jar")
    destinationDirectory.set(layout.buildDirectory.dir("detekt"))
    from(zipTree(ktlintWrapper.elements.map { it.single().asFile })) {
        include("dev/detekt/**", "META-INF/services/dev.detekt.api.RuleSetProvider")
        include("META-INF/dev.detekt_detekt-rules-ktlint-wrapper.kotlin_module")
        include("config/config.yml")
    }
}

tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    pluginClasspath.setFrom(detektRules, detektPlugins - ktlintWrapper)
}

tasks.named<dev.detekt.gradle.Detekt>("detekt") {
    include("**/*.kt", "**/*.kts")
}

mavenPublishing {
    publishToMavenCentral()
    if (providers.gradleProperty("signingInMemoryKey").isPresent) {
        signAllPublications()
    }

    coordinates(group.toString(), "bignumber", version.toString())

    pom {
        name.set("BigNumber")
        description.set(
            "Pure Kotlin arbitrary-precision integers and decimals with identical semantics across Kotlin Multiplatform targets.",
        )
        inceptionYear.set("2026")
        url.set("https://github.com/quwac/big-number")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/license/mit")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("quwac")
                name.set("quwabara")
                url.set("https://github.com/quwac")
            }
        }
        scm {
            connection.set("scm:git:https://github.com/quwac/big-number.git")
            developerConnection.set("scm:git:ssh://git@github.com/quwac/big-number.git")
            url.set("https://github.com/quwac/big-number")
        }
    }
}
