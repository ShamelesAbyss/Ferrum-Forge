pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // The CI recovery script supplies a temporary repository with verified bytes.
        // No other Maven coordinate can be resolved through it.
        System.getenv("FERRUM_CI_VERIFIED_LINT_REPO")?.let { path ->
            exclusiveContent {
                forRepository {
                    maven {
                        name = "FerrumCiVerifiedLint"
                        url = uri(path)
                    }
                }
                filter {
                    includeVersion("org.apache.groovy", "groovy", "4.0.29")
                    includeVersion("org.apache.groovy", "groovy-bom", "4.0.29")
                    includeVersion("org.jetbrains.kotlin", "kotlin-reflect", "2.2.10")
                }
            }
        }
    }
}

rootProject.name = "Ferrum Forge"
include(":app")
