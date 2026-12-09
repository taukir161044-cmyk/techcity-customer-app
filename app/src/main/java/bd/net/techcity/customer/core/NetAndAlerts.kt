package bd.net.techcity.customer.core

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import bd.net.techcity.customer.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.system.measureTimeMillis

object AlertChannels {
    const val EXPIRY_CHANNEL = "expiry_alerts"
    const val ADMIN_PUSH_CHANNEL = "admin_notices"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val ch1 = NotificationChannel(
                EXPIRY_CHANNEL,
                context.getString(R.string.expiry_alert_title),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            val ch2 = NotificationChannel(
                ADMIN_PUSH_CHANNEL,
                context.getString(R.string.admin_push_title),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            nm.createNotificationChannel(ch1)
            nm.createNotificationChannel(ch2)
        }
    }

    fun checkOneDayBeforeExpiry(context: Context, expiryDateRaw: String?) {
        if (expiryDateRaw.isNullOrBlank()) return
        val date = runCatching {
            val clean = expiryDateRaw.take(10)
            LocalDate.parse(clean, DateTimeFormatter.ISO_LOCAL_DATE)
        }.getOrNull() ?: return

        val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), date)
        if (daysLeft in 0..1) {
            val prefs = context.getSharedPreferences("techcity_alerts", Context.MODE_PRIVATE)
            val key = "exp_alert_${date}_$daysLeft"
            if (!prefs.getBoolean(key, false)) {
                prefs.edit().putBoolean(key, true).apply()
                showNotification(
                    context = context,
                    channelId = EXPIRY_CHANNEL,
                    notificationId = 9001,
                    title = context.getString(R.string.expiry_alert_title),
                    message = context.getString(R.string.expiry_alert_1day, Fmt.date(expiryDateRaw)),
                )
            }
        }
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        message: String,
    ) {
        ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .build()
        nm.notify(notificationId, notif)
    }
}

data class PingTargetResult(
    val label: String,
    val host: String,
    val latencyMs: Long?,
    val reachable: Boolean,
)

data class SpeedTestResult(
    val downloadMbps: Double,
    val elapsedMs: Long,
    val sourceLabel: String,
)

object NetDiagnostics {
    val defaultTargets: List<Pair<String, String>> = listOf(
        "Local Gateway" to "1.1.1.1",
        "Google DNS" to "8.8.8.8",
        "Cloudflare DNS" to "1.0.0.1",
        "Quad9 DNS" to "9.9.9.9",
    )

    suspend fun pingHost(label: String, host: String, port: Int = 443, timeoutMs: Int = 2500): PingTargetResult =
        withContext(Dispatchers.IO) {
            var ok = false
            val elapsed = measureTimeMillis {
                try {
                    Socket().use { sock ->
                        sock.connect(InetSocketAddress(host, port), timeoutMs)
                        ok = true
                    }
                } catch (_: Exception) {
                    ok = false
                }
            }
            PingTargetResult(
                label = label,
                host = host,
                latencyMs = if (ok) elapsed.coerceAtLeast(1L) else null,
                reachable = ok,
            )
        }


    suspend fun runPingSuite(timeoutMs: Int = 2500): List<PingTargetResult> = withContext(Dispatchers.IO) {
        defaultTargets.map { (label, host) ->
            pingHost(label = label, host = host, timeoutMs = timeoutMs)
        }
    }

    suspend fun runSpeedTest(): SpeedTestResult = withContext(Dispatchers.IO) {
        val urls = listOf(
            "CDN" to "https://speed.cloudflare.com/__down?bytes=5000000",
            "Edge" to "https://cachefly.cachefly.net/5mb.test",
        )
        var lastError: Exception? = null
        for ((src, urlStr) in urls) {
            try {
                var totalBytes = 0L
                val elapsed = measureTimeMillis {
                    val conn = URL(urlStr).openConnection()
                    conn.connectTimeout = 6000
                    conn.readTimeout = 10000
                    conn.inputStream.use { input ->
                        val buf = ByteArray(16384)
                        while (true) {
                            val r = input.read(buf)
                            if (r <= 0) break
                            totalBytes += r
                            if (totalBytes >= 5_000_000L) break
                        }
                    }
                }
                val seconds = (elapsed / 1000.0).coerceAtLeast(0.05)
                val mbps = ((totalBytes * 8.0) / (1_000_000.0 * seconds))
                return@withContext SpeedTestResult(
                    downloadMbps = (Math.round(mbps * 100.0) / 100.0),
                    elapsedMs = elapsed,
                    sourceLabel = src,
                )
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Speed test failed")
    }
}
