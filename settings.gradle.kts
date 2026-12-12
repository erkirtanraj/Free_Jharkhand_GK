pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "JharkhandGK"

include(":app")

// Exclude AGP's output-less Compose mapping log task whose task name contains "Errors"
// while keeping produceReleaseComposeMapping & mergeReleaseComposeMapping active for R8 mapping.
gradle.startParameter.excludedTaskNames.add("reportReleaseComposeMappingErrors")
