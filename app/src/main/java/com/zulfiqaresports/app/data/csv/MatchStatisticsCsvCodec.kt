package com.zulfiqaresports.app.data.csv

import com.zulfiqaresports.app.data.local.RecordSlotRow
import com.zulfiqaresports.app.domain.MatchStatValidator
import java.util.Locale

data class MatchStatisticsCsvRow(
    val slotNumber: Int,
    val playerName: String,
    val freeFireUid: String,
    val kills: Int?,
    val eliminationNumber: Int?,
    val booyah: Boolean?
)

data class CsvImportIssue(val lineNumber: Int, val message: String)
data class CsvImportPreview(val rows: List<MatchStatisticsCsvRow>, val issues: List<CsvImportIssue>, val sourceRowCount: Int) {
    val canApply: Boolean get() = rows.isNotEmpty() && issues.isEmpty()
}

/** CSV for the current scoring model. Legacy match columns are intentionally not exported. */
object MatchStatisticsCsvCodec {
    private val requiredHeaders = listOf("slot_number", "player_name", "free_fire_uid", "kills", "elimination_number", "booyah")

    fun encode(slots: List<RecordSlotRow>): String = encodeRows(
        slots.sortedBy { it.slot.slotNumber }.filter { it.slot.playerId != null }.map { row ->
            MatchStatisticsCsvRow(row.slot.slotNumber, row.playerName.orEmpty(), row.freeFireUid.orEmpty(),
                row.slot.kills, row.slot.eliminationNumber, row.slot.booyah)
        }
    )

    fun encodeRows(rows: List<MatchStatisticsCsvRow>): String = buildString {
        append(requiredHeaders.joinToString(",")).append('\n')
        rows.sortedBy { it.slotNumber }.forEach { row ->
            val values = listOf(row.slotNumber.toString(), row.playerName, row.freeFireUid,
                row.kills?.toString().orEmpty(), row.eliminationNumber?.toString().orEmpty(),
                when (row.booyah) { true -> "true"; false -> "false"; null -> "" })
            append(values.joinToString(",") { escape(it) }).append('\n')
        }
    }

    fun parse(csv: String): CsvImportPreview {
        if (csv.isBlank()) return failure("CSV file khali hai.")
        if (csv.length > MAX_CSV_CHARS) return failure("CSV file maximum 1 million characters ki ho sakti hai.")
        val records = try { parseRecords(csv) } catch (e: IllegalArgumentException) { return failure(e.message ?: "CSV format invalid hai.") }
        val nonEmpty = records.filter { it.values.any(String::isNotBlank) }
        if (nonEmpty.isEmpty()) return failure("CSV header missing hai.")
        val header = nonEmpty.first().values.map { it.trim().removePrefix("\uFEFF").lowercase(Locale.ROOT) }
        if (header.size != header.toSet().size) return CsvImportPreview(emptyList(), listOf(CsvImportIssue(nonEmpty.first().line, "CSV header mein duplicate columns hain.")), 0)
        val missing = requiredHeaders.filterNot(header::contains)
        if (missing.isNotEmpty()) return CsvImportPreview(emptyList(), listOf(CsvImportIssue(nonEmpty.first().line, "Required columns missing: ${missing.joinToString()}")), 0)
        val indices = requiredHeaders.associateWith { header.indexOf(it) }
        val data = nonEmpty.drop(1)
        if (data.size > 48) return CsvImportPreview(emptyList(), listOf(CsvImportIssue(nonEmpty.first().line, "Ek record ke liye maximum 48 player rows import ho sakti hain.")), data.size)
        val issues = mutableListOf<CsvImportIssue>()
        val rows = mutableListOf<MatchStatisticsCsvRow>()
        val seenSlots = mutableSetOf<Int>()
        val seenUids = mutableSetOf<String>()
        val seenEliminations = mutableSetOf<Int>()
        data.forEach { record ->
            if (record.values.size != header.size) { issues += CsvImportIssue(record.line, "Columns ki tadaad header se match nahi karti."); return@forEach }
            fun field(name: String) = record.values[indices.getValue(name)].trim()
            val slot = field("slot_number").toIntOrNull()
            val name = field("player_name")
            val uid = field("free_fire_uid")
            val killsRaw = field("kills")
            val eliminationRaw = field("elimination_number")
            val kills = killsRaw.takeIf(String::isNotBlank)?.toIntOrNull()
            val elimination = eliminationRaw.takeIf(String::isNotBlank)?.toIntOrNull()
            if (slot == null || slot !in 1..48) { issues += CsvImportIssue(record.line, "Slot number 1 se 48 ke darmiyan hona chahiye."); return@forEach }
            if (name.isBlank()) { issues += CsvImportIssue(record.line, "Player name khali nahi ho sakta."); return@forEach }
            if (!uid.matches(Regex("^[0-9]{5,20}$"))) { issues += CsvImportIssue(record.line, "Free Fire UID 5–20 digits ka hona chahiye."); return@forEach }
            if (!seenSlots.add(slot)) { issues += CsvImportIssue(record.line, "Slot $slot CSV mein duplicate hai."); return@forEach }
            if (!seenUids.add(uid)) { issues += CsvImportIssue(record.line, "UID $uid CSV mein duplicate hai."); return@forEach }
            if ((killsRaw.isNotBlank() && kills == null) || (eliminationRaw.isNotBlank() && elimination == null)) {
                issues += CsvImportIssue(record.line, "Kills aur elimination number whole numbers hone chahiye."); return@forEach
            }
            val booyah = when (field("booyah").lowercase(Locale.ROOT)) {
                "", "null", "—", "-" -> null
                "true", "yes", "1" -> true
                "false", "no", "0" -> false
                else -> { issues += CsvImportIssue(record.line, "BOOYAH column mein true/false ya blank use karein."); return@forEach }
            }
            val validation = runCatching {
                MatchStatValidator.requireKills(kills)
                MatchStatValidator.requireEliminationNumber(elimination)
                require(booyah != true || elimination == 1) { "Booyah sirf elimination number 1 wale player ko mil sakta hai." }
            }.exceptionOrNull()
            if (validation != null) { issues += CsvImportIssue(record.line, validation.message ?: "Statistics range invalid hai."); return@forEach }
            if (elimination != null && !seenEliminations.add(elimination)) { issues += CsvImportIssue(record.line, "Elimination number $elimination duplicate hai."); return@forEach }
            rows += MatchStatisticsCsvRow(slot, name, uid, kills, elimination, booyah)
        }
        if (data.isEmpty()) issues += CsvImportIssue(nonEmpty.first().line, "CSV mein koi player row nahi hai.")
        if (rows.count { it.booyah == true } > 1) issues += CsvImportIssue(nonEmpty.first().line, "Ek match mein sirf ek Booyah winner ho sakta hai.")
        return CsvImportPreview(rows, issues, data.size)
    }

    private data class CsvRecord(val values: List<String>, val line: Int)
    private fun parseRecords(input: String): List<CsvRecord> {
        val result = mutableListOf<CsvRecord>(); val row = mutableListOf<String>(); val field = StringBuilder()
        var quoted = false; var afterQuote = false; var atStart = true; var line = 1; var rowStart = 1; var i = 0
        fun finishField() { row += field.toString(); field.setLength(0); atStart = true; afterQuote = false }
        fun finishRow() { finishField(); result += CsvRecord(row.toList(), rowStart); row.clear(); rowStart = line }
        while (i < input.length) {
            val ch = input[i]
            when {
                quoted -> when {
                    ch == '"' && i + 1 < input.length && input[i + 1] == '"' -> { field.append('"'); i++ }
                    ch == '"' -> { quoted = false; afterQuote = true }
                    ch == '\r' -> { field.append(ch); if (i + 1 < input.length && input[i + 1] == '\n') { field.append('\n'); i++ }; line++ }
                    ch == '\n' -> { field.append(ch); line++ }
                    else -> field.append(ch)
                }
                afterQuote -> when (ch) {
                    ',' -> finishField()
                    '\r', '\n' -> { if (ch == '\r' && i + 1 < input.length && input[i + 1] == '\n') i++; line++; finishRow() }
                    ' ', '\t' -> Unit
                    else -> throw IllegalArgumentException("Closing quote ke baad sirf comma, whitespace ya line break allowed hai.")
                }
                else -> when (ch) {
                    '"' -> { if (!atStart) throw IllegalArgumentException("Quote sirf CSV field ke start par aa sakta hai."); quoted = true; atStart = false }
                    ',' -> finishField()
                    '\r', '\n' -> { if (ch == '\r' && i + 1 < input.length && input[i + 1] == '\n') i++; line++; finishRow() }
                    else -> { field.append(ch); if (ch != ' ' && ch != '\t') atStart = false }
                }
            }
            i++
        }
        require(!quoted) { "CSV mein closing quote missing hai." }
        if (afterQuote || field.isNotEmpty() || row.isNotEmpty()) { row += field.toString(); result += CsvRecord(row.toList(), rowStart) }
        return result
    }
    private fun escape(value: String) = "\"${value.replace("\"", "\"\"")}\""
    private fun failure(message: String) = CsvImportPreview(emptyList(), listOf(CsvImportIssue(1, message)), 0)
    private const val MAX_CSV_CHARS = 1_000_000
}
