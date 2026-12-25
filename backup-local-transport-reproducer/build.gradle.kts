@file:Suppress("UnstableApiUsage")

plugins { id("com.android.application") version "9.7.0-alpha01" }

android {
  namespace = "com.example.backuprepro"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.example.backuprepro"
    minSdk = 28
    targetSdk = 36
    versionCode = 1
    versionName = "1.0"
  }

  testOptions {
    backupTests {
      create("backupTest") {
        targetVariants.add("debug")
        backupTestLibraryVersion = "1.0.0-alpha07"
      }
    }
  }
}
