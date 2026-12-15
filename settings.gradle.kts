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

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    mavenCentral()
  }
}

rootProject.name = "Constitution NG"

include(
  ":core:model",
  ":core:data",
  ":core:designsystem",
  ":core:ads",
  ":feature:home",
  ":feature:reader",
  ":feature:search",
  ":feature:saved",
  ":app",
)
