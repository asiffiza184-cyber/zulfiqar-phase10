#!/usr/bin/env python3
"""Release-boundary and source checks for Integration Phase 4 ledger integrity."""
from __future__ import annotations
import json
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SERVER_ZIP = ROOT / "app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip"
MANIFEST = ROOT / "app/src/main/assets/server/server-package.json"

def read(path: str) -> str:
    return (ROOT / path).read_text(encoding="utf-8")

checks: list[tuple[str, bool]] = []
def check(name: str, ok: bool) -> None:
    checks.append((name, bool(ok)))

build = read("app/build.gradle.kts")
exporter = read("app/src/main/java/com/zulfiqaresports/app/server/ServerPackageExporter.kt")
manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))
check("Android app version is 0.31.0-major-scoring / code 31", 'versionName = "0.31.0-major-scoring"' in build and "versionCode = 31" in build)
check("Bundled server package version is 1.3.0 while API remains 1.3.0", manifest.get("packageVersion") == "1.3.0" and manifest.get("apiVersion") == "1.3.0" and 'PACKAGE_VERSION = "1.3.0"' in exporter)
check("Manifest declares sync ledger schema version 3", manifest.get("syncLedgerSchemaVersion") == 3)
check("Android Room schema is 12 with non-destructive Duo/Squad scoring migration", "version = ZFQ_DATABASE_SCHEMA_VERSION" in read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt") and "const val ZFQ_DATABASE_SCHEMA_VERSION = 12" in read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt") and "MIGRATION_10_11" in read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt") and "MIGRATION_11_12" in read("app/src/main/java/com/zulfiqaresports/app/data/local/ZulfiqarDatabase.kt"))

with zipfile.ZipFile(SERVER_ZIP) as archive:
    schema = archive.read("ZULFIQAR-E-SPORTS-SERVER/backend/app/ledger_schema.py").decode()
    runtime_test = archive.read("ZULFIQAR-E-SPORTS-SERVER/backend/tests/test_ledger_runtime.py").decode()
    migration_test = archive.read("ZULFIQAR-E-SPORTS-SERVER/backend/tests/test_ledger_schema_stdlib.py").decode()
    security = archive.read("ZULFIQAR-E-SPORTS-SERVER/backend/app/security.py").decode()
    main = archive.read("ZULFIQAR-E-SPORTS-SERVER/backend/app/main.py").decode()
    check("Server ledger schema is version 3", "LEDGER_SCHEMA_VERSION = 3" in schema)
    check("Migration 3 recreates entity-head insert guard", "def _migration_3" in schema and "DROP TRIGGER IF EXISTS entity_heads_validate_insert" in schema)
    check("Corrected insert trigger only guards genuinely new heads", "WHEN NOT EXISTS" in schema and "entity_heads_validate_update" in schema)
    check("Schema regression covers v2 trigger migration and UPSERT", "PRAGMA user_version=2" in migration_test and "ON CONFLICT(entity_type,entity_id) DO UPDATE" in migration_test)
    check("Ledger runtime test advances an existing entity to version 2", '"accepted", 1' in runtime_test and 'version=2' in runtime_test)
    check("Refresh extends access expiry monotonically", "max(access_expires_at, int(row[\"expires_at\"]) + 1)" in security)
    check("Server record-sync release gate remains OFF", "RECORD_SYNC_RELEASE_ENABLED = False" in main and manifest.get("recordSynchronizationEnabledByServerRelease") is False)
    check("Embedded server archive CRC passes", archive.testzip() is None)

failed = [name for name, ok in checks if not ok]
for name, ok in checks:
    print(f"{'PASS' if ok else 'FAIL'}: {name}")
print(f"\nPhase 4 ledger integrity validation: {len(checks)-len(failed)}/{len(checks)} passed")
if failed:
    raise SystemExit(1)
