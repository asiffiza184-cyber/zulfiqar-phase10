#!/usr/bin/env python3
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
APP = ROOT / "app/src/main/java/com/zulfiqaresports/app"
checks = []


def check(name: str, condition: bool) -> None:
    checks.append((name, condition))
    print(f"{'PASS' if condition else 'FAIL'}: {name}")


database = (APP / "data/local/ZulfiqarDatabase.kt").read_text()
local_storage = (APP / "ui/screens/LocalStorageScreen.kt").read_text()
main_activity = (ROOT / "app/src/main/java/com/zulfiqaresports/app/MainActivity.kt").read_text()
player_dao = (APP / "data/local/PlayerDao.kt").read_text()
record_dao = (APP / "data/local/RecordDao.kt").read_text()
feature_store = (APP / "settings/OptionalFeatureStore.kt").read_text()
feature_screen = (APP / "ui/screens/FeatureManagementScreen.kt").read_text()
settings_screen = (APP / "ui/screens/SettingsScreen.kt").read_text()
more_screen = (APP / "ui/screens/MoreScreen.kt").read_text()
bulk_screen = (APP / "ui/screens/BulkStatisticsScreen.kt").read_text()
backup_screen = (APP / "security/backup/BackupScreen.kt").read_text()
player_screen = (APP / "ui/screens/PlayersScreen.kt").read_text()
preferences_screen = (APP / "ui/screens/AppPreferencesScreen.kt").read_text()
backup_preferences = (APP / "security/backup/auto/AutomaticBackupPreferences.kt").read_text()
scoring_rules = (APP / "ui/screens/ScoringRulesScreen.kt").read_text()

check("Room schema version has one constant source", "const val ZFQ_DATABASE_SCHEMA_VERSION = 12" in database and "version = ZFQ_DATABASE_SCHEMA_VERSION" in database)
check("Local database page displays actual schema constant", "schemaVersion: Int" in local_storage and 'SettingsValueRow("Schema version", schemaVersion.toString())' in local_storage and '"Schema version", "9"' not in local_storage)
check("Player count is queried as a scalar", "fun observePlayerCount(): Flow<Int>" in player_dao and "observePlayerCount().collectAsState(initial = 0)" in main_activity)
check("Record count is queried as a scalar", "fun observeRecordCount(): Flow<Int>" in record_dao and "observeRecordCount().collectAsState(initial = 0)" in main_activity)
check("Local storage no longer collects full player/record viewmodel lists", "playerRegistryViewModel.players.collectAsState()" not in main_activity and "recordWorkflowViewModel.records.collectAsState()" not in main_activity[main_activity.find("Destination.LOCAL_STORAGE -> {"):main_activity.find("Destination.LOCAL_ACTIVITY ->")])
check("Optional feature store persists three manageable tools", all(x in feature_store for x in ["SERVER_MANAGEMENT", "CSV_TOOLS", "AUTOMATIC_BACKUPS", "restoreDefaults"]))
check("Feature manager documents protected core and non-destructive disable", "Protected core features" in feature_screen and "does not delete records, backups or installed app code" in feature_screen)
check("Feature manager is reachable from Settings", "FEATURE_MANAGEMENT" in main_activity and "onOpenFeatureManagement" in settings_screen)
check("Server shortcut is conditional in both Settings and More", "if (serverManagementEnabled)" in settings_screen and "if (serverManagementEnabled)" in more_screen)
check("CSV controls are hidden when CSV module is disabled", "if (csvToolsEnabled)" in bulk_screen and "csvToolsEnabled = optionalFeatureFlags.csvToolsEnabled" in main_activity)
check("Scheduled backups are cancellable and optional UI is gated", "AutomaticBackupScheduler.disable(context)" in main_activity and "if (automaticBackupToolsEnabled)" in backup_screen)
check("Portable encrypted backup stays outside optional section", backup_screen.find('if (automaticBackupToolsEnabled)') < backup_screen.find('SettingsSectionLabel("PORTABLE ENCRYPTED BACKUP"'))
check("Compact cramped player rows have been removed", "compactPlayerRows" not in player_screen and "Compact player rows" not in preferences_screen)
check("Player rows keep comfortable spacing and readable text", "Arrangement.spacedBy(11.dp)" in player_screen and "fontSize = 15.sp" in player_screen)
snapshot_body = backup_preferences[backup_preferences.find("fun snapshot(context: Context)"):backup_preferences.find("companion object", backup_preferences.find("fun snapshot(context: Context)"))]
check("Backup status scans the snapshot directory once", "val backups = AutoBackupFileStore(context).listBackups()" in snapshot_body and "backupCount = backups.size" in snapshot_body and snapshot_body.count("listBackups()") == 1)
check("Scoring rules page describes all three modes", all(mode in scoring_rules for mode in ["BR SOLO", "BR DUO", "BR SQUAD", "CLASH SQUAD", "LONE WOLF"]))

failed = [name for name, passed in checks if not passed]
print(f"\nPhase 8 performance/features checks: {len(checks) - len(failed)}/{len(checks)} passed")
if failed:
    raise SystemExit(1)
