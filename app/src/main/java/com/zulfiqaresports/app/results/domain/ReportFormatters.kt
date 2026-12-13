package com.zulfiqaresports.app.results.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportFormatters {

    fun score(value: Double): String = String.format(Locale.US, "%.2f", value)

    fun generatedAt(epochMillis: Long): String =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date(epochMillis))

    fun safeFileName(value: String): String {
        val cleaned = value.trim()
            .replace(Regex("[^A-Za-z0-9._-]+"), "-")
            .trim('-', '.', '_')
        return cleaned.ifBlank { "zfq-results" }.take(64)
    }
}
