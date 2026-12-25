/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
@file:Suppress("UnstableApiUsage")

import com.android.build.api.variant.HasUnitTestBuilder
import dev.msfjarvis.claw.gradle.addTestDependencies
import dev.zacsweers.metro.gradle.DiagnosticSeverity

plugins {
  id("dev.msfjarvis.claw.android-application")
  id("dev.msfjarvis.claw.rename-artifacts")
  id("dev.msfjarvis.claw.kotlin-android")
  id("dev.msfjarvis.claw.android-distribution")
  id("dev.msfjarvis.claw.android-test-devices")
  id("dev.msfjarvis.claw.sentry")
  id("dev.msfjarvis.claw.versioning-plugin")
  id("kotlin-parcelize")
  alias(libs.plugins.android.junit5)
  alias(libs.plugins.aboutlibraries)
  alias(libs.plugins.modulegraphassert)
  alias(libs.plugins.baselineprofile)
  alias(libs.plugins.licensee)
  alias(libs.plugins.kotlin.composeCompiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.dependencyAnalysis)
  alias(libs.plugins.metro)
  alias(libs.plugins.zipline)
  id("dev.msfjarvis.claw.zipline-setup")
}

zipline {
  ziplineApiVersion.set("v3")
  devBuildTypes.set(listOf("debug"))
  enforceSignatureCheckBuildTypes.set(listOf("release"))
}

// Compose Preview runfiles are generated from the unit-test component for each app variant.
androidComponents {
  beforeVariants { variant ->
    (variant as HasUnitTestBuilder).enableUnitTest = true
  }
}

android {
  namespace = "dev.msfjarvis.claw.android"
  defaultConfig.applicationId = "dev.msfjarvis.claw.android"
  defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  buildFeatures.compose = true

  buildTypes {
    create("internal") {
      matchingFallbacks += "release"
      signingConfig = signingConfigs["debug"]
      applicationIdSuffix = ".internal"
      isDebuggable = true
    }
  }

  testOptions {
    backupTests {
      create("backupTest") {
        targetVariants.add("fossDebug")
        backupTestLibraryVersion = "1.0.0-alpha06"
      }
    }
    customSuites {
      create("resourceSuite") {
        targetVariants += "fossDebug"
        hostJar {
          enableAndroidResources = true
          dependencies {
            implementation("org.junit.jupiter:junit-jupiter-api:${libs.versions.junit.get()}")
          }
        }
        useJunitEngine {
          includeEngines += "junit-jupiter"
          enginesDependencies.add(
            "org.junit.jupiter:junit-jupiter-engine:${libs.versions.junit.get()}"
          )
          enginesDependencies.add(
            "org.junit.platform:junit-platform-launcher:${libs.versions.junit.get()}"
          )
        }
        targets { create("default") }
      }
    }
    screenshotTests.create("previewTest") {
      engineVersion = libs.versions.screenshot.get()
      targetVariants.add("fossDebug")
      dependencies {
        implementation(libs.androidx.compose.ui.tooling)
        implementation(libs.screenshot.validation.api)
      }
    }
    // Compose Preview runfiles need Android resources on the unit-test runtime classpath.
    unitTests.isIncludeAndroidResources = true
  }
}

aboutLibraries.collect.gitHubApiToken = providers.environmentVariable("GITHUB_TOKEN").orNull

baselineProfile {
  mergeIntoMain = true
  saveInSrc = true
}

licensee {
  allow("Apache-2.0")
  allow("MIT")
  allow("BSD-3-Clause")
  ignoreDependencies("com.michael-bull.kotlin-result") { because("kotlin-result is ISC licensed") }
  ignoreDependencies("org.commonmark") { because("Commonmark is BSD licensed") }
  allowUrl("https://jsoup.org/license") { because("Jsoup is MIT licensed") }
  allowUrl("https://opensource.org/license/MIT") { because("Ksoup is MIT licensed") }
  allowUrl("https://developer.android.com/guide/playcore/license") {
    because("Play Core is licensed under the Play Core SDK terms of service")
  }
  allowUrl("https://developer.android.com/studio/terms.html") {
    because("Google Play services is licensed under the Android SDK terms of service")
  }
  allowUrl("https://github.com/Osmerion/sqlite-android/blob/master/LICENSE") {
    because("sqlite-android is MIT licensed")
  }
}

metro { unusedGraphInputsSeverity = DiagnosticSeverity.ERROR }

moduleGraphAssert {
  assertOnAnyBuild = true
  restricted =
    arrayOf(
      ":core:.* -X> :feature:.*",
      ":core:.* -X> :android",
      ":feature:.*:api -X> :feature:.*",
      ":feature:.*:impl -X> :feature:.*:impl",
    )
}

dependencies {
  add("gplayImplementation", libs.play.services.tasks)
  add("embeddedZiplineParser", projects.ziplineParser)
  add("gplayImplementation", libs.play.app.update)

  implementation(platform(libs.okhttp.bom))
  implementation(projects.core.common)
  implementation(projects.core.database.api)
  implementation(projects.core.database.impl)
  implementation(projects.core.navigation.api)
  implementation(projects.core.navigation.impl)
  implementation(projects.core.network.api)
  implementation(projects.core.network.impl)
  implementation(projects.core.parser.api)
  implementation(projects.core.parser.impl)
  implementation(projects.core.ui)
  implementation(projects.core.work.api)
  implementation(projects.core.work.impl)
  implementation(projects.feature.auth.api)
  implementation(projects.feature.auth.impl)
  implementation(projects.feature.discussion.api)
  implementation(projects.feature.discussion.impl)
  implementation(projects.feature.posts.api)
  implementation(projects.feature.posts.impl)
  implementation(projects.feature.profile.api)
  implementation(projects.feature.profile.impl)
  implementation(projects.feature.reminders.api)
  implementation(projects.feature.reminders.impl)
  implementation(projects.feature.search.api)
  implementation(projects.feature.search.impl)
  implementation(projects.feature.settings.api)
  implementation(projects.feature.settings.impl)
  implementation(projects.feature.tags.api)
  implementation(projects.feature.tags.impl)
  implementation(projects.feature.widgets.impl)
  implementation(projects.model)
  implementation(libs.aboutLibraries.compose.core)
  implementation(libs.aboutLibraries.core)
  implementation(libs.aboutLibraries.m3)
  implementation(libs.androidx.activity)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.annotation)
  implementation(libs.androidx.browser)
  implementation(libs.androidx.compose.animation)
  implementation(libs.androidx.compose.animation.core)
  implementation(libs.androidx.compose.foundation)
  implementation(libs.androidx.compose.foundation.layout)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material3.adaptive)
  implementation(libs.androidx.compose.material3.adaptive.layout)
  implementation(libs.androidx.compose.material3.window.size)
  implementation(libs.androidx.compose.runtime)
  implementation(libs.androidx.compose.runtime.saveable)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.text)
  implementation(libs.androidx.compose.ui.unit)
  implementation(libs.androidx.core)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.lifecycle.common)
  implementation(libs.androidx.lifecycle.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel)
  implementation(libs.androidx.material3.navigation3)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.paging.compose)
  implementation(libs.androidx.work.runtime)
  implementation(libs.coil3.core)
  implementation(libs.coil3.network.okhttp)
  implementation(libs.coil3.plain)
  implementation(libs.kotlin.stdlib)
  implementation(libs.kotlinx.collections.immutable)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.kotlinx.datetime)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.metrox.android)
  implementation(libs.metrox.viewmodel)
  implementation(libs.metrox.viewmodel.compose)
  implementation(libs.okhttp.core)
  implementation(libs.okhttp.loggingInterceptor)
  implementation(libs.retrofit)
  implementation(libs.sentry)
  implementation(libs.sentry.android.core)
  implementation(libs.sentry.android.navigation3)
  implementation(libs.unfurl)

  debugImplementation(libs.androidx.compose.ui.test.manifest)

  runtimeOnly(libs.androidx.profileinstaller)

  testImplementation(libs.kotlinx.coroutines.test)

  androidTestImplementation(projects.ziplineParser)
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.monitor)
  androidTestImplementation(libs.androidx.test.core)

  androidTestRuntimeOnly(libs.androidx.test.runner)

  addTestDependencies(project)

  baselineProfile(projects.benchmark)
}
