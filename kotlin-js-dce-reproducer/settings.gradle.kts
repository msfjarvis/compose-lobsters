pluginManagement {
  repositories {
    gradlePluginPortal()
    mavenCentral()
  }
  plugins { kotlin("multiplatform") version "2.5.0" }
}

dependencyResolutionManagement { repositories { mavenCentral() } }

rootProject.name = "kotlin-js-dce-reproducer"
