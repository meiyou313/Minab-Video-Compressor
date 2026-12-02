package com.pocketbrake.app.data

import org.junit.Assert.assertTrue
import org.junit.Test

class AppBugLoggerTest {

    @Test
    fun formatTxtReportIncludesHeaderAndAllEntries() {
        val entries = listOf(
            BugLogEntry(
                id = "1",
                timestampMs = 1_700_000_000_000L,
                level = BugLogLevel.ERROR,
                category = "FFMPEG",
                title = "HandBrake encode failed: demo.mp4",
                details = "moov atom not found"
            ),
            BugLogEntry(
                id = "2",
                timestampMs = 1_700_000_005_000L,
                level = BugLogLevel.WARN,
                category = "PROBE",
                title = "Fallback probe",
                details = ""
            )
        )

        val report = AppBugLogger.formatTxtReport(
            entries = entries,
            deviceHeader = "=== Minab Video Compressor — Diagnostic Bug Log ===\nApp Version: 0.1.0"
        )

        assertTrue(report.contains("Minab Video Compressor — Diagnostic Bug Log"))
        assertTrue(report.contains("Total Entries: 2"))
        assertTrue(report.contains("[#1]"))
        assertTrue(report.contains("ERROR | FFMPEG"))
        assertTrue(report.contains("Title: HandBrake encode failed: demo.mp4"))
        assertTrue(report.contains("moov atom not found"))
        assertTrue(report.contains("[#2]"))
        assertTrue(report.contains("WARN | PROBE"))
    }

    @Test
    fun formatTxtReportHandlesEmptyLogsGracefully() {
        val report = AppBugLogger.formatTxtReport(
            entries = emptyList(),
            deviceHeader = "=== Minab Header ==="
        )

        assertTrue(report.contains("Total Entries: 0"))
        assertTrue(report.contains("No recorded bugs or diagnostic events."))
    }
}
