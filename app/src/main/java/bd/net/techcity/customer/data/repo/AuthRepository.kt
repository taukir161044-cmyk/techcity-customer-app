package bd.net.techcity.customer.data.repo

import android.os.Build
import bd.net.techcity.customer.BuildConfig
import bd.net.techcity.customer.core.SecureStore
import bd.net.techcity.customer.data.api.ApiResult
import bd.net.techcity.customer.data.api.ApiService
import bd.net.techcity.customer.data.api.AppConfigDto
import bd.net.techcity.customer.data.api.ChangePasswordRequest
import bd.net.techcity.customer.data.api.CustomerDto
import bd.net.techcity.customer.data.api.LoginData
import bd.net.techcity.customer.data.api.LoginRequest
import bd.net.techcity.customer.data.api.MessageDto
import bd.net.techcity.customer.data.api.safeApi
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime

class AuthRepository(private val api: ApiService, private val store: SecureStore) {

    suspend fun config(): ApiResult<AppConfigDto> = safeApi { api.appConfig().data }

    suspend fun login(code: String, password: String): ApiResult<LoginData> {
        val c = code.trim()
        val r = safeApi {
            api.login(
                LoginRequest(
                    code = c,
                    password = password,
                    deviceId = store.deviceId(),
                    deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".take(100),
                    appVersion = BuildConfig.VERSION_NAME,
                )
            ).data
        }
        if (r is ApiResult.Ok) {
            store.saveSession(r.value.token, r.value.expiresAt)
            store.lastCode = c
        }
        return r
    }

    suspend fun me(): ApiResult<CustomerDto> = safeApi { api.me().data }

    suspend fun changePassword(current: String, new: String): ApiResult<MessageDto> =
        safeApi { api.changePassword(ChangePasswordRequest(current, new)).data }

    /** Token er meyad 10 dinar kom thakle notun token (purono ta server e bondho hoy). */
    suspend fun refreshIfNeeded() {
        val exp = store.tokenExpiresAt() ?: return
        val left = try {
            Duration.between(Instant.now(), OffsetDateTime.parse(exp).toInstant())
        } catch (e: Exception) {
            return
        }
        if (left.toDays() >= 10) return
        val r = safeApi { api.refresh().data }
        if (r is ApiResult.Ok) store.saveSession(r.value.token, r.value.expiresAt)
    }

    suspend fun logout() {
        safeApi { api.logout() }
        store.clearSession()
    }
}
