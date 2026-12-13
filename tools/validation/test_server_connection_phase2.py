"""Structural checks for hosted connection, authenticated monitoring and offline gate."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ANDROID = ROOT / "app/src/main/java/com/zulfiqaresports/app"

endpoint = (ANDROID / "sync/runtime/ServerEndpointPolicy.kt").read_text(encoding="utf-8")
health = (ANDROID / "sync/api/ServerConnectionClient.kt").read_text(encoding="utf-8")
admin = (ANDROID / "security/api/AdminSecurityApiClient.kt").read_text(encoding="utf-8")
screen = (ANDROID / "ui/screens/ServerConnectionScreen.kt").read_text(encoding="utf-8")
main = (ANDROID / "MainActivity.kt").read_text(encoding="utf-8")
gate = (ANDROID / "sync/worker/RecordSyncGate.kt").read_text(encoding="utf-8")
server_exporter = (ANDROID / "server/ServerPackageExporter.kt").read_text(encoding="utf-8")

checks = {
    "remote HTTP rejected; only HTTPS remote or same-phone loopback allowed":
        'scheme == "https" || localHttp' in endpoint and "Remote server ke liye HTTPS" in endpoint,
    "health handshake measures server response latency":
        "responseTimeMillis" in health and "SystemClock.elapsedRealtime()" in health,
    "authenticated server monitoring endpoint is queried":
        '"/v1/server/status"' in admin and "serverRuntimeStatus()" in admin,
    "monitoring parses both database states and provider queue counters":
        all(token in admin for token in ("syncLedger", "adminSecurity", "pendingDeliveries", "failedDeliveries")),
    "server page offers monitoring refresh and health details":
        "REFRESH SERVER MONITORING" in screen and "Sync database:" in screen and "Provider queue:" in screen,
    "hosted domain guidance appears in server management UI":
        "https://your-domain.com" in screen and "trusted proxy" in screen,
    "monitoring loads after sign-in and endpoint switch clears old status":
        "loadServerMonitoring" in main and "serverRuntimeStatus = null" in main and "AdminSecurityApiClient.clearStoredSession" in main,
    "app record synchronization release gate stays OFF":
        "const val ENABLED: Boolean = false" in gate,
    "Server ZIP stays inside Android app at v1.3.0":
        'const val PACKAGE_VERSION = "1.3.0"' in server_exporter and "ServerPackageExporter.export(context, destination)" in main,
}

for label, passed in checks.items():
    print(f"{'PASS' if passed else 'FAIL'}: {label}")
print(f"\nPhase 2 Android server integration checks: {sum(checks.values())}/{len(checks)} passed")
if not all(checks.values()):
    raise SystemExit(1)
