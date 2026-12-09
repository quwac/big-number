gradle.projectsEvaluated {
    val verificationProject = rootProject
    val distributions = verificationProject.configurations.create("verificationPlatformDistributions") {
        isCanBeConsumed = false
        isCanBeResolved = true
    }
    listOf(
        "org.jetbrains.kotlin:kotlin-native-prebuilt:2.5.0:linux-x86_64@tar.gz",
        "org.jetbrains.kotlin:kotlin-native-prebuilt:2.5.0:windows-x86_64@zip",
    ).forEach { distribution ->
        verificationProject.dependencies.add(distributions.name, distribution)
    }
}
