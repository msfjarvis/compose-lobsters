# `androidx.test.backup:backup-host:1.0.0-alpha07` `BackupTransportMode.LOCAL` Reproducer

Minimal standalone Gradle project reproducing a regression in `androidx.test.backup:backup-host:1.0.0-alpha07` where `BackupTransportMode.LOCAL` backup + restore always fails on a device/emulator whose Backup Manager starts disabled (`bmgr enabled` reports `Backup Manager currently disabled`).

## Root Cause

In `androidx.test.backup.host.BackupLocalTransport.backup()` (`1.0.0-alpha07`), `bmgr backupnow @pm@ <package>` is wrapped in `withBackupManagerEnabled(state)`. When `state.isEnabled == false`, its cleanup block runs `bmgr enable false` immediately after `performBackup()` finishes.

On Android, disabling Backup Manager (`bmgr enable false`) triggers `BackupManagerService.initializeTransport()` across all transports, wiping `com.android.localtransport/.LocalTransport` storage (including `@pm@` and the app data that was just backed up). When `performRestore()` runs next, Android logs:

```text
BackupManagerService: [UserID:0] Backup enabled => false
BackupManagerService: Initializing (wiping) backup transport storage: com.android.localtransport/.LocalTransport
...
BackupManagerService: Required package metadata but got NO_MORE_PACKAGES
```

And `performRestore()` fails with:

```text
androidx.test.backup.host.BackupRestoreException: Restore of com.example.backuprepro from backup_local_....zip restored no app data: Android skipped the restore of com.example.backuprepro because package metadata (@pm@) is missing from the backup
```

## Steps to Reproduce

With an Android API 31+ emulator or device connected:

1. Ensure Backup Manager starts disabled (the default on fresh emulators):

   ```bash
   adb shell bmgr enable false
   ```

2. Run the backup test suite:

   ```bash
   ./gradlew :testDebugBackupTestDefaultTestSuite
   ```

   **Actual:** Fails at `device.performRestore(backupFile)` with `package metadata (@pm@) is missing from the backup` / `restoreFinished: -1000`.

3. Verify the same test passes when Backup Manager starts enabled (so `withBackupManagerEnabled` skips `bmgr enable false`):

   ```bash
   adb shell bmgr enable true
   ./gradlew :testDebugBackupTestDefaultTestSuite --rerun-tasks
   ```

   **Expected:** Passes regardless of whether Backup Manager started enabled or disabled.
