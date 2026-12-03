package ua.kpi.iate.batterystorage.pw03.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.io.IOException

interface TokenStorage {
    fun saveToken(token: String, expiresAtMillis: Long)
    fun getToken(): String?
    fun getExpiresAt(): Long
    fun clear()
}

class PrefsTokenStorage(context: Context) : TokenStorage {
    private val prefs = context.getSharedPreferences("pw03_auth_prefs", Context.MODE_PRIVATE)

    override fun saveToken(token: String, expiresAtMillis: Long) {
        prefs.edit()
            .putString("jwt_token", token)
            .putLong("jwt_expires_at", expiresAtMillis)
            .apply()
    }

    override fun getToken(): String? = prefs.getString("jwt_token", null)

    override fun getExpiresAt(): Long = prefs.getLong("jwt_expires_at", 0L)

    override fun clear() {
        prefs.edit().clear().apply()
    }
}

class InMemoryTokenStorage : TokenStorage {
    private var token: String? = null
    private var expiresAt: Long = 0L

    override fun saveToken(token: String, expiresAtMillis: Long) {
        this.token = token
        this.expiresAt = expiresAtMillis
    }

    override fun getToken(): String? = token
    override fun getExpiresAt(): Long = expiresAt
    override fun clear() {
        token = null
        expiresAt = 0L
    }
}

interface NetworkChecker {
    fun isOnline(): Boolean
}

class AndroidNetworkChecker(private val context: Context) : NetworkChecker {
    override fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

enum class SimulatedNetworkFault {
    NONE,
    OFFLINE,
    HTTP_401,
    HTTP_404,
    HTTP_500
}

class AuthInterceptor(private val tokenStorage: TokenStorage) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val token = tokenStorage.getToken()
        val updated = if (!token.isNullOrBlank()) {
            request.newBuilder()
                .addHeader("Authorization", "Bearer $token")
                .build()
        } else {
            request
        }
        return chain.proceed(updated)
    }
}

class MockApiInterceptor(
    private val faultProvider: () -> SimulatedNetworkFault
) : Interceptor {
    private val gson = Gson()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath
        val fault = faultProvider()

        if (fault == SimulatedNetworkFault.HTTP_404) {
            return buildJsonResponse(request, 404, """{"error":"Ресурс СНЕ не знайдено"}""")
        }
        if (fault == SimulatedNetworkFault.HTTP_500) {
            return buildJsonResponse(request, 500, """{"error":"Внутрішня помилка телеметричного сервера"}""")
        }
        if (fault == SimulatedNetworkFault.HTTP_401) {
            return buildJsonResponse(request, 401, """{"error":"Невалідний або протермінований токен"}""")
        }

        if (path.endsWith("/auth/login")) {
            val payload = LoginResponse(
                token = "eyJhbGciOiJIUzI1NiJ9.bXlyb25vdg.pw03mock",
                expiresInSeconds = 3600L
            )
            return buildJsonResponse(request, 200, gson.toJson(payload))
        }

        if (path.endsWith("/storage/nodes")) {
            val payload = StorageClusterResponse(
                clusterName = "Кластер СНЕ ІАТЕ-10",
                nodes = listOf(
                    StorageNodeDto("N-01", "Секція А1 (LiFePO4)", "LiFePO4", 250.0, NodeTelemetryDto(84, 744.2, 27.5)),
                    StorageNodeDto("N-02", "Секція Б2 (NMC)", "Li-Ion NMC", 180.0, NodeTelemetryDto(52, 718.6, 31.2)),
                    StorageNodeDto("N-03", "Секція В3 (Резерв)", "LiFePO4", 400.0, NodeTelemetryDto(93, 756.0, 24.8))
                )
            )
            return buildJsonResponse(request, 200, gson.toJson(payload))
        }

        if (path.endsWith("/storage/tariffs")) {
            val payload = listOf(
                TariffItemDto("Нічний (23:00–07:00)", 2.16, "Заряд СНЕ"),
                TariffItemDto("Денний (07:00–17:00)", 4.32, "Очікування"),
                TariffItemDto("Піковий (17:00–23:00)", 6.85, "Розряд у мережу")
            )
            return buildJsonResponse(request, 200, gson.toJson(payload))
        }

        if (path.endsWith("/storage/secure-dispatch")) {
            val authHeader = request.header("Authorization")
            if (authHeader.isNullOrBlank() || !authHeader.startsWith("Bearer ")) {
                return buildJsonResponse(request, 401, """{"error":"Відсутній заголовок Authorization"}""")
            }
            val payload = SecureDispatchResponse("CMD-2026-10", 65.0, "Миронов Глєб")
            return buildJsonResponse(request, 200, gson.toJson(payload))
        }

        return buildJsonResponse(request, 404, """{"error":"Невідомий маршрут"}""")
    }

    private fun buildJsonResponse(request: okhttp3.Request, code: Int, json: String): Response {
        val mediaType = "application/json; charset=utf-8".toMediaType()
        return Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message(if (code == 200) "OK" else "Error $code")
            .body(json.toResponseBody(mediaType))
            .build()
    }
}

interface BatteryApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("storage/nodes")
    suspend fun getClusterNodes(): StorageClusterResponse

    @GET("storage/tariffs")
    suspend fun getTariffs(): List<TariffItemDto>

    @GET("storage/secure-dispatch")
    suspend fun getSecureDispatch(): SecureDispatchResponse
}

object ApiClientFactory {
    fun create(
        tokenStorage: TokenStorage,
        faultProvider: () -> SimulatedNetworkFault
    ): BatteryApiService {
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStorage))
            .addInterceptor(MockApiInterceptor(faultProvider))
            .build()

        return Retrofit.Builder()
            .baseUrl("https://api.battery-storage.local/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BatteryApiService::class.java)
    }
}

object NetworkErrorMapper {
    fun map(throwable: Throwable): String {
        return when (throwable) {
            is HttpException -> when (throwable.code()) {
                401 -> "HTTP 401: Потрібен повторний вхід (токен відсутній або недійсний)"
                404 -> "HTTP 404: Запитуваний ресурс не знайдено"
                500 -> "HTTP 500: Збій на сервері телеметрії СНЕ"
                else -> "HTTP ${throwable.code()}: Помилка запиту"
            }
            is IOException -> "Мережева помилка: відсутнє з'єднання з сервером"
            else -> "Помилка: ${throwable.message ?: "невідома"}"
        }
    }
}
