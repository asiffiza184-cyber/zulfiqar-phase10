package com.zulfiqaresports.app

import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.zulfiqaresports.app.results.export.ResultExportService
import com.zulfiqaresports.app.data.csv.CsvImportPreview
import com.zulfiqaresports.app.results.model.ResultPlayer
import com.zulfiqaresports.app.results.model.ResultTeam
import com.zulfiqaresports.app.results.model.ResultTeamMember
import com.zulfiqaresports.app.results.model.ResultReport
import com.zulfiqaresports.app.results.ui.ResultsScreen as ExportResultsScreen
import com.zulfiqaresports.app.security.PrivateScreenPolicy
import com.zulfiqaresports.app.security.api.AdminSecurityApiClient
import com.zulfiqaresports.app.security.api.AdminSession
import com.zulfiqaresports.app.security.api.DeviceAuthorizationInfo
import com.zulfiqaresports.app.security.api.SecurityApiException
import com.zulfiqaresports.app.security.api.ServerRuntimeStatus
import com.zulfiqaresports.app.security.crypto.AndroidKeystoreSecretStore
import com.zulfiqaresports.app.sync.api.ServerConnectionClient
import com.zulfiqaresports.app.sync.api.ServerHealthInfo
import com.zulfiqaresports.app.sync.runtime.ServerEndpointStore
import com.zulfiqaresports.app.sync.runtime.DeviceIdentity
import com.zulfiqaresports.app.security.access.AdminRole
import com.zulfiqaresports.app.sync.runtime.ServerEndpointPolicy
import com.zulfiqaresports.app.server.ServerPackageExporter
import com.zulfiqaresports.app.security.audit.AuditActorStore
import com.zulfiqaresports.app.security.audit.LocalActivityScreen
import com.zulfiqaresports.app.security.backup.BackupScreen
import com.zulfiqaresports.app.security.backup.DecodedBackup
import com.zulfiqaresports.app.security.backup.RestoreConfirmScreen
import com.zulfiqaresports.app.security.backup.auto.AutomaticBackupPreferences
import com.zulfiqaresports.app.security.backup.auto.AutomaticBackupScheduler
import com.zulfiqaresports.app.security.backup.auto.AutomaticBackupService
import com.zulfiqaresports.app.security.backup.auto.AutoBackupFileStore
import com.zulfiqaresports.app.ui.players.PlayerRegistryViewModel
import com.zulfiqaresports.app.ui.records.RecordWorkflowViewModel
import com.zulfiqaresports.app.ui.screens.HomeScreen
import com.zulfiqaresports.app.ui.screens.MoreScreen
import com.zulfiqaresports.app.ui.screens.BulkStatisticsScreen
import com.zulfiqaresports.app.ui.screens.CsvImportPreviewScreen
import com.zulfiqaresports.app.ui.screens.LocalStorageScreen
import com.zulfiqaresports.app.ui.screens.MatchStatisticsScreen
import com.zulfiqaresports.app.ui.screens.NewRecordScreen
import com.zulfiqaresports.app.ui.screens.PlayersScreen
import com.zulfiqaresports.app.ui.screens.PlayerProfileScreen
import com.zulfiqaresports.app.ui.screens.RecordEditorScreen
import com.zulfiqaresports.app.ui.screens.RecordRankingScreen
import com.zulfiqaresports.app.ui.screens.BrTeamRankingScreen
import com.zulfiqaresports.app.ui.screens.CsMatchResultScreen
import com.zulfiqaresports.app.ui.screens.CsTeamRankingScreen
import com.zulfiqaresports.app.ui.screens.LoneWolfMatchResultScreen
import com.zulfiqaresports.app.ui.screens.LoneWolfTeamRankingScreen
import com.zulfiqaresports.app.ui.screens.RecordReviewScreen
import com.zulfiqaresports.app.ui.screens.RecordsScreen
import com.zulfiqaresports.app.ui.screens.ResultsScreen
import com.zulfiqaresports.app.ui.screens.ScoringRulesScreen
import com.zulfiqaresports.app.ui.screens.SettingsScreen
import com.zulfiqaresports.app.ui.screens.FeatureManagementScreen
import com.zulfiqaresports.app.ui.screens.AppPreferencesScreen
import com.zulfiqaresports.app.ui.screens.PrivacySecurityScreen
import com.zulfiqaresports.app.ui.screens.AboutScreen
import com.zulfiqaresports.app.ui.screens.ServerConnectionScreen
import com.zulfiqaresports.app.settings.AppPreferenceStore
import com.zulfiqaresports.app.settings.OptionalFeature
import com.zulfiqaresports.app.settings.OptionalFeatureFlags
import com.zulfiqaresports.app.settings.OptionalFeatureStore
import com.zulfiqaresports.app.data.local.ZFQ_DATABASE_SCHEMA_VERSION
import com.zulfiqaresports.app.ui.theme.ZulfiqarTheme
import com.zulfiqaresports.app.ui.navigation.NavigationStack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Destination {
    HOME, RECORDS, PLAYERS, PLAYER_PROFILE, RESULTS, MORE, SETTINGS, SCORING_RULES, RECORD_RANKING,
    NEW_RECORD, RECORD_EDITOR, RECORD_REVIEW, MATCH_STATS, CS_MATCH_RESULT, LONE_WOLF_MATCH_RESULT, BULK_STATISTICS, CSV_IMPORT_PREVIEW, FINAL_REPORT,
    LOCAL_STORAGE, LOCAL_ACTIVITY, BACKUP, RESTORE_CONFIRM,
    APP_PREFERENCES, FEATURE_MANAGEMENT, PRIVACY_SECURITY, ABOUT, SERVER_CONNECTION
}

class MainActivity : ComponentActivity() {
    private val playerRegistryViewModel: PlayerRegistryViewModel by lazy {
        ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory.getInstance(application))
            .get(PlayerRegistryViewModel::class.java)
    }
    private val recordWorkflowViewModel: RecordWorkflowViewModel by lazy {
        ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory.getInstance(application))
            .get(RecordWorkflowViewModel::class.java)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 9, 12)
        window.navigationBarColor = android.graphics.Color.rgb(8, 9, 12)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        PrivateScreenPolicy.enable(this)
        setContent { ZulfiqarTheme { ZulfiqarApp(playerRegistryViewModel, recordWorkflowViewModel) } }
    }
}

@Composable
private fun ZulfiqarApp(
    playerRegistryViewModel: PlayerRegistryViewModel,
    recordWorkflowViewModel: RecordWorkflowViewModel
) {
    val context = LocalContext.current
    val appPreferences = remember(context) { AppPreferenceStore(context) }
    val optionalFeatureStore = remember(context) { OptionalFeatureStore(context) }
    var optionalFeatureFlags by remember(context) { mutableStateOf(optionalFeatureStore.snapshot()) }
    val initialDestination = remember(appPreferences.startDestination) {
        runCatching { Destination.valueOf(appPreferences.startDestination) }.getOrDefault(Destination.HOME)
    }
    var navigationStack by rememberSaveable(stateSaver = NavigationStack.Saver) {
        mutableStateOf(NavigationStack.start(initialDestination.name))
    }
    val destination = runCatching { Destination.valueOf(navigationStack.current) }.getOrDefault(Destination.HOME)
    val rootDestinations = remember {
        setOf(Destination.HOME.name, Destination.RECORDS.name, Destination.PLAYERS.name, Destination.RESULTS.name, Destination.MORE.name)
    }
    val selectedRootDestination = navigationStack.rootSelection(rootDestinations, Destination.HOME.name)
    val navigate: (Destination) -> Unit = { target -> navigationStack = navigationStack.push(target.name) }
    val navigateRoot: (Destination) -> Unit = { target -> navigationStack = navigationStack.selectRoot(target.name) }
    val replaceDestination: (Destination) -> Unit = { target -> navigationStack = navigationStack.replaceCurrent(target.name) }
    var inspectedBackup by remember { mutableStateOf<DecodedBackup?>(null) }
    var csvImportPreview by remember { mutableStateOf<CsvImportPreview?>(null) }

    fun goBack() {
        when (destination) {
            Destination.PLAYER_PROFILE -> playerRegistryViewModel.closeProfile()
            Destination.RESTORE_CONFIRM -> {
                inspectedBackup?.entries?.values?.forEach { it.fill(0) }
                inspectedBackup = null
            }
            Destination.CSV_IMPORT_PREVIEW -> csvImportPreview = null
            else -> Unit
        }
        navigationStack = if (navigationStack.destinations.size > 1) {
            navigationStack.pop()
        } else {
            navigationStack.selectRoot(Destination.HOME.name)
        }
    }

    BackHandler(enabled = destination != Destination.HOME) { goBack() }
    val scope = rememberCoroutineScope()
    val serverEndpointStore = remember(context) { ServerEndpointStore(context) }
    val serverSecretStore = remember(context) { AndroidKeystoreSecretStore(context) }
    var serverUrl by remember(context) { mutableStateOf(serverEndpointStore.get()) }
    var serverHealth by remember { mutableStateOf<ServerHealthInfo?>(null) }
    var serverAdminSession by remember { mutableStateOf<AdminSession?>(null) }
    var serverRuntimeStatus by remember { mutableStateOf<ServerRuntimeStatus?>(null) }
    var serverMonitoringBusy by remember { mutableStateOf(false) }
    var serverMonitoringError by remember { mutableStateOf<String?>(null) }
    var serverBusy by remember { mutableStateOf(false) }
    var serverStatusMessage by remember { mutableStateOf<String?>(null) }
    var serverErrorMessage by remember { mutableStateOf<String?>(null) }
    var serverPackageExporting by remember { mutableStateOf(false) }
    val currentDeviceId = remember(context) { DeviceIdentity.get(context) }
    val currentDeviceName = remember { "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(80).ifBlank { "Android device" } }
    var serverDeviceInfo by remember { mutableStateOf<DeviceAuthorizationInfo?>(null) }
    var serverDevices by remember { mutableStateOf<List<DeviceAuthorizationInfo>>(emptyList()) }
    var serverDeviceBusy by remember { mutableStateOf(false) }
    var serverDeviceMessage by remember { mutableStateOf<String?>(null) }
    var serverDeviceError by remember { mutableStateOf<String?>(null) }

    var automaticBackupStatus by remember(context) {
        mutableStateOf(AutomaticBackupPreferences(context).snapshot(context))
    }

    var pendingExportReport by remember { mutableStateOf<ResultReport?>(null) }
    var pendingBackupPassphrase by remember { mutableStateOf<CharArray?>(null) }
    var backupBusy by remember { mutableStateOf(false) }
    var pendingCsvExport by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var csvImportBusy by remember { mutableStateOf(false) }

    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    fun exportBundledServerPackage(destination: Uri) {
        if (serverPackageExporting) return
        serverPackageExporting = true
        scope.launch {
            try {
                val exported = withContext(Dispatchers.IO) {
                    ServerPackageExporter.export(context, destination)
                }
                runCatching {
                    val actor = AuditActorStore.current(context)
                    AppRuntime.auditLogger(context).log(
                        actor.actorId,
                        actor.role,
                        "server.package_exported",
                        "server_package",
                        null,
                        mapOf(
                            "packageVersion" to exported.packageVersion,
                            "byteCount" to exported.bytesWritten.toString(),
                            "sha256" to exported.sha256
                        )
                    )
                }
                toast("Verified ZFQ Server ZIP exported successfully.")
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                toast("Server ZIP export failed: ${error.message ?: "unknown error"}")
            } finally {
                serverPackageExporting = false
            }
        }
    }

    suspend fun loadServerMonitoring(client: AdminSecurityApiClient) {
        serverMonitoringBusy = true
        serverMonitoringError = null
        try {
            serverRuntimeStatus = client.serverRuntimeStatus()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            serverRuntimeStatus = null
            serverMonitoringError = error.message ?: "Server monitoring could not be loaded"
        } finally {
            serverMonitoringBusy = false
        }
    }

    fun refreshServerMonitoring() {
        if (serverAdminSession == null || serverBusy || serverMonitoringBusy) return
        scope.launch {
            loadServerMonitoring(AdminSecurityApiClient(serverUrl, serverSecretStore))
        }
    }

    suspend fun loadDeviceAuthorization(client: AdminSecurityApiClient, session: AdminSession) {
        serverDeviceBusy = true
        serverDeviceError = null
        try {
            serverDeviceInfo = try {
                client.deviceAuthorizationStatus(currentDeviceId)
            } catch (error: SecurityApiException) {
                if (error.statusCode == 404) null else throw error
            }
            serverDevices = if (session.role == AdminRole.OWNER) client.listAuthorizedDevices() else emptyList()
            serverDeviceMessage = when (serverDeviceInfo?.status) {
                "PENDING" -> "This installation is waiting for Owner approval."
                "APPROVED" -> "This installation is Owner-approved. Record sync is still disabled in this app release."
                "REVOKED" -> "This installation was revoked. Request authorization again to create a new pending request."
                else -> "This installation has not requested authorization yet."
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            serverDeviceError = error.message ?: "Device authorization status could not be loaded"
        } finally {
            serverDeviceBusy = false
        }
    }

    fun refreshDeviceAuthorization() {
        val session = serverAdminSession ?: return
        if (serverDeviceBusy || serverBusy) return
        scope.launch { loadDeviceAuthorization(AdminSecurityApiClient(serverUrl, serverSecretStore), session) }
    }

    fun requestThisDeviceAuthorization() {
        val session = serverAdminSession ?: return
        if (serverDeviceBusy || serverBusy) return
        serverDeviceBusy = true
        serverDeviceError = null
        scope.launch {
            try {
                val client = AdminSecurityApiClient(serverUrl, serverSecretStore)
                val token = client.getOrCreateDeviceAuthorizationToken(forceNew = serverDeviceInfo?.status == "REVOKED")
                serverDeviceInfo = client.requestDeviceAuthorization(
                    currentDeviceId, currentDeviceName, "0.31.0-major-scoring", token
                )
                serverDeviceMessage = "Authorization request sent. An Owner must approve this installation."
                if (session.role == AdminRole.OWNER) serverDevices = client.listAuthorizedDevices()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                serverDeviceError = error.message ?: "Device authorization request failed"
            } finally {
                serverDeviceBusy = false
            }
        }
    }

    fun approveServerDevice(deviceId: String) {
        val session = serverAdminSession ?: return
        if (session.role != AdminRole.OWNER || serverDeviceBusy) return
        serverDeviceBusy = true
        scope.launch {
            try {
                val client = AdminSecurityApiClient(serverUrl, serverSecretStore)
                val approved = client.approveDevice(deviceId)
                serverDevices = client.listAuthorizedDevices()
                if (deviceId == currentDeviceId) serverDeviceInfo = approved
                serverDeviceMessage = "Device approved. Record synchronization remains disabled in this app and server release."
                serverDeviceError = null
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                serverDeviceError = error.message ?: "Device approval failed"
            } finally {
                serverDeviceBusy = false
            }
        }
    }

    fun revokeServerDevice(deviceId: String) {
        val session = serverAdminSession ?: return
        if (session.role != AdminRole.OWNER || serverDeviceBusy) return
        serverDeviceBusy = true
        scope.launch {
            try {
                val client = AdminSecurityApiClient(serverUrl, serverSecretStore)
                val revoked = client.revokeDevice(deviceId)
                serverDevices = client.listAuthorizedDevices()
                if (deviceId == currentDeviceId) serverDeviceInfo = revoked
                serverDeviceMessage = "Device authorization revoked. Future sync requests from it will be rejected."
                serverDeviceError = null
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                serverDeviceError = error.message ?: "Device revocation failed"
            } finally {
                serverDeviceBusy = false
            }
        }
    }

    fun testPersonalServer(rawUrl: String) {
        val normalized = runCatching { ServerEndpointPolicy.normalize(rawUrl) }
            .getOrElse { serverErrorMessage = it.message ?: "Server URL invalid hai"; return }
        val previousEndpoint = serverEndpointStore.get()
        val endpointChanged = previousEndpoint != normalized
        if (endpointChanged) {
            // The legacy token keys are device-global, so clear them before contacting
            // a different origin. Never present Server A's bearer/refresh token to Server B.
            AdminSecurityApiClient.clearStoredSession(serverSecretStore)
            AdminSecurityApiClient(normalized, serverSecretStore).clearLocalDeviceAuthorizationToken()
            serverDeviceInfo = null
            serverDevices = emptyList()
            serverDeviceMessage = null
            serverDeviceError = null
            serverRuntimeStatus = null
            serverMonitoringError = null
        }
        val savedEndpoint = runCatching { serverEndpointStore.save(normalized) }
            .getOrElse { serverErrorMessage = it.message ?: "Server URL save nahi hua"; return }
        serverUrl = savedEndpoint
        serverHealth = null
        serverAdminSession = null
        serverBusy = true
        serverErrorMessage = null
        serverStatusMessage = "Checking server health and data contract…"
        scope.launch {
            val result = runCatching { ServerConnectionClient(normalized).check() }
            result.onSuccess { info ->
                serverHealth = info
                serverStatusMessage = if (endpointChanged) {
                    "Server verified · contract v${info.contractVersion} · previous server session cleared; sign in to this server"
                } else {
                    "Server verified · contract v${info.contractVersion} · ${info.supportedEntities.size} data entities"
                }
                serverAdminSession = null
                serverRuntimeStatus = null
                serverMonitoringError = null
                val adminClient = AdminSecurityApiClient(normalized, serverSecretStore)
                if (adminClient.hasStoredSession()) {
                    try {
                        val session = adminClient.currentAdmin()
                        serverAdminSession = session
                        serverStatusMessage = "Connected · signed in as ${session.username} (${session.role.name.lowercase().replace('_', ' ')})"
                        loadServerMonitoring(adminClient)
                        loadDeviceAuthorization(adminClient, session)
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        serverStatusMessage = "Server is ready. Existing session needs one sign-in: ${error.message ?: "session expired"}"
                    }
                }
            }.onFailure { error ->
                serverHealth = null
                serverAdminSession = null
                serverRuntimeStatus = null
                serverMonitoringError = null
                serverStatusMessage = null
                serverErrorMessage = error.message ?: "Server connection failed"
            }
            serverBusy = false
        }
    }

    fun signInToPersonalServer(username: String, password: CharArray) {
        serverBusy = true
        serverErrorMessage = null
        scope.launch {
            val result = runCatching { AdminSecurityApiClient(serverUrl, serverSecretStore).login(username, password) }
            result.onSuccess { session ->
                serverAdminSession = session
                serverStatusMessage = "Signed in as ${session.username}. Encrypted session saved on this device."
                val client = AdminSecurityApiClient(serverUrl, serverSecretStore)
                loadServerMonitoring(client)
                loadDeviceAuthorization(client, session)
            }.onFailure { error ->
                serverAdminSession = null
                serverErrorMessage = error.message ?: "Server sign-in failed"
            }
            serverBusy = false
        }
    }

    fun disconnectPersonalServer() {
        serverBusy = true
        serverErrorMessage = null
        scope.launch {
            val result = runCatching { AdminSecurityApiClient(serverUrl, serverSecretStore).logout() }
            serverAdminSession = null
            serverRuntimeStatus = null
            serverMonitoringError = null
            serverDeviceInfo = null
            serverDevices = emptyList()
            serverDeviceMessage = null
            serverDeviceError = null
            serverBusy = false
            if (result.isSuccess) {
                serverStatusMessage = "This device's server session was revoked."
            } else {
                serverStatusMessage = "Local encrypted credentials were cleared, but the server could not confirm session revocation. Start the server and revoke this session from its admin controls."
                serverErrorMessage = result.exceptionOrNull()?.message
            }
        }
    }

    val pngDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val report = pendingExportReport
        if (uri != null && report != null) scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) { ResultExportService.exportPng(context, uri, report) }
            }
            result.onSuccess {
                val actor = AuditActorStore.current(context)
                AppRuntime.auditLogger(context).log(actor.actorId, actor.role, "results.png_exported", "record", report.recordId, mapOf("recordId" to report.recordId))
            }
            toast(result.fold({ "PNG result successfully save ho gaya." }, { "PNG export fail: ${it.message}" }))
            pendingExportReport = null
        } else pendingExportReport = null
    }

    val pdfDocumentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val report = pendingExportReport
        if (uri != null && report != null) scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) { ResultExportService.exportPdf(context, uri, report) }
            }
            result.onSuccess {
                val actor = AuditActorStore.current(context)
                AppRuntime.auditLogger(context).log(actor.actorId, actor.role, "results.pdf_exported", "record", report.recordId, mapOf("recordId" to report.recordId))
            }
            toast(result.fold({ "PDF result successfully save ho gaya." }, { "PDF export fail: ${it.message}" }))
            pendingExportReport = null
        } else pendingExportReport = null
    }

    val csvCreateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val export = pendingCsvExport
        pendingCsvExport = null
        if (uri != null && export != null) scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "w")?.use { output ->
                        output.write(export.second.toByteArray(Charsets.UTF_8))
                    } ?: error("Selected location par file create nahi ho saki.")
                }
            }
            result.onSuccess {
                val actor = AuditActorStore.current(context)
                AppRuntime.auditLogger(context).log(
                    actor.actorId, actor.role, "statistics.csv_exported", "record", export.first,
                    mapOf("recordId" to export.first, "rowCount" to export.second.lineSequence().drop(1).count { it.isNotBlank() }.toString())
                )
            }
            toast(result.fold({ "CSV file successfully save ho gayi." }, { "CSV export fail: ${it.message}" }))
        }
    }

    val csvOpenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = runCatching {
                val csvText = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { reader ->
                        val buffer = CharArray(8_192)
                        val out = StringBuilder()
                        while (true) {
                            val count = reader.read(buffer)
                            if (count < 0) break
                            require(out.length + count <= 1_000_000) { "CSV file maximum 1 million characters ki ho sakti hai." }
                            out.append(buffer, 0, count)
                        }
                        out.toString()
                    } ?: error("CSV file read nahi ho saki.")
                }
                recordWorkflowViewModel.previewCsvImport(csvText)
            }
            result.onSuccess { csvImportPreview = it; navigate(Destination.CSV_IMPORT_PREVIEW) }
            result.onFailure { toast("CSV preview fail: ${it.message}") }
        }
    }

    val backupCreateLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        val passphrase = pendingBackupPassphrase
        pendingBackupPassphrase = null
        if (uri != null && passphrase != null) scope.launch {
            backupBusy = true
            val result = runCatching {
                withContext(Dispatchers.IO) { AppRuntime.backupRepository(context).writeBackup(uri, passphrase) }
            }
            result.onSuccess { backup ->
                val actor = AuditActorStore.current(context)
                AppRuntime.auditLogger(context).log(actor.actorId, actor.role, "backup.created", "backup", null, mapOf("fileCount" to backup.fileCount.toString(), "schemaVersion" to backup.schemaVersion.toString()))
            }
            toast(result.fold({ "Encrypted backup save ho gaya · ${it.fileCount} files" }, { "Backup fail: ${it.message}" }))
            backupBusy = false
        } else passphrase?.fill('\u0000')
    }

    val backupOpenLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val passphrase = pendingBackupPassphrase
        pendingBackupPassphrase = null
        if (uri != null && passphrase != null) scope.launch {
            backupBusy = true
            val result = runCatching {
                withContext(Dispatchers.IO) { AppRuntime.backupRepository(context).inspectBackup(uri, passphrase) }
            }
            result.onSuccess { inspectedBackup = it; navigate(Destination.RESTORE_CONFIRM) }
            result.onFailure { toast("Backup check failed: ${it.message}") }
            backupBusy = false
        } else passphrase?.fill('\u0000')
    }

    val scaffoldDestinations = setOf(
        Destination.HOME, Destination.RECORDS, Destination.PLAYERS, Destination.RESULTS, Destination.MORE
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (destination in scaffoldDestinations) Modifier.imePadding()
                else Modifier.safeDrawingPadding().imePadding()
            )
    ) {
    when (destination) {
        Destination.HOME -> HomeScreen(
            recordViewModel = recordWorkflowViewModel,
            playerViewModel = playerRegistryViewModel,
            onNewRecord = { navigate(Destination.NEW_RECORD) },
            onOpenSettings = { navigate(Destination.SETTINGS) },
            onOpenRecords = { navigate(Destination.RECORDS) },
            onOpenRecord = { recordId -> recordWorkflowViewModel.openRecord(recordId); navigate(Destination.RECORD_EDITOR) },
            onOpenPlayers = { navigate(Destination.PLAYERS) },
            selectedTabName = selectedRootDestination,
            onTabSelected = { name -> runCatching { Destination.valueOf(name) }.getOrNull()?.let(navigateRoot) }
        )
        Destination.NEW_RECORD -> NewRecordScreen(
            viewModel = recordWorkflowViewModel,
            onBack = { goBack() },
            onOpenSettings = { navigate(Destination.SETTINGS) },
            onRecordCreated = { recordId -> recordWorkflowViewModel.openRecord(recordId); replaceDestination(Destination.RECORD_EDITOR) }
        )
        Destination.RECORD_EDITOR -> {
            val activeRecord by recordWorkflowViewModel.activeRecord.collectAsState()
            RecordEditorScreen(
                viewModel = recordWorkflowViewModel,
                onBack = { goBack() },
                onReview = {
                    when (activeRecord?.tournamentMode) {
                        "CS" -> navigate(Destination.CS_MATCH_RESULT)
                        "LONE_WOLF" -> navigate(Destination.LONE_WOLF_MATCH_RESULT)
                        else -> navigate(Destination.RECORD_REVIEW)
                    }
                },
                onOpenSettings = { navigate(Destination.SETTINGS) },
                onOpenBulkStatistics = { navigate(Destination.BULK_STATISTICS) }
            )
        }
        Destination.RECORD_REVIEW -> RecordReviewScreen(
            viewModel = recordWorkflowViewModel,
            onBack = { goBack() },
            onOpenSettings = { navigate(Destination.SETTINGS) },
            onOpenStatistics = { navigate(Destination.MATCH_STATS) }
        )
        Destination.MATCH_STATS -> {
            val activeRecord by recordWorkflowViewModel.activeRecord.collectAsState()
            when (activeRecord?.tournamentMode) {
                "CS" -> CsMatchResultScreen(
                    viewModel = recordWorkflowViewModel,
                    onBack = { goBack() },
                    onOpenSettings = { navigate(Destination.SETTINGS) },
                    onViewResults = { navigate(Destination.RECORD_RANKING) }
                )
                "LONE_WOLF" -> LoneWolfMatchResultScreen(
                    viewModel = recordWorkflowViewModel,
                    onBack = { goBack() },
                    onOpenSettings = { navigate(Destination.SETTINGS) },
                    onViewResults = { navigate(Destination.RECORD_RANKING) }
                )
                else -> MatchStatisticsScreen(
                viewModel = recordWorkflowViewModel,
                onBack = { goBack() },
                onOpenSettings = { navigate(Destination.SETTINGS) }
                )
            }
        }
        Destination.CS_MATCH_RESULT -> CsMatchResultScreen(
            viewModel = recordWorkflowViewModel,
            onBack = { goBack() },
            onOpenSettings = { navigate(Destination.SETTINGS) },
            onViewResults = { navigate(Destination.RECORD_RANKING) }
        )
        Destination.LONE_WOLF_MATCH_RESULT -> LoneWolfMatchResultScreen(
            viewModel = recordWorkflowViewModel,
            onBack = { goBack() },
            onOpenSettings = { navigate(Destination.SETTINGS) },
            onViewResults = { navigate(Destination.RECORD_RANKING) }
        )
        Destination.BULK_STATISTICS -> {
            val record by recordWorkflowViewModel.activeRecord.collectAsState()
            val slots by recordWorkflowViewModel.slots.collectAsState()
            val message by recordWorkflowViewModel.message.collectAsState()
            BulkStatisticsScreen(
                record = record,
                slots = slots,
                message = message,
                onBack = { goBack() },
                onSave = { rows -> recordWorkflowViewModel.saveBulkStatistics(rows) },
                onImportCsv = {
                    if (optionalFeatureFlags.csvToolsEnabled) {
                        csvOpenLauncher.launch(arrayOf("text/*", "text/csv", "application/vnd.ms-excel"))
                    }
                },
                onExportCsv = { content, fileName ->
                    if (optionalFeatureFlags.csvToolsEnabled) {
                        pendingCsvExport = Triple(record?.id.orEmpty(), content, fileName)
                        csvCreateLauncher.launch(fileName)
                    }
                },
                csvToolsEnabled = optionalFeatureFlags.csvToolsEnabled
            )
        }
        Destination.CSV_IMPORT_PREVIEW -> CsvImportPreviewScreen(
            preview = csvImportPreview,
            busy = csvImportBusy,
            onBack = { csvImportPreview = null; goBack() },
            onConfirm = {
                val preview = csvImportPreview
                if (preview != null && !csvImportBusy) {
                    csvImportBusy = true
                    recordWorkflowViewModel.confirmCsvImport(preview) { result ->
                        csvImportBusy = false
                        result.onSuccess {
                            csvImportPreview = null
                            toast("CSV data import ho gaya.")
                            goBack()
                        }.onFailure { toast("CSV import fail: ${it.message}") }
                    }
                }
            }
        )
        Destination.RECORDS -> RecordsScreen(
            viewModel = recordWorkflowViewModel,
            onOpenRecord = { recordId -> recordWorkflowViewModel.openRecord(recordId); navigate(Destination.RECORD_EDITOR) },
            onOpenSettings = { navigate(Destination.SETTINGS) },
            selectedTab = selectedRootDestination,
            onTabSelected = { name -> runCatching { Destination.valueOf(name) }.getOrNull()?.let(navigateRoot) },
            onNewRecord = { navigate(Destination.NEW_RECORD) }
        )
        Destination.PLAYERS -> PlayersScreen(
            viewModel = playerRegistryViewModel,
            onOpenSettings = { navigate(Destination.SETTINGS) },
            selectedTab = selectedRootDestination,
            onTabSelected = { name -> runCatching { Destination.valueOf(name) }.getOrNull()?.let(navigateRoot) },
            onOpenPlayer = { playerId -> playerRegistryViewModel.openProfile(playerId); navigate(Destination.PLAYER_PROFILE) }
        )
        Destination.PLAYER_PROFILE -> {
            val player by playerRegistryViewModel.profilePlayer.collectAsState()
            val history by playerRegistryViewModel.profileHistory.collectAsState()
            val lifetime by recordWorkflowViewModel.lifetimeLeaderboard.collectAsState()
            PlayerProfileScreen(
                player = player,
                lifetimeStats = lifetime.firstOrNull { it.playerId == player?.id },
                history = history,
                onBack = { goBack() },
                onOpenRecord = { recordId -> recordWorkflowViewModel.openRecord(recordId); navigate(Destination.RECORD_EDITOR) }
            )
        }
        Destination.RESULTS -> ResultsScreen(
            viewModel = recordWorkflowViewModel,
            onOpenRanking = { recordId -> recordWorkflowViewModel.openRecord(recordId); navigate(Destination.RECORD_RANKING) },
            onOpenSettings = { navigate(Destination.SETTINGS) },
            selectedTab = selectedRootDestination,
            onTabSelected = { name -> runCatching { Destination.valueOf(name) }.getOrNull()?.let(navigateRoot) }
        )
        Destination.MORE -> MoreScreen(
            selectedTab = selectedRootDestination,
            onTabSelected = { name -> runCatching { Destination.valueOf(name) }.getOrNull()?.let(navigateRoot) },
            onOpenSettings = { navigate(Destination.SETTINGS) },
            onOpenDatabase = { navigate(Destination.LOCAL_STORAGE) },
            onOpenActivity = { navigate(Destination.LOCAL_ACTIVITY) },
            onOpenBackup = { navigate(Destination.BACKUP) },
            onOpenServer = { navigate(Destination.SERVER_CONNECTION) },
            onOpenScoringRules = { navigate(Destination.SCORING_RULES) },
            onOpenPrivacy = { navigate(Destination.PRIVACY_SECURITY) },
            onOpenAbout = { navigate(Destination.ABOUT) },
            serverManagementEnabled = optionalFeatureFlags.serverManagementEnabled
        )
        Destination.RECORD_RANKING -> {
            val activeRecord by recordWorkflowViewModel.activeRecord.collectAsState()
            if (activeRecord?.tournamentMode == "CS") {
                CsTeamRankingScreen(
                    viewModel = recordWorkflowViewModel,
                    onBack = { goBack() },
                    onOpenFinalReport = { navigate(Destination.FINAL_REPORT) },
                    onFinalize = { recordWorkflowViewModel.finalizeRecord() },
                    onReopen = { reason -> recordWorkflowViewModel.reopenRecord(reason) },
                    onArchive = { recordWorkflowViewModel.archiveRecord() },
                    onRestore = { recordWorkflowViewModel.restoreRecord() }
                )
            } else if (activeRecord?.tournamentMode == "LONE_WOLF") {
                LoneWolfTeamRankingScreen(
                    viewModel = recordWorkflowViewModel,
                    onBack = { goBack() },
                    onOpenFinalReport = { navigate(Destination.FINAL_REPORT) },
                    onFinalize = { recordWorkflowViewModel.finalizeRecord() },
                    onReopen = { reason -> recordWorkflowViewModel.reopenRecord(reason) },
                    onArchive = { recordWorkflowViewModel.archiveRecord() },
                    onRestore = { recordWorkflowViewModel.restoreRecord() }
                )
            } else if (activeRecord?.tournamentMode == "BR" && activeRecord?.tournamentFormat in setOf("DUO", "SQUAD")) {
                BrTeamRankingScreen(
                    viewModel = recordWorkflowViewModel,
                    onBack = { goBack() },
                    onOpenFinalReport = { navigate(Destination.FINAL_REPORT) },
                    onFinalize = { recordWorkflowViewModel.finalizeRecord() },
                    onReopen = { reason -> recordWorkflowViewModel.reopenRecord(reason) },
                    onArchive = { recordWorkflowViewModel.archiveRecord() },
                    onRestore = { recordWorkflowViewModel.restoreRecord() }
                )
            } else RecordRankingScreen(
                viewModel = recordWorkflowViewModel,
                onBack = { goBack() },
                onOpenSettings = { navigate(Destination.SETTINGS) },
                onOpenFinalReport = { navigate(Destination.FINAL_REPORT) },
                onFinalize = { recordWorkflowViewModel.finalizeRecord() },
                onReopen = { reason -> recordWorkflowViewModel.reopenRecord(reason) },
                onArchive = { recordWorkflowViewModel.archiveRecord() },
                onRestore = { recordWorkflowViewModel.restoreRecord() }
            )
        }
        Destination.FINAL_REPORT -> {
            val ranking by recordWorkflowViewModel.activeRanking.collectAsState()
            val teamRanking by recordWorkflowViewModel.activeTeamRanking.collectAsState()
            val csOutcome by recordWorkflowViewModel.activeCsOutcome.collectAsState()
            val loneWolfOutcome by recordWorkflowViewModel.activeLoneWolfOutcome.collectAsState()
            val activeRecord by recordWorkflowViewModel.activeRecord.collectAsState()
            val report = remember(ranking, teamRanking, csOutcome, loneWolfOutcome, activeRecord) {
                when {
                    activeRecord?.tournamentMode == "LONE_WOLF" -> loneWolfOutcome?.takeIf { it.isFinal }?.let { value -> ResultReport(
                        recordId = value.record.displayId,
                        recordName = value.record.recordName,
                        generatedAtEpochMillis = System.currentTimeMillis(),
                        players = emptyList(),
                        scoringRuleLabel = "Lone Wolf winner manually selected by tournament admin. No BR/CS points or Booyah bonus are applied.",
                        tournamentMode = "LONE_WOLF",
                        tournamentFormat = value.record.tournamentFormat,
                        teams = value.teams.map { team -> ResultTeam(
                            teamNumber = team.teamNumber,
                            placementNumber = if (team.isWinner) 1 else 2,
                            placementPoints = 0,
                            members = team.members.map { member -> ResultTeamMember(
                                playerId = member.slot.playerId.orEmpty(),
                                displayName = member.playerName.orEmpty(),
                                uid = member.freeFireUid.orEmpty(),
                                slotNumber = member.slot.slotNumber,
                                kills = 0
                            ) },
                            totalKills = 0,
                            killPoints = 0,
                            booyah = false,
                            booyahPoints = 0,
                            totalPoints = 0
                        ) },
                        winnerTeamNumber = value.winnerTeamNumber
                    ) }
                    activeRecord?.tournamentMode == "CS" -> csOutcome?.takeIf { it.isFinal }?.let { value -> ResultReport(
                        recordId = value.record.displayId,
                        recordName = value.record.recordName,
                        generatedAtEpochMillis = System.currentTimeMillis(),
                        players = emptyList(),
                        scoringRuleLabel = "CS winner is the team awarded Booyah. No BR points are applied.",
                        tournamentMode = "CS",
                        tournamentFormat = value.record.tournamentFormat,
                        teams = value.teams.map { team -> ResultTeam(
                            teamNumber = team.teamNumber,
                            placementNumber = if (team.isWinner) 1 else 2,
                            placementPoints = 0,
                            members = team.members.map { member -> ResultTeamMember(
                                playerId = member.slot.playerId.orEmpty(),
                                displayName = member.playerName.orEmpty(),
                                uid = member.freeFireUid.orEmpty(),
                                slotNumber = member.slot.slotNumber,
                                kills = 0
                            ) },
                            totalKills = 0,
                            killPoints = 0,
                            booyah = team.isWinner,
                            booyahPoints = 0,
                            totalPoints = 0
                        ) },
                        winnerTeamNumber = value.winnerTeamNumber
                    ) }
                    activeRecord?.tournamentMode == "BR" && activeRecord?.tournamentFormat in setOf("DUO", "SQUAD") ->
                        teamRanking?.takeIf { it.isFinal }?.let { value -> ResultReport(
                            recordId = value.record.displayId,
                            recordName = value.record.recordName,
                            generatedAtEpochMillis = System.currentTimeMillis(),
                            players = emptyList(),
                            tournamentMode = "BR",
                            tournamentFormat = value.record.tournamentFormat,
                            scoringRuleLabel = "Team placement points + member kills total + one +2 Booyah team bonus",
                            teams = value.teams.map { team -> ResultTeam(
                                teamNumber = team.teamNumber,
                                placementNumber = team.placementNumber,
                                placementPoints = team.placementPoints,
                                members = team.members.map { member -> ResultTeamMember(
                                    playerId = member.playerId,
                                    displayName = member.playerName,
                                    uid = member.uid,
                                    slotNumber = member.slotNumber,
                                    kills = member.kills
                                ) },
                                totalKills = team.totalKills,
                                killPoints = team.killPoints,
                                booyah = team.booyah,
                                booyahPoints = team.booyahPoints,
                                totalPoints = team.totalPoints
                            ) }
                        ) }
                    else -> ranking?.takeIf { it.isFinal }?.let { value -> ResultReport(
                        recordId = value.record.displayId,
                        recordName = value.record.recordName,
                        generatedAtEpochMillis = System.currentTimeMillis(),
                        scoringRuleLabel = "Elimination points + 1 point per kill + 2 Booyah points",
                        tournamentMode = "BR",
                        tournamentFormat = "SOLO",
                        players = value.players.map { player -> ResultPlayer(
                            playerId = player.playerId,
                            displayName = player.playerName,
                            uid = player.uid,
                            eliminationNumber = player.eliminationNumber,
                            eliminationPoints = player.eliminationPoints,
                            kills = player.kills,
                            killPoints = player.killPoints,
                            booyah = player.booyah,
                            booyahPoints = player.booyahPoints,
                            totalPoints = player.totalPoints
                        ) }
                    ) }
                }
            }
            if (report == null) {
                Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(when (activeRecord?.tournamentMode) {
                        "CS" -> "CS report ke liye dono teams ka roster aur ek Booyah winner verify karein."
                        "LONE_WOLF" -> "Lone Wolf report ke liye dono teams ka roster aur manually selected winner verify karein."
                        else -> "Final report abhi available nahi. Pehle tamam players, team placements, kills aur Booyah winner verify karein."
                    })
                    Button(onClick = { goBack() }) { Text("BACK TO RANKING") }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Button(onClick = { goBack() }) { Text("BACK") }
                    }
                    ExportResultsScreen(
                        report = report,
                        onExportPng = { pendingExportReport = report; pngDocumentLauncher.launch(ResultExportService.suggestedPngName(report)) },
                        onExportPdf = { pendingExportReport = report; pdfDocumentLauncher.launch(ResultExportService.suggestedPdfName(report)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Destination.SETTINGS -> SettingsScreen(
            onBack = { goBack() },
            onOpenScoringRules = { navigate(Destination.SCORING_RULES) },
            onOpenBackup = { navigate(Destination.BACKUP) },
            onOpenActivityLog = { navigate(Destination.LOCAL_ACTIVITY) },
            onOpenLocalStorage = { navigate(Destination.LOCAL_STORAGE) },
            onOpenPreferences = { navigate(Destination.APP_PREFERENCES) },
            onOpenFeatureManagement = { navigate(Destination.FEATURE_MANAGEMENT) },
            onOpenPrivacy = { navigate(Destination.PRIVACY_SECURITY) },
            onOpenAbout = { navigate(Destination.ABOUT) },
            onOpenServerConnection = { navigate(Destination.SERVER_CONNECTION) },
            serverManagementEnabled = optionalFeatureFlags.serverManagementEnabled
        )
        Destination.SCORING_RULES -> ScoringRulesScreen(
            onBack = { goBack() }
        )
        Destination.LOCAL_STORAGE -> {
            val database = remember(context) { AppRuntime.database(context) }
            val playerCount by database.playerDao().observePlayerCount().collectAsState(initial = 0)
            val recordCount by database.recordDao().observeRecordCount().collectAsState(initial = 0)
            LocalStorageScreen(
                playerCount = playerCount,
                recordCount = recordCount,
                automaticBackupCount = AutoBackupFileStore(context).listBackups().size,
                schemaVersion = ZFQ_DATABASE_SCHEMA_VERSION,
                onBack = { goBack() }
            )
        }
        Destination.LOCAL_ACTIVITY -> LocalActivityScreen(
            database = AppRuntime.database(context),
            onBack = { goBack() }
        )
        Destination.BACKUP -> BackupScreen(
                canCreateBackup = !backupBusy,
                canRestoreBackup = !backupBusy,
                automaticStatus = automaticBackupStatus,
                onBack = { goBack() },
                onCreateBackup = { passphrase ->
                    pendingBackupPassphrase = passphrase
                    backupCreateLauncher.launch("ZULFIQAR-E-SPORTS-BACKUP.zfqbackup")
                },
                onRestoreBackup = { passphrase ->
                    pendingBackupPassphrase = passphrase
                    backupOpenLauncher.launch(arrayOf("*/*"))
                },
                onAutomaticBackupEnabledChange = { enabled, intervalHours ->
                    runCatching {
                        if (enabled) AutomaticBackupScheduler.enable(context, intervalHours)
                        else AutomaticBackupScheduler.disable(context)
                    }.onSuccess {
                        automaticBackupStatus = AutomaticBackupPreferences(context).snapshot(context)
                        toast(if (enabled) "Automatic backup enabled. First backup queued." else "Automatic backup disabled.")
                    }.onFailure { toast("Automatic backup settings could not be updated: ${it.message}") }
                },
                onRunAutomaticBackupNow = {
                    runCatching { AutomaticBackupScheduler.runNow(context) }
                        .onSuccess {
                            automaticBackupStatus = AutomaticBackupPreferences(context).snapshot(context)
                            toast("Automatic backup queued. Refresh status after it finishes.")
                        }
                        .onFailure { toast("Backup could not be queued: ${it.message}") }
                },
                onRestoreLatestAutomaticBackup = {
                    scope.launch {
                        backupBusy = true
                        val result = runCatching {
                            withContext(Dispatchers.IO) { AutomaticBackupService(context).inspectLatestBackup() }
                        }
                        result.onSuccess {
                            inspectedBackup = it
                            navigate(Destination.RESTORE_CONFIRM)
                        }.onFailure { toast("Automatic backup verification failed: ${it.message}") }
                        backupBusy = false
                    }
                },
                onRefreshAutomaticBackupStatus = {
                    automaticBackupStatus = AutomaticBackupPreferences(context).snapshot(context)
                },
                automaticBackupToolsEnabled = optionalFeatureFlags.automaticBackupsEnabled
            )
        Destination.APP_PREFERENCES -> AppPreferencesScreen(onBack = { goBack() })
        Destination.FEATURE_MANAGEMENT -> FeatureManagementScreen(
            flags = optionalFeatureFlags,
            onFeatureChanged = { feature, enabled ->
                runCatching {
                    when {
                        feature == OptionalFeature.AUTOMATIC_BACKUPS && !enabled -> AutomaticBackupScheduler.disable(context)
                        feature == OptionalFeature.SERVER_MANAGEMENT && !enabled -> disconnectPersonalServer()
                    }
                    optionalFeatureStore.setEnabled(feature, enabled)
                    optionalFeatureFlags = optionalFeatureStore.snapshot()
                    automaticBackupStatus = AutomaticBackupPreferences(context).snapshot(context)
                }.onSuccess {
                    toast(if (enabled) "Optional feature enabled." else "Optional feature disabled.")
                }.onFailure { error ->
                    toast("Feature setting update nahi ho saki: ${error.message ?: "unknown error"}")
                }
            },
            onRestoreDefaults = {
                runCatching {
                    optionalFeatureStore.restoreDefaults()
                    optionalFeatureFlags = optionalFeatureStore.snapshot()
                    automaticBackupStatus = AutomaticBackupPreferences(context).snapshot(context)
                }.onSuccess { toast("Optional features restored to defaults.") }
                    .onFailure { toast("Defaults restore nahi huay: ${it.message}") }
            },
            onBack = { goBack() }
        )
        Destination.PRIVACY_SECURITY -> PrivacySecurityScreen(onBack = { goBack() })
        Destination.ABOUT -> AboutScreen(onBack = { goBack() })
        Destination.SERVER_CONNECTION -> ServerConnectionScreen(
            currentUrl = serverUrl,
            health = serverHealth,
            adminSession = serverAdminSession,
            runtimeStatus = serverRuntimeStatus,
            isMonitoringBusy = serverMonitoringBusy,
            monitoringError = serverMonitoringError,
            isBusy = serverBusy,
            statusMessage = serverStatusMessage,
            errorMessage = serverErrorMessage,
            onBack = { goBack() },
            onTestConnection = ::testPersonalServer,
            onSignIn = ::signInToPersonalServer,
            onDisconnect = ::disconnectPersonalServer,
            onRefreshMonitoring = ::refreshServerMonitoring,
            currentDeviceId = currentDeviceId,
            currentDeviceInfo = serverDeviceInfo,
            registeredDevices = serverDevices,
            isDeviceBusy = serverDeviceBusy,
            deviceMessage = serverDeviceMessage,
            deviceError = serverDeviceError,
            onRequestDeviceAuthorization = ::requestThisDeviceAuthorization,
            onRefreshDevices = ::refreshDeviceAuthorization,
            onApproveDevice = ::approveServerDevice,
            onRevokeDevice = ::revokeServerDevice,
            isPackageExporting = serverPackageExporting,
            onExportServerPackage = ::exportBundledServerPackage
        )
        Destination.RESTORE_CONFIRM -> {
            val backup = inspectedBackup
            if (backup == null) {
                Column(Modifier.padding(20.dp)) {
                    Text("Backup preview available nahi.")
                    Button(onClick = { goBack() }) { Text("BACK TO BACKUP") }
                }
            } else RestoreConfirmScreen(
                backup = backup,
                isApplying = backupBusy,
                onCancel = { goBack() },
                onConfirm = { scope.launch {
                    backupBusy = true
                    val result = runCatching {
                        withContext(Dispatchers.IO) {
                            // The repository enforces a verified rollback snapshot for every restore caller.
                            AppRuntime.backupRepository(context).applyRestore(backup, confirmed = true)
                        }
                    }
                    result.onSuccess {
                        // A local audit failure must not make a successful database restore look failed.
                        runCatching {
                            val actor = AuditActorStore.current(context)
                            AppRuntime.auditLogger(context).log(actor.actorId, actor.role, "backup.restored", "backup", null, mapOf("reasonCode" to "confirmed_restore"))
                        }
                        inspectedBackup?.entries?.values?.forEach { it.fill(0) }
                        inspectedBackup = null
                        automaticBackupStatus = AutomaticBackupPreferences(context).snapshot(context)
                        toast("Restore complete. Local database was replaced transactionally.")
                        navigateRoot(Destination.HOME)
                    }.onFailure { toast("Restore failed: ${it.message}") }
                    backupBusy = false
                } }
            )
        }
    }
    }
}