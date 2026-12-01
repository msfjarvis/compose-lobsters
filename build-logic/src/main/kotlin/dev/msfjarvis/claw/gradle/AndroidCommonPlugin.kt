/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
@file:Suppress("UnstableApiUsage")

package dev.msfjarvis.claw.gradle

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import com.android.build.api.variant.HasAndroidTestBuilder
import com.android.build.api.variant.HasUnitTestBuilder
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import com.squareup.sort.SortDependenciesPlugin
import dev.msfjarvis.claw.gradle.LintConfig.configureLint
import org.gradle.accessors.dm.LibrariesForLibs
import org.gradle.android.AndroidCacheFixPlugin
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.findByType

class AndroidCommonPlugin : Plugin<Project> {

  override fun apply(project: Project) {
    project.pluginManager.apply(SpotlessPlugin::class)
    project.pluginManager.apply(SortDependenciesPlugin::class)
    listOf("com.android.application", "com.android.library", "com.android.test").forEach { id ->
      project.pluginManager.withPlugin(id) { configureAndroid(project) }
    }
  }

  private fun configureAndroid(project: Project) {
    project.configureSlimTests()
    project.pluginManager.apply(AndroidCacheFixPlugin::class)
    project.extensions.configure<CommonExtension> {
      compileSdk {
        version =
          release(COMPILE_SDK) {
            minorApiLevel = COMPILE_SDK_MINOR
          }
      }
      defaultConfig.apply {
        // Required by Metro, I don't care for this to be more broadly usable at the expense of my
        // personal development experience.
        minSdk = 28
      }

      packaging.apply {
        resources.excludes.add("**/*.version")
        resources.excludes.add("**/*.txt")
        resources.excludes.add("**/*.kotlin_module")
        resources.excludes.add("**/plugin.properties")
        resources.excludes.add("**/META-INF/AL2.0")
        resources.excludes.add("**/META-INF/LGPL2.1")
        // JUnit artifacts contain duplicate IDE configuration metadata, not runtime resources.
        resources.excludes.add("META-INF/junit-platform-configuration-metadata.json")
      }

      testOptions.apply {
        animationsDisabled = true
        unitTests.isReturnDefaultValues = true
      }

      buildFeatures.buildConfig = true

      buildTypes.configureEach {
        when (name) {
          "release" -> {
            buildConfigField("String", "DEEPLINK_SCHEME", "\"claw\"")
            buildConfigField("boolean", "ENABLE_LOGS", "false")
          }
          "debug" -> {
            buildConfigField("String", "DEEPLINK_SCHEME", "\"claw-debug\"")
            buildConfigField("boolean", "ENABLE_LOGS", "true")
          }
          "internal" -> {
            buildConfigField("String", "DEEPLINK_SCHEME", "\"claw\"")
            buildConfigField("boolean", "ENABLE_LOGS", "true")
          }
        }
      }
    }
    project.extensions.findByType<ApplicationExtension>()?.lint?.configureLint(project)
    project.extensions.findByType<LibraryExtension>()?.lint?.configureLint(project)
    val libs = project.extensions.getByName("libs") as LibrariesForLibs
    project.dependencies.addProvider("lintChecks", libs.android.security.lints)
    project.dependencies.addProvider("lintChecks", libs.slack.compose.lints)
    project.dependencies.addProvider("lintChecks", libs.slack.lints)
  }

  private fun Project.configureSlimTests() {
    if (!providers.gradleProperty("slimTests").isPresent) {
      return
    }
    // Disable unit test tasks on the release build type for Android Library projects
    extensions.findByType<LibraryAndroidComponentsExtension>()?.run {
      beforeVariants(selector().withBuildType("release"), ::disableTestsForVariant)
    }

    // Disable unit test tasks on the release build type for Android Application projects.
    extensions.findByType<ApplicationAndroidComponentsExtension>()?.run {
      beforeVariants(selector().withBuildType("release"), ::disableTestsForVariant)
    }
  }

  private fun <T> disableTestsForVariant(variant: T)
    where T : HasUnitTestBuilder, T : HasAndroidTestBuilder {
    variant.enableAndroidTest = false
    variant.enableUnitTest = false
  }
}
