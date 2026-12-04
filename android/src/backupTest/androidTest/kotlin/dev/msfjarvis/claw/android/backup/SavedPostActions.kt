/*
 * Copyright © Harsh Shandilya.
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE file or at
 * https://opensource.org/licenses/MIT.
 */
package dev.msfjarvis.claw.android.backup

import android.content.Context
import androidx.test.backup.BackupDeviceAction
import androidx.test.backup.BackupDeviceActionArgs
import androidx.test.backup.BackupDeviceActionResult
import dev.msfjarvis.claw.database.injection.DatabaseModule
import dev.msfjarvis.claw.database.local.SavedPost

private val savedPost =
  SavedPost(
    shortId = "backup-restore-test",
    title = "Backup restore test post",
    url = "https://lobste.rs/s/backup-test",
    createdAt = "2026-01-01T00:00:00Z",
    commentCount = 0,
    commentsUrl = "https://lobste.rs/s/backup-test",
    submitterName = "backup-test",
    tags = listOf("test"),
    description = "Backup test description",
    userIsAuthor = false,
  )

class PopulateSavedPostAction : BackupDeviceAction {
  override val phase = BackupDeviceAction.PHASE_POPULATE

  override fun execute(
    context: Context,
    args: BackupDeviceActionArgs,
  ): BackupDeviceActionResult {
    DatabaseModule.provideDatabase(context).savedPostQueries.insertOrReplacePost(savedPost)
    return BackupDeviceActionResult.success()
  }
}

class VerifySavedPostAction : BackupDeviceAction {
  override val phase = BackupDeviceAction.PHASE_VERIFY

  override fun execute(
    context: Context,
    args: BackupDeviceActionArgs,
  ): BackupDeviceActionResult {
    if (!context.getDatabasePath("SavedPosts.db").exists()) {
      return BackupDeviceActionResult.failure("SavedPosts.db was not restored")
    }
    val restored =
      DatabaseModule.provideDatabase(context).savedPostQueries.selectAllPosts().executeAsList()
    return if (restored == listOf(savedPost)) {
      BackupDeviceActionResult.success()
    } else {
      BackupDeviceActionResult.failure("Expected $savedPost, found $restored")
    }
  }
}
