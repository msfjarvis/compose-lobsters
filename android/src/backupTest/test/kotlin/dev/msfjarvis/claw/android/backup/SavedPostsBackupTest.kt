/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.backup

import androidx.test.backup.host.BackupActionResult
import androidx.test.backup.host.BackupRestoreConfig
import androidx.test.backup.host.BackupRestoreController
import androidx.test.backup.host.BackupRestoreExtension
import androidx.test.backup.host.BackupTransportMode
import java.io.File
import java.nio.file.Path
import java.util.Properties
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.fail
import org.junit.jupiter.api.io.TempDir

private const val POPULATE_SAVED_POST_ACTION =
  "dev.msfjarvis.claw.android.backup.PopulateSavedPostAction"
private const val VERIFY_SAVED_POST_ACTION =
  "dev.msfjarvis.claw.android.backup.VerifySavedPostAction"
private const val SUITE_PROPERTIES_ENV = "com.android.junit.engine.input.parameters"
private const val ADB_EXECUTABLE_PROPERTY = "com.android.agp.test.ADB_EXECUTABLE"
private const val ADB_TIMEOUT_SECONDS = 30L

@ExtendWith(BackupRestoreExtension::class)
@BackupRestoreConfig(applicationId = "dev.msfjarvis.claw.android.debug")
class SavedPostsBackupTest {
  @Test
  fun savedPostSurvivesLocalBackupAndRestore(
    device: BackupRestoreController,
    @TempDir outputDir: Path,
  ): Unit = runBlocking {
    device.runOnDevice(POPULATE_SAVED_POST_ACTION).assertSuccess()

    device.stopApp()
    // Workaround for androidx.test.backup:backup-host 1.0.0-alpha07:
    // BackupLocalTransport.backup() calls `bmgr enable false` in cleanup when the device started
    // with Backup Manager disabled, which causes Android's BackupManagerService to wipe
    // LocalTransport storage (including `@pm@`) before performRestore() runs.
    withBackupManagerEnabled(device.serialNumber) {
      val backupFile = device.performBackup(BackupTransportMode.LOCAL, outputDir)
      device.clearAppData()
      device.performRestore(backupFile)
    }

    device.runOnDevice(VERIFY_SAVED_POST_ACTION).assertSuccess()
  }
}

private fun BackupActionResult.assertSuccess() {
  if (this is BackupActionResult.Failure) fail(errorMessage)
}

private suspend fun withBackupManagerEnabled(serialNumber: String, block: suspend () -> Unit) {
  val adb = resolveAdbExecutable()
  val enabledOutput = runAdbShell(adb, serialNumber, "bmgr", "enabled")
  val wasDisabled = enabledOutput.contains("Backup Manager currently disabled")
  if (wasDisabled) {
    val enableOutput = runAdbShell(adb, serialNumber, "bmgr", "enable", "true")
    check(enableOutput.contains("Backup Manager now enabled")) {
      "Failed to enable Backup Manager on $serialNumber: $enableOutput"
    }
  }
  var primaryError: Throwable? = null
  try {
    block()
  } catch (t: Throwable) {
    primaryError = t
    throw t
  } finally {
    if (wasDisabled) {
      try {
        val disableOutput = runAdbShell(adb, serialNumber, "bmgr", "enable", "false")
        check(disableOutput.contains("Backup Manager now disabled")) {
          "Failed to restore Backup Manager disabled state on $serialNumber: $disableOutput"
        }
      } catch (cleanupError: Throwable) {
        if (primaryError != null) {
          primaryError.addSuppressed(cleanupError)
        } else {
          throw cleanupError
        }
      }
    }
  }
}

private fun resolveAdbExecutable(): String {
  val suitePropertiesPath = System.getenv(SUITE_PROPERTIES_ENV)
  if (!suitePropertiesPath.isNullOrBlank()) {
    val propertiesFile = File(suitePropertiesPath)
    if (propertiesFile.isFile) {
      val properties = Properties()
      propertiesFile.reader(Charsets.UTF_8).use(properties::load)
      val adb = properties.getProperty(ADB_EXECUTABLE_PROPERTY)
      if (!adb.isNullOrBlank()) return adb
    }
  }
  val sdkRoot = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
  if (!sdkRoot.isNullOrBlank()) {
    val isWindows = System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)
    val adbFile = File(sdkRoot, "platform-tools/${if (isWindows) "adb.exe" else "adb"}")
    if (adbFile.isFile) return adbFile.absolutePath
  }
  return "adb"
}

private fun runAdbShell(adb: String, serialNumber: String, vararg args: String): String {
  val command = listOf(adb, "-s", serialNumber, "shell") + args
  val process = ProcessBuilder(command).redirectErrorStream(true).start()
  val output = StringBuilder()
  val reader = Thread {
    process.inputStream.bufferedReader(Charsets.UTF_8).use { output.append(it.readText()) }
  }
    .apply { start() }
  val finished = process.waitFor(ADB_TIMEOUT_SECONDS, TimeUnit.SECONDS)
  if (!finished) {
    process.destroyForcibly()
    reader.join(TimeUnit.SECONDS.toMillis(5))
    error("Timed out running `${command.joinToString(" ")}`:\n$output")
  }
  reader.join(TimeUnit.SECONDS.toMillis(5))
  val exitCode = process.exitValue()
  check(exitCode == 0) {
    "Command `${command.joinToString(" ")}` exited with $exitCode:\n$output"
  }
  return output.toString().trim()
}
