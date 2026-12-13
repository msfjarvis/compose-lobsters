/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
import app.cash.zipline.gradle.ZiplineCompileTask
import app.cash.zipline.loader.SignatureAlgorithmId
import dev.msfjarvis.claw.gradle.ZiplineParserArtifacts
import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinJsIrLink

plugins {
  id("dev.msfjarvis.claw.kotlin-multiplatform")
  alias(libs.plugins.zipline)
}

kotlin {
  jvm()
  js {
    nodejs()
    binaries.executable()
  }

  sourceSets {
    commonMain {
      dependencies {
        api(projects.model)
        api(libs.zipline)

        implementation(libs.ksoup)
      }
    }
    jvmTest {
      dependencies {
        implementation(project.dependencies.testFixtures(projects.htmlTestFixtures))
        implementation(kotlin("test"))
      }
    }
    jsTest {
      dependencies {
        implementation(kotlin("test"))
      }
    }
  }
}

tasks.named<KotlinJsIrLink>("compileProductionExecutableKotlinJs") {
  // Kotlin 2.5.0 DCE moves Ksoup's formatting-element null check after its use,
  // crashing when a link occurs in a table cell. Keep this until the compiler is fixed.
  compilerOptions.freeCompilerArgs.add("-Xir-dce=false")
}

configurations.consumable("embeddedParserElements") {
  attributes {
    attribute(ZiplineParserArtifacts.formatAttribute, ZiplineParserArtifacts.PRODUCTION)
  }
  outgoing.artifact(
    tasks.named<ZiplineCompileTask>("compileProductionExecutableKotlinJsZipline").flatMap {
      it.outputDir
    }
  )
}

zipline {
  mainFunction.set("dev.msfjarvis.claw.parser.launchZipline")
  val signingKey = providers.environmentVariable("ZIPLINE_SIGNING_KEY").orNull
  if (signingKey != null) {
    signingKeys {
      create("key0") {
        algorithmId = SignatureAlgorithmId.Ed25519
        privateKeyHex = signingKey
      }
    }
  }
}
