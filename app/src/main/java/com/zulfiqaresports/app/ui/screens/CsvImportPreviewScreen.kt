package com.zulfiqaresports.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zulfiqaresports.app.data.csv.CsvImportPreview
import com.zulfiqaresports.app.ui.theme.ZfqColors

@Composable
fun CsvImportPreviewScreen(
    preview: CsvImportPreview?,
    busy: Boolean,
    onBack: () -> Unit,
    onConfirm: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(ZfqColors.Background).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", tint = ZfqColors.Text) }
            Text("CSV IMPORT REVIEW", color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        if (preview == null) {
            Text("CSV preview available nahi.", color = ZfqColors.Muted)
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${preview.sourceRowCount} source rows", color = ZfqColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("${preview.rows.size} parsed rows · ${preview.issues.size} issues", color = if (preview.issues.isEmpty()) ZfqColors.Green else ZfqColors.Gold, fontSize = 12.sp)
                    Text("Import sirf assigned player slots mein kills, elimination number aur Booyah update karega. Points aur ranking app dobara calculate karegi.", color = ZfqColors.Muted, fontSize = 11.sp, lineHeight = 16.sp)
                }
            }
            if (preview.issues.isNotEmpty()) {
                Text("FIX THESE ISSUES BEFORE IMPORT", color = ZfqColors.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(preview.issues) { issue ->
                        Card(colors = CardDefaults.cardColors(containerColor = ZfqColors.Surface)) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("CSV line ${issue.lineNumber}", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(issue.message, color = ZfqColors.Text, fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else {
                Text("PREVIEW", color = ZfqColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(preview.rows) { row ->
                        Row(Modifier.fillMaxWidth().background(ZfqColors.Surface).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("${row.slotNumber.toString().padStart(2, '0')}  ${row.playerName}", color = ZfqColors.Text, modifier = Modifier.weight(1f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Text("K ${row.kills ?: "—"} · E ${row.eliminationNumber ?: "—"} · B ${if (row.booyah == true) "+2" else "—"}", color = ZfqColors.Muted, fontSize = 11.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.weight(0.1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f), enabled = !busy) { Text("CANCEL") }
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    enabled = preview.canApply && !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = ZfqColors.Red, contentColor = ZfqColors.Text)
                ) { Text(if (busy) "IMPORTING…" else "IMPORT ${preview.rows.size} ROWS", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
