package bd.net.techcity.customer.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

object AppJson {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
}

sealed class ApiResult<out T> {
    data class Ok<out T>(val value: T) : ApiResult<T>()

    data class Fail(
        val message: String,
        val code: String? = null,
        val status: Int = 0,
        val retryAfter: Int? = null,
        val fieldErrors: Map<String, String> = emptyMap(),
    ) : ApiResult<Nothing>()
}

@Serializable
private data class ErrorBody(
    val message: String? = null,
    val code: String? = null,
    @SerialName("retry_after") val retryAfter: Int? = null,
    val errors: Map<String, List<String>>? = null,
)

/** Retrofit call ke Ok/Fail e mora. Network, HTTP error, JSON shob handle kore. */
suspend fun <T> safeApi(block: suspend () -> T): ApiResult<T> = try {
    ApiResult.Ok(block())
} catch (e: HttpException) {
    val body = try {
        e.response()?.errorBody()?.string()?.let { AppJson.json.decodeFromString<ErrorBody>(it) }
    } catch (_: Exception) {
        null
    }
    ApiResult.Fail(
        message = body?.message ?: "HTTP ${e.code()}",
        code = body?.code ?: if (e.code() == 422) "validation" else null,
        status = e.code(),
        retryAfter = body?.retryAfter,
        fieldErrors = body?.errors?.mapValues { it.value.firstOrNull() ?: "" } ?: emptyMap(),
    )
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    ApiResult.Fail(message = "network", code = "network")
} catch (e: Exception) {
    ApiResult.Fail(message = "unknown", code = "unknown")
}
