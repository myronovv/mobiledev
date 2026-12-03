package ua.kpi.iate.batterystorage.pw02.data

interface StorageDataSource {
    fun getAll(): List<BatteryUnitEntity>
    fun search(query: String): List<BatteryUnitEntity>
    fun insert(unit: BatteryUnitEntity): Long
    fun update(unit: BatteryUnitEntity)
    fun delete(unit: BatteryUnitEntity)
}

class LocalRoomDataSource(private val dao: BatteryUnitDao) : StorageDataSource {
    override fun getAll(): List<BatteryUnitEntity> = dao.getAll()
    override fun search(query: String): List<BatteryUnitEntity> = dao.search(query)
    override fun insert(unit: BatteryUnitEntity): Long = dao.insert(unit)
    override fun update(unit: BatteryUnitEntity) = dao.update(unit)
    override fun delete(unit: BatteryUnitEntity) = dao.delete(unit)
}

class RemoteFallbackDataSource : StorageDataSource {
    private val remoteCache = mutableListOf(
        BatteryUnitEntity("СНЕ-Блок А1 (LiFePO4)", "dispatch@kpi.ua", 250.0, 60.0, 82).apply { id = 101 },
        BatteryUnitEntity("СНЕ-Блок Б2 (Резерв)", "reserve@kpi.ua", 180.0, 45.0, 64).apply { id = 102 },
        BatteryUnitEntity("СНЕ-Контейнер В3", "grid@kpi.ua", 500.0, 120.0, 91).apply { id = 103 }
    )

    override fun getAll(): List<BatteryUnitEntity> = remoteCache.toList()

    override fun search(query: String): List<BatteryUnitEntity> {
        val q = query.trim().lowercase()
        return remoteCache.filter {
            it.name.lowercase().contains(q) || it.operatorEmail.lowercase().contains(q)
        }
    }

    override fun insert(unit: BatteryUnitEntity): Long {
        val nextId = (remoteCache.maxOfOrNull { it.id } ?: 100) + 1
        unit.id = nextId
        remoteCache.add(0, unit)
        return nextId.toLong()
    }

    override fun update(unit: BatteryUnitEntity) {
        val idx = remoteCache.indexOfFirst { it.id == unit.id }
        if (idx >= 0) remoteCache[idx] = unit
    }

    override fun delete(unit: BatteryUnitEntity) {
        remoteCache.removeAll { it.id == unit.id }
    }
}

class StorageRepository(
    private val localSource: StorageDataSource,
    private val remoteSource: StorageDataSource
) {
    fun getUnits(preferRemote: Boolean = false): Pair<List<BatteryUnitEntity>, String> {
        val local = localSource.getAll()
        if (!preferRemote && local.isNotEmpty()) {
            return local to "Джерело: локальна БД Room (${local.size} од.)"
        }
        val remote = remoteSource.getAll()
        if (local.isEmpty()) {
            remote.forEach { copy ->
                localSource.insert(
                    BatteryUnitEntity(
                        copy.name,
                        copy.operatorEmail,
                        copy.capacityKwh,
                        copy.powerKw,
                        copy.socPercent
                    )
                )
            }
            return localSource.getAll() to "Синхронізовано з віддаленого джерела у Room"
        }
        return remote to "Джерело: віддалений сервер (${remote.size} од.)"
    }

    fun searchUnits(query: String): List<BatteryUnitEntity> {
        return if (query.isBlank()) localSource.getAll() else localSource.search(query)
    }

    fun saveUnit(unit: BatteryUnitEntity): Long {
        return if (unit.id == 0) {
            localSource.insert(unit)
        } else {
            localSource.update(unit)
            unit.id.toLong()
        }
    }

    fun deleteUnit(unit: BatteryUnitEntity) {
        localSource.delete(unit)
    }
}
