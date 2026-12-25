package com.example.backuprepro

import android.content.Context
import androidx.test.backup.BackupDeviceAction
import androidx.test.backup.BackupDeviceActionArgs
import androidx.test.backup.BackupDeviceActionResult

private const val PREFS_NAME = "backup_repro_prefs"
private const val PREF_KEY = "value"
private const val PREF_VALUE = "hello-backup"

class PopulatePrefAction : BackupDeviceAction {
  override fun execute(
    context: Context,
    args: BackupDeviceActionArgs,
  ): BackupDeviceActionResult {
    val committed =
      context
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(PREF_KEY, PREF_VALUE)
        .commit()
    return if (committed) {
      BackupDeviceActionResult.success()
    } else {
      BackupDeviceActionResult.failure("Failed to commit SharedPreferences")
    }
  }
}

class VerifyPrefAction : BackupDeviceAction {
  override fun execute(
    context: Context,
    args: BackupDeviceActionArgs,
  ): BackupDeviceActionResult {
    val actual = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(PREF_KEY, null)
    return if (actual == PREF_VALUE) {
      BackupDeviceActionResult.success()
    } else {
      BackupDeviceActionResult.failure("Expected '$PREF_VALUE', found '$actual'")
    }
  }
}
