#!/usr/bin/env python3
"""Static release-boundary checks for Phase 3 installation authorization."""
from __future__ import annotations
import hashlib
import json
import re
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ANDROID = ROOT / "app/src/main/java/com/zulfiqaresports/app"
SERVER_ZIP = ROOT / "app/src/main/assets/server/ZULFIQAR-E-SPORTS-SERVER-SOURCE.zip"
MANIFEST = ROOT / "app/src/main/assets/server/server-package.json"

checks: list[tuple[str, bool]] = []
def check(name: str, condition: bool) -> None:
    checks.append((name, bool(condition)))
def read(rel: str) -> str:
    return (ROOT / rel).read_text(encoding="utf-8")

build = read("app/build.gradle.kts")
main = read("app/src/main/java/com/zulfiqaresports/app/MainActivity.kt")
identity = read("app/src/main/java/com/zulfiqaresports/app/sync/runtime/DeviceIdentity.kt")
security_api = read("app/src/main/java/com/zulfiqaresports/app/security/api/AdminSecurityApiClient.kt")
sync_api = read("app/src/main/java/com/zulfiqaresports/app/sync/api/SyncApiClient.kt")
sync_gate = read("app/src/main/java/com/zulfiqaresports/app/sync/worker/RecordSyncGate.kt")
screen = read("app/src/main/java/com/zulfiqaresports/app/ui/screens/ServerConnectionScreen.kt")
connection = read("app/src/main/java/com/zulfiqaresports/app/sync/api/ServerConnectionClient.kt")
exporter = read("app/src/main/java/com/zulfiqaresports/app/server/ServerPackageExporter.kt")
manifest = json.loads(MANIFEST.read_text(encoding="utf-8"))

check("Current Android release is 0.31.0-major-scoring / code 31", 'versionName = "0.31.0-major-scoring"' in build and "versionCode = 31" in build)
check("Installation identity is a random UUID, not Android hardware ID", 'UUID.randomUUID()' in identity and 'ANDROID_ID' not in identity)
check("Device token uses SecureRandom 32-byte entropy", 'ByteArray(32)' in security_api and 'SecureRandom().nextBytes(bytes)' in security_api)
check("Device token is stored via existing encrypted secret store", 'secretStore.put(DEVICE_TOKEN_KEY, token)' in security_api and 'secretStore.get(DEVICE_TOKEN_KEY)' in security_api)
check("Sign-out retains installation token and endpoint switch clears it", 'clearLocalDeviceAuthorizationToken' in main and 'clearStoredSession(serverSecretStore)' in main)
check("Connection handshake rejects Phase 2 server API versions below 1.3.0", 'supportsDeviceAuthorizationApi(apiVersion)' in connection and 'Server API 1.3.0 or newer is required' in connection)
check("Device registration / status / Owner approve-revoke client calls exist", all(path in security_api for path in ('/v1/devices/request', '/status', '/approve', '/revoke')))
check("Sync client binds device ID and device token header", 'X-ZFQ-Device-Token' in sync_api and 'deviceId=$' in sync_api)
check("Android record sync gate remains explicitly OFF", 'const val ENABLED: Boolean = false' in sync_gate)
check("Settings UI exposes pending request and Owner-only approve/revoke", all(t in screen for t in ('Device authorization', 'REQUEST THIS DEVICE AUTHORIZATION', 'APPROVE ', 'REVOKE ', 'AdminRole.OWNER')))
check("Revocation requires confirmation dialog", 'AlertDialog(' in screen and 'Revoke device authorization?' in screen)
check("Main Activity never claims device approval enables sync in this release", 'Record synchronization remains disabled in this app and server release.' in main)
check("Embedded server package is 1.3.0 and API remains 1.3.0", manifest.get('packageVersion') == '1.3.0' and manifest.get('apiVersion') == '1.3.0' and 'PACKAGE_VERSION = "1.3.0"' in exporter)

with zipfile.ZipFile(SERVER_ZIP) as archive:
    names = set(archive.namelist())
    security = archive.read('ZULFIQAR-E-SPORTS-SERVER/backend/app/security.py').decode()
    routes = archive.read('ZULFIQAR-E-SPORTS-SERVER/backend/app/device_routes.py').decode()
    server_main = archive.read('ZULFIQAR-E-SPORTS-SERVER/backend/app/main.py').decode()
    check("Embedded server contains installation registration API", 'prefix="/v1/devices"' in routes and '@router.post("/request")' in routes)
    check("Server security schema is version 3 and stores token hash only", 'PRAGMA user_version=3' in security and 'token_hash BLOB NOT NULL UNIQUE' in security and 'hashlib.sha256' in security)
    check("Server compares device token hashes in constant time", 'hmac.compare_digest' in security)
    check("Only Owner can list, approve and revoke devices", routes.count('Depends(require_roles("owner"))') >= 3 and all(fn in routes for fn in ("list_registered_devices", "approve_device", "revoke_device")))
    check("Server enforces installation authorization on push, pull and snapshots", server_main.count('validate_device_authorization(') >= 3)
    check("Server release gate state is read and displayed separately from the app gate", 'recordSyncEnabledByServerRelease = response.optBoolean("recordSyncEnabledByServerRelease", false)' in security_api and 'Record sync gates: App' in screen)
    check("Server release gate is OFF and returns RECORD_SYNC_DISABLED", 'RECORD_SYNC_RELEASE_ENABLED = False' in server_main and 'RECORD_SYNC_DISABLED' in server_main and manifest.get('recordSynchronizationEnabledByServerRelease') is False)
    check("No runtime DB, .env or private key shipped in bundled server ZIP", not any(any(token in n.lower() for token in ('/data/', '.sqlite', '.db', '.pem', '.key')) for n in names) and all(n.endswith('.env.example') or n.endswith('.env.hosted.example') or '/.env' not in n for n in names))
    check("Embedded server archive CRC passes", archive.testzip() is None)

actual_size = SERVER_ZIP.stat().st_size
actual_sha = hashlib.sha256(SERVER_ZIP.read_bytes()).hexdigest()
check("Embedded server package exact size and SHA-256 match manifest", actual_size == manifest.get('sizeBytes') and actual_sha == manifest.get('sha256'))
check("Exporter verifies current package size and SHA-256", re.search(r'EXPECTED_SIZE_BYTES = [0-9_]+L', exporter) is not None and actual_sha in exporter and str(actual_size).replace(',', '') == re.search(r'EXPECTED_SIZE_BYTES = ([0-9_]+)L', exporter).group(1).replace('_', ''))

for name, passed in checks:
    print(f"{'PASS' if passed else 'FAIL'}: {name}")
failed = [name for name, passed in checks if not passed]
print(f"\nPhase 3 device authorization validation: {len(checks)-len(failed)}/{len(checks)} passed")
if failed:
    raise SystemExit(1)
