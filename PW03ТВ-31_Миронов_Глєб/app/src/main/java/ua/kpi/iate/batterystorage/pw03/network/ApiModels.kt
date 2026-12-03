package ua.kpi.iate.batterystorage.pw03.network

data class NodeTelemetryDto(
    val socPercent: Int,
    val voltageV: Double,
    val temperatureC: Double
)

data class StorageNodeDto(
    val id: String,
    val title: String,
    val chemistry: String,
    val capacityKwh: Double,
    val telemetry: NodeTelemetryDto
)

data class StorageClusterResponse(
    val clusterName: String,
    val nodes: List<StorageNodeDto>
)

data class TariffItemDto(
    val zone: String,
    val priceUahPerKwh: Double,
    val recommendedMode: String
)

data class LoginRequest(
    val login: String,
    val password: String
)

data class LoginResponse(
    val token: String,
    val expiresInSeconds: Long
)

data class SecureDispatchResponse(
    val dispatchCommandId: String,
    val targetPowerKw: Double,
    val authorizedUser: String
)
