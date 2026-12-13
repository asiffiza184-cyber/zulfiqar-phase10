package com.zulfiqaresports.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.security.api.AdminSession
import com.zulfiqaresports.app.security.api.DeviceAuthorizationInfo
import com.zulfiqaresports.app.security.api.ServerRuntimeStatus
import com.zulfiqaresports.app.security.access.AdminRole
import com.zulfiqaresports.app.server.ServerPackageExporter
import com.zulfiqaresports.app.sync.api.ServerHealthInfo
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun ServerConnectionScreen(
    currentUrl: String,
    health: ServerHealthInfo?,
    adminSession: AdminSession?,
    runtimeStatus: ServerRuntimeStatus?,
    isMonitoringBusy: Boolean,
    monitoringError: String?,
    currentDeviceId: String,
    currentDeviceInfo: DeviceAuthorizationInfo?,
    registeredDevices: List<DeviceAuthorizationInfo>,
    isDeviceBusy: Boolean,
    deviceMessage: String?,
    deviceError: String?,
    onRequestDeviceAuthorization: () -> Unit,
    onRefreshDevices: () -> Unit,
    onApproveDevice: (String) -> Unit,
    onRevokeDevice: (String) -> Unit,
    isBusy: Boolean,
    statusMessage: String?,
    errorMessage: String?,
    onBack: () -> Unit,
    onTestConnection: (String) -> Unit,
    onSignIn: (String, CharArray) -> Unit,
    onDisconnect: () -> Unit,
    onRefreshMonitoring: () -> Unit,
    isPackageExporting: Boolean,
    onExportServerPackage: (Uri) -> Unit
) {
    var url by remember(currentUrl) { mutableStateOf(currentUrl) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var revokeTarget by remember { mutableStateOf<DeviceAuthorizationInfo?>(null) }
    val serverPackageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportServerPackage(uri)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background)
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsPageHeader("Server Management", "Package export · Connection · Administration", onBack)

        SettingsInfoCard(
            title = if (health == null) "SERVER NOT CHECKED" else "SERVER CONNECTION VERIFIED",
            body = if (health == null) "App ka local database normal kaam karta rahega. Server se connection sirf yahan se manually test hoga." else "${health.service}\nAPI ${health.apiVersion} · Contract v${health.contractVersion} · ${health.playerCapacity} player slots · ${health.responseTimeMillis} ms",
            accent = if (health == null) ZfqColors.Gold else ZfqColors.Green,
            leadingIcon = if (health == null) Icons.Outlined.CloudOff else Icons.Outlined.CloudDone
        )

        SettingsInfoCard(
            title = "TEAM MODE DATA STAYS LOCAL",
            body = "Current server sync contract sirf BR Solo aur player registry sync karta hai. BR Duo/Squad, CS aur Lone Wolf team results abhi remote sync nahi hote. In tournaments ke liye local database aur encrypted backup/restore use karein.",
            accent = ZfqColors.Gold,
            leadingIcon = Icons.Outlined.Security
        )

        SettingsSectionLabel("Server package", "Companion server source is bundled inside this app. Export a verified copy whenever you need it.")
        SettingsInfoCard(
            title = "ZFQ SERVER PACKAGE · v${ServerPackageExporter.PACKAGE_VERSION}",
            body = "Complete Python server source, Termux launcher, Docker deployment files, requirements, tests and setup guide. SHA-256 is verified before export.",
            accent = ZfqColors.Gold,
            leadingIcon = Icons.Outlined.Backup
        )
        Button(
            onClick = { serverPackageLauncher.launch(ServerPackageExporter.FILE_NAME) },
            enabled = !isPackageExporting,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isPackageExporting) CircularProgressIndicator() else Text("DOWNLOAD SERVER ZIP")
        }
        Text(
            "Hosted Docker deployment is supported with HTTPS, trusted proxy configuration and a persistent data volume. Termux remains same-phone localhost. Record sync stays disabled until end-to-end recovery validation is complete.",
            color = ZfqColors.Subtle,
            fontSize = 11.sp
        )

        SettingsSectionLabel("Server connection", "Hosted server ke liye HTTPS domain enter karein. Same-phone Termux ke liye localhost use karein.")
        OutlinedTextField(
            value = url,
            onValueChange = { url = it.take(240) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Server URL") },
            placeholder = { Text("https://your-domain.com or http://127.0.0.1:8080") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
        )
        Button(
            onClick = { onTestConnection(url) },
            enabled = !isBusy && url.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isBusy) CircularProgressIndicator() else Text("SAVE & TEST CONNECTION")
        }
        statusMessage?.let { Text(it, color = ZfqColors.Green, fontSize = 12.sp) }
        errorMessage?.let { Text(it, color = ZfqColors.Red, fontSize = 12.sp) }

        if (health != null) {
            SettingsSectionLabel("Administrator session", "Ek martaba sign in karein. Session Keystore mein encrypted rahega aur access token automatically renew hoga.")
            if (adminSession == null) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Server Owner / Admin username") }
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(256) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Server password") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Button(
                    onClick = {
                        val secret = password.toCharArray()
                        password = ""
                        onSignIn(username.trim(), secret)
                    },
                    enabled = !isBusy && username.trim().length >= 3 && password.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("SIGN IN TO SERVER") }
            } else {
                SettingsInfoCard(
                    title = "SIGNED IN · ${adminSession.role.name.replace('_', ' ')}",
                    body = "${adminSession.username}\nTrusted encrypted session on this device.",
                    accent = ZfqColors.Green,
                    leadingIcon = Icons.Outlined.Security
                )
                SettingsSectionLabel("Live server monitoring", "Authenticated server diagnostics · refresh manually when needed")
                if (runtimeStatus != null) {
                    val databaseColor = if (runtimeStatus.syncDatabaseHealthy && runtimeStatus.securityDatabaseHealthy) ZfqColors.Green else ZfqColors.Red
                    SettingsInfoCard(
                        title = "SERVER ${runtimeStatus.status.uppercase()}",
                        body = "API ${runtimeStatus.apiVersion} · Contract v${runtimeStatus.dataContractVersion}\n" +
                            "Uptime: ${formatServerUptime(runtimeStatus.uptimeSeconds)}\n" +
                            "Sync database: ${if (runtimeStatus.syncDatabaseHealthy) "Healthy" else "Problem"} · ${formatServerBytes(runtimeStatus.syncDatabaseSizeBytes)}\n" +
                            "Security database: ${if (runtimeStatus.securityDatabaseHealthy) "Healthy" else "Problem"} · ${formatServerBytes(runtimeStatus.securityDatabaseSizeBytes)}\n" +
                            "Journal cursor: ${runtimeStatus.latestCursor}\n" +
                            "Record sync gates: App ${if (runtimeStatus.recordSyncEnabledByAndroidRelease) "ON" else "OFF"} · Server ${if (runtimeStatus.recordSyncEnabledByServerRelease) "ON" else "OFF"}\n" +
                            "Providers: ${runtimeStatus.configuredProviders} configured · ${runtimeStatus.enabledProviders} enabled\n" +
                            "Provider queue: ${runtimeStatus.pendingDeliveries} pending · ${runtimeStatus.failedDeliveries} failed",
                        accent = databaseColor,
                        leadingIcon = Icons.Outlined.CloudDone
                    )
                    if (runtimeStatus.failedDeliveries > 0) {
                        SettingsInfoCard(
                            title = "PROVIDER DELIVERY NEEDS ATTENTION",
                            body = "Some optional server-side provider deliveries have failed. Local app records are not affected.",
                            accent = ZfqColors.Red,
                            leadingIcon = Icons.Outlined.Security
                        )
                    }
                } else {
                    SettingsInfoCard(
                        title = "MONITORING NOT LOADED",
                        body = monitoringError ?: "Refresh monitoring to check database health, uptime and provider queues.",
                        accent = ZfqColors.Gold,
                        leadingIcon = Icons.Outlined.CloudOff
                    )
                }
                Button(onClick = onRefreshMonitoring, enabled = !isMonitoringBusy && !isBusy, modifier = Modifier.fillMaxWidth()) {
                    if (isMonitoringBusy) CircularProgressIndicator() else Text("REFRESH SERVER MONITORING")
                }
                monitoringError?.let { Text(it, color = ZfqColors.Red, fontSize = 11.sp) }

                SettingsSectionLabel(
                    "Device authorization",
                    "Har installation ko record sync se pehle Owner ki approval chahiye. Device token Android Keystore mein protected rehta hai."
                )
                SettingsInfoCard(
                    title = "THIS INSTALLATION · ${currentDeviceInfo?.status ?: "NOT REGISTERED"}",
                    body = "${currentDeviceInfo?.displayName ?: "This Android device"}\nID: $currentDeviceId\n" +
                        (deviceMessage ?: "Authorization status has not been refreshed."),
                    accent = when (currentDeviceInfo?.status) {
                        "APPROVED" -> ZfqColors.Green
                        "PENDING" -> ZfqColors.Gold
                        "REVOKED" -> ZfqColors.Red
                        else -> ZfqColors.Subtle
                    },
                    leadingIcon = Icons.Outlined.Security
                )
                if (currentDeviceInfo == null || currentDeviceInfo.status == "REVOKED") {
                    Button(
                        onClick = onRequestDeviceAuthorization,
                        enabled = !isDeviceBusy && !isBusy && adminSession.role != AdminRole.READ_ONLY,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isDeviceBusy) CircularProgressIndicator() else Text("REQUEST THIS DEVICE AUTHORIZATION")
                    }
                } else {
                    OutlinedButton(
                        onClick = onRefreshDevices,
                        enabled = !isDeviceBusy && !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isDeviceBusy) CircularProgressIndicator() else Text("REFRESH DEVICE STATUS")
                    }
                }
                deviceMessage?.let { Text(it, color = ZfqColors.Subtle, fontSize = 11.sp) }
                deviceError?.let { Text(it, color = ZfqColors.Red, fontSize = 11.sp) }

                if (adminSession.role == AdminRole.OWNER) {
                    SettingsSectionLabel("Registered devices", "Only the Owner can approve or revoke an installation.")
                    if (registeredDevices.isEmpty()) {
                        SettingsInfoCard(
                            title = "NO DEVICE REQUESTS",
                            body = "New installations will appear here after they sign in and request authorization.",
                            leadingIcon = Icons.Outlined.CloudOff
                        )
                    } else {
                        registeredDevices.forEach { device ->
                            SettingsInfoCard(
                                title = "${device.displayName} · ${device.status}",
                                body = "${device.deviceId}\nApp ${device.appVersion} · Requested by ${device.requestedBy}",
                                accent = when (device.status) {
                                    "APPROVED" -> ZfqColors.Green
                                    "PENDING" -> ZfqColors.Gold
                                    else -> ZfqColors.Red
                                },
                                leadingIcon = Icons.Outlined.Security
                            )
                            if (device.status == "PENDING") {
                                Button(
                                    onClick = { onApproveDevice(device.deviceId) },
                                    enabled = !isDeviceBusy && !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("APPROVE ${device.displayName.uppercase()}") }
                            } else if (device.status == "APPROVED") {
                                OutlinedButton(
                                    onClick = { revokeTarget = device },
                                    enabled = !isDeviceBusy && !isBusy,
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("REVOKE ${device.displayName.uppercase()}") }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onRefreshDevices,
                        enabled = !isDeviceBusy && !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("REFRESH REGISTERED DEVICES") }
                }

                OutlinedButton(onClick = onDisconnect, enabled = !isBusy, modifier = Modifier.fillMaxWidth()) {
                    Text("SIGN OUT FROM SERVER")
                }
            }
        }

        SettingsInfoCard(
            title = "NO APP LOCK",
            body = "Server connection app launch par password, PIN ya fingerprint nahi maangta. Sign-in sirf server ko connect karne ke liye hai. Internet unavailable ho to local app aur SQLite data kaam karte rahenge. Is phase mein record synchronization abhi enabled nahi ki gayi.",
            leadingIcon = Icons.Outlined.Security
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Remote server par HTTPS required hai. HTTP sirf same-phone localhost ke liye. Server unavailable ho to local app kaam karti rahegi.", color = ZfqColors.Subtle, fontSize = 11.sp)
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("BACK TO SETTINGS") }
    }

    revokeTarget?.let { device ->
        AlertDialog(
            onDismissRequest = { revokeTarget = null },
            title = { Text("Revoke device authorization?") },
            text = { Text("${device.displayName} will no longer be allowed to use sync endpoints. Its local database will not be deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    revokeTarget = null
                    onRevokeDevice(device.deviceId)
                }) { Text("REVOKE DEVICE") }
            },
            dismissButton = { TextButton(onClick = { revokeTarget = null }) { Text("CANCEL") } }
        )
    }
}


private fun formatServerBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> "%.1f KB".format(bytes / 1024.0)
    else -> "$bytes B"
}

private fun formatServerUptime(seconds: Long): String {
    val days = seconds / 86_400L
    val hours = (seconds % 86_400L) / 3_600L
    val minutes = (seconds % 3_600L) / 60L
    return if (days > 0L) "${days}d ${hours}h ${minutes}m" else "${hours}h ${minutes}m"
}
