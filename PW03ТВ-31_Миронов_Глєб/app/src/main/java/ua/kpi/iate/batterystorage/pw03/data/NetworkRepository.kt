package ua.kpi.iate.batterystorage.pw03.data

import ua.kpi.iate.batterystorage.pw03.network.BatteryApiService
import ua.kpi.iate.batterystorage.pw03.network.LoginRequest
import ua.kpi.iate.batterystorage.pw03.network.NetworkChecker
import ua.kpi.iate.batterystorage.pw03.network.SecureDispatchResponse
import ua.kpi.iate.batterystorage.pw03.network.StorageNodeDto
import ua.kpi.iate.batterystorage.pw03.network.TariffItemDto
import ua.kpi.iate.batterystorage.pw03.network.TokenStorage

data class DashboardPayload(
    val clusterName: String,
    val nodes: List<StorageNodeDto>,
    val tariffs: List<TariffItemDto>,
    val fromCache: Boolean
)

class NetworkRepository(
    private val api: BatteryApiService,
    private val tokenStorage: TokenStorage,
    private val networkChecker: NetworkChecker,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    private var cachedPayload: DashboardPayload? = null
    private var cachedAtMillis: Long = 0L

    suspend fun login(login: String, password: String): String {
        if (!networkChecker.isOnline()) {
            throw IllegalStateException("Відсутнє підключення до мережі")
        }
        val response = api.login(LoginRequest(login, password))
        val expiresAt = clockMillis() + response.expiresInSeconds * 1000L
        tokenStorage.saveToken(response.token, expiresAt)
        return response.token
    }

    fun isTokenExpired(): Boolean {
        val token = tokenStorage.getToken() ?: return true
        if (token.isBlank()) return true
        return clockMillis() >= tokenStorage.getExpiresAt()
    }

    fun forceExpireToken() {
        val token = tokenStorage.getToken() ?: "expired"
        tokenStorage.saveToken(token, clockMillis() - 1000L)
    }

    fun logout() {
        tokenStorage.clear()
    }

    suspend fun loadDashboard(forceRefresh: Boolean = false): DashboardPayload {
        val age = clockMillis() - cachedAtMillis
        val existing = cachedPayload
        if (!forceRefresh && existing != null && age < 60_000L) {
            return existing.copy(fromCache = true)
        }
        if (!networkChecker.isOnline()) {
            if (existing != null) {
                return existing.copy(fromCache = true)
            }
            throw IllegalStateException("Мережа недоступна, локальний кеш порожній")
        }
        val cluster = api.getClusterNodes()
        val tariffs = api.getTariffs()
        val fresh = DashboardPayload(
            clusterName = cluster.clusterName,
            nodes = cluster.nodes,
            tariffs = tariffs,
            fromCache = false
        )
        cachedPayload = fresh
        cachedAtMillis = clockMillis()
        return fresh
    }

    suspend fun fetchSecureDispatch(): SecureDispatchResponse {
        if (!networkChecker.isOnline()) {
            throw IllegalStateException("Відсутнє підключення до мережі")
        }
        if (isTokenExpired()) {
            throw IllegalStateException("Термін дії токена вичерпано. Виконайте повторний вхід")
        }
        return api.getSecureDispatch()
    }
}
