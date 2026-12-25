package com.example.backuprepro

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

private const val POPULATE_ACTION = "com.example.backuprepro.PopulatePrefAction"
private const val VERIFY_ACTION = "com.example.backuprepro.VerifyPrefAction"

@ExtendWith(BackupRestoreExtension::class)
@BackupRestoreConfig(applicationId = "com.example.backuprepro")
class LocalBackupRestoreReproTest {
  @Test
  fun localBackupAndRestoreFailsWhenBackupManagerStartsDisabled(
    device: BackupRestoreController,
    @TempDir outputDir: Path,
  ): Unit = runBlocking {
    device.runOnDevice(POPULATE_ACTION).assertSuccess()

    device.stopApp()
    val backupFile = device.performBackup(BackupTransportMode.LOCAL, outputDir)
    device.clearAppData()
    device.performRestore(backupFile)

    device.runOnDevice(VERIFY_ACTION).assertSuccess()
  }
}

private fun BackupActionResult.assertSuccess() {
  if (this is BackupActionResult.Failure) fail(errorMessage)
}
