package ua.kpi.iate.batterystorage.pw03

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.iate.batterystorage.pw03.data.NetworkRepository
import ua.kpi.iate.batterystorage.pw03.network.ApiClientFactory
import ua.kpi.iate.batterystorage.pw03.network.InMemoryTokenStorage
import ua.kpi.iate.batterystorage.pw03.network.NetworkChecker
import ua.kpi.iate.batterystorage.pw03.network.NetworkErrorMapper
import ua.kpi.iate.batterystorage.pw03.network.SimulatedNetworkFault

class FakeNetworkChecker(var online: Boolean = true) : NetworkChecker {
    override fun isOnline(): Boolean = online
}

class NetworkRepositoryTest {
    @Test
    fun loginAndSecureDispatchSucceedWithInterceptor() = runBlocking {
        val storage = InMemoryTokenStorage()
        val api = ApiClientFactory.create(storage) { SimulatedNetworkFault.NONE }
        val repo = NetworkRepository(api, storage, FakeNetworkChecker(true))

        val token = repo.login("myronov_tv31", "123456")
        assertTrue(token.isNotBlank())
        assertFalse(repo.isTokenExpired())

        val secure = repo.fetchSecureDispatch()
        assertEquals("CMD-2026-10", secure.dispatchCommandId)
    }

    @Test
    fun dashboardCachesSecondRequest() = runBlocking {
        val storage = InMemoryTokenStorage()
        val api = ApiClientFactory.create(storage) { SimulatedNetworkFault.NONE }
        val repo = NetworkRepository(api, storage, FakeNetworkChecker(true))

        val first = repo.loadDashboard(forceRefresh = true)
        assertFalse(first.fromCache)
        assertEquals(3, first.nodes.size)

        val second = repo.loadDashboard(forceRefresh = false)
        assertTrue(second.fromCache)
    }

    @Test
    fun http500IsMappedToUkrainianError() = runBlocking {
        val storage = InMemoryTokenStorage()
        val api = ApiClientFactory.create(storage) { SimulatedNetworkFault.HTTP_500 }
        val repo = NetworkRepository(api, storage, FakeNetworkChecker(true))

        var mapped = ""
        try {
            repo.loadDashboard(forceRefresh = true)
        } catch (t: Throwable) {
            mapped = NetworkErrorMapper.map(t)
        }
        assertTrue(mapped.contains("HTTP 500"))
    }
}
