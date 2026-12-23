/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.gradle

import org.gradle.accessors.dm.LibrariesForLibs
import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependency
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.kotlin.dsl.DependencyHandlerScope
import org.gradle.kotlin.dsl.exclude

/** Configures Truth and the JUnit runner used by each test source set. */
fun DependencyHandlerScope.addTestDependencies(project: Project) {
  val libs = project.extensions.getByName("libs") as LibrariesForLibs
  arrayOf("androidTest", "test")
    .filter { sourceSet -> project.configurations.findByName("${sourceSet}Implementation") != null }
    .forEach { sourceSet ->
      if (sourceSet == "test") {
        addProvider("${sourceSet}Implementation", platform(libs.junit.bom))
        addProvider("${sourceSet}Implementation", libs.junit.jupiter.api)
        addProvider("${sourceSet}RuntimeOnly", libs.junit.jupiter.engine)
        addProvider("${sourceSet}RuntimeOnly", libs.junit.platform.launcher)
      }
      addProvider<MinimalExternalModuleDependency, ExternalModuleDependency>(
        "${sourceSet}Implementation",
        libs.truth,
      ) {
        exclude(group = "junit", module = "junit")
      }
      val legacyConfiguration =
        if (sourceSet == "androidTest") "${sourceSet}Implementation" else "${sourceSet}RuntimeOnly"
      addProvider<MinimalExternalModuleDependency, ExternalModuleDependency>(
        legacyConfiguration,
        libs.junit.legacy,
      ) {
        // Instrumentation uses JUnit 4; Truth also needs it at runtime.
        // See https://github.com/google/truth/issues/333
        because("Android instrumentation and Truth require JUnit 4")
      }
    }
}
