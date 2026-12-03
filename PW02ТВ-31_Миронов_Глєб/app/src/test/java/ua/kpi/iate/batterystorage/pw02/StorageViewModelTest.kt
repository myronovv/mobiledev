package ua.kpi.iate.batterystorage.pw02

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import ua.kpi.iate.batterystorage.pw02.data.BatteryUnitEntity
import ua.kpi.iate.batterystorage.pw02.data.RemoteFallbackDataSource
import ua.kpi.iate.batterystorage.pw02.data.StorageDataSource
import ua.kpi.iate.batterystorage.pw02.data.StorageRepository
import ua.kpi.iate.batterystorage.pw02.viewmodel.StorageViewModel

class InMemoryLocalDataSource : StorageDataSource {
    private val items = mutableListOf<BatteryUnitEntity>()
    private var seq = 1

    override fun getAll(): List<BatteryUnitEntity> = items.toList()
    override fun search(query: String): List<BatteryUnitEntity> =
        items.filter { it.name.contains(query, true) || it.operatorEmail.contains(query, true) }

    override fun insert(unit: BatteryUnitEntity): Long {
        unit.id = seq++
        items.add(0, unit)
        return unit.id.toLong()
    }

    override fun update(unit: BatteryUnitEntity) {
        val idx = items.indexOfFirst { it.id == unit.id }
        if (idx >= 0) items[idx] = unit
    }

    override fun delete(unit: BatteryUnitEntity) {
        items.removeAll { it.id == unit.id }
    }
}

class StorageViewModelTest {
    @Test
    fun initialSyncPopulatesLocalAndSummary() {
        val repo = StorageRepository(InMemoryLocalDataSource(), RemoteFallbackDataSource())
        val vm = StorageViewModel(repo)
        assertEquals(3, vm.summary.value.totalUnits)
        assertEquals(930.0, vm.summary.value.totalCapacityKwh, 0.1)
    }

    @Test
    fun formValidationRejectsInvalidEmailAndShortPin() {
        val repo = StorageRepository(InMemoryLocalDataSource(), RemoteFallbackDataSource())
        val vm = StorageViewModel(repo)
        assertNotNull(vm.validateAndSaveUnit(0, "СНЕ-Г4", "bad-email", "123456", "100", "25", "70"))
        assertNotNull(vm.validateAndSaveUnit(0, "СНЕ-Г4", "ok@kpi.ua", "123", "100", "25", "70"))
        assertNull(vm.validateAndSaveUnit(0, "СНЕ-Г4", "ok@kpi.ua", "123456", "100", "25", "70"))
        assertEquals(4, vm.summary.value.totalUnits)
    }

    @Test
    fun searchFiltersUnitsReactively() {
        val repo = StorageRepository(InMemoryLocalDataSource(), RemoteFallbackDataSource())
        val vm = StorageViewModel(repo)
        vm.updateSearchQuery("Резерв")
        assertEquals(1, vm.units.value.size)
    }
}
