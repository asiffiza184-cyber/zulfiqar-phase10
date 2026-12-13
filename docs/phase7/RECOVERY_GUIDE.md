# Phase 7 — User Recovery Guide

## To protect data before reinstalling or changing phones

1. Open **Settings → Backup & Restore**.
2. Under **Portable Encrypted Backup**, enter a strong passphrase of at least 12 characters and confirm it.
3. Choose **Create Portable Backup** and save the `.zfqbackup` file to a folder outside the app's private storage.
4. Keep the passphrase separately. Do not store it only inside the same phone.
5. Verify that the saved file is present in the chosen folder before uninstalling or resetting the device.

Automatic backups are useful for routine recovery on the same installation, but they are removed by uninstall/app-data clearing and cannot be transferred to a new phone because their key is tied to Android Keystore on that installation.

## To restore

1. Open **Settings → Backup & Restore**.
2. Select **Restore Portable Backup** or **Verify & Restore Latest Auto Backup**.
3. Check the preview and confirm only when the correct backup is selected.
4. The app creates a verified safety snapshot of the current database before replacing it.
5. If verification fails, do not clear app data. Select another known-good portable backup or use an older automatic snapshot if available.

## Scheduling

Choose Daily or Weekly and enable automatic backup. Android can defer scheduled work to conserve battery. Use **Run Backup Now** for a fresh immediate snapshot, then refresh status to view the result.
