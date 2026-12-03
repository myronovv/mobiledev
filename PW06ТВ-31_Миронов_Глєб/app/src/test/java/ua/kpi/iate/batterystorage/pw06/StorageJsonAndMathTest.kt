package ua.kpi.iate.batterystorage.pw06

import org.junit.Assert.assertEquals
import org.junit.Test
import ua.kpi.iate.batterystorage.pw06.data.JsonHistorySerializer
import ua.kpi.iate.batterystorage.pw06.data.StorageHistoryEntry

class StorageJsonAndMathTest {
    @Test
    fun jsonRoundTripPreservesHistoryEntries() {
        val original = listOf(
            StorageHistoryEntry("2026-12-03 10:00", 48.5, "Заряд"),
            StorageHistoryEntry("2026-12-03 14:30", 62.0, "Розряд")
        )
        val json = JsonHistorySerializer.toJson(original)
        val parsed = JsonHistorySerializer.fromJson(json)
        assertEquals(2, parsed.size)
        assertEquals(48.5, parsed[0].powerKw, 0.01)
        assertEquals("Розряд", parsed[1].status)
    }
}
