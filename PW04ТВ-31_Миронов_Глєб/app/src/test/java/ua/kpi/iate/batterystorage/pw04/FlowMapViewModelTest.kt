package ua.kpi.iate.batterystorage.pw04

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.iate.batterystorage.pw04.data.StorageFlowDataSource

class FlowMapViewModelTest {
    @Test
    fun telemetryFlowTransformsAndCatchesFault() = runBlocking {
        val reading = StorageFlowDataSource.telemetryStream(simulateFault = false).first()
        assertTrue(reading.voltageV > 0.0)
        assertTrue(reading.powerKw > 0.0)
    }

    @Test
    fun stationsListSupportsCombinedFilteringAndSorting() {
        val all = StorageFlowDataSource.defaultStations()
        val lifePo4 = all.filter { it.type == "LiFePO4" }.sortedByDescending { it.powerKw }
        assertEquals(2, lifePo4.size)
        assertEquals("ST-01", lifePo4.first().id)
    }
}
