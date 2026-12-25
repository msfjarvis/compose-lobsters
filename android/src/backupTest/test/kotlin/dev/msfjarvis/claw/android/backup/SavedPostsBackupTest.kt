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
import java.nio.file.Path
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.api.fail
import org.junit.jupiter.api.io.TempDir

private const val POPULATE_SAVED_POST_ACTION =
  "dev.msfjarvis.claw.android.backup.PopulateSavedPostAction"
private const val VERIFY_SAVED_POST_ACTION =
  "dev.msfjarvis.claw.android.backup.VerifySavedPostAction"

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
    val backupFile = device.performBackup(BackupTransportMode.LOCAL, outputDir)
    device.clearAppData()
    device.performRestore(backupFile)

    device.runOnDevice(VERIFY_SAVED_POST_ACTION).assertSuccess()
  }
}

private fun BackupActionResult.assertSuccess() {
  if (this is BackupActionResult.Failure) fail(errorMessage)
}
