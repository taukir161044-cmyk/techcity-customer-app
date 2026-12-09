package bd.net.techcity.customer.data.api

import bd.net.techcity.customer.BuildConfig
import bd.net.techcity.customer.core.SecureStore
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import okhttp3.ConnectionSpec
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

class ApiClient(
    private val store: SecureStore,
    private val onUnauthorized: () -> Unit,
) {
    private val authInterceptor = Interceptor { chain ->
        val token = store.token()
        val req = chain.request().newBuilder()
            .header("Accept", "application/json")
            .header("X-App-Version", BuildConfig.VERSION_NAME)
            .apply { if (token != null) header("Authorization", "Bearer $token") }
            .build()
        val res = chain.proceed(req)
        if (res.code == 401 && token != null) onUnauthorized()
        res
    }

    private val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        // Release: shudhu TLS 1.2/1.3. Debug: local http o chole.
        .connectionSpecs(
            if (BuildConfig.DEBUG) listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.CLEARTEXT)
            else listOf(ConnectionSpec.RESTRICTED_TLS)
        )
        // Certificate pinning (Step 6): .certificatePinner(CertificatePinner.Builder().add("isp.techcity.net.bd", "sha256/...").build())
        .addInterceptor(authInterceptor)
        .apply {
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BASIC
                    redactHeader("Authorization")
                })
            }
        }
        .build()

    val service: ApiService = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(okHttp)
        .addConverterFactory(AppJson.json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ApiService::class.java)
}
