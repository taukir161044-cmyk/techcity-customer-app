package bd.net.techcity.customer.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

object Fmt {
    fun month(ym: String?): String = try {
        YearMonth.parse(ym!!.take(7)).format(DateTimeFormatter.ofPattern("MMM yyyy", Locale.getDefault()))
    } catch (e: Exception) {
        ym ?: "-"
    }

    fun bytes(b: Long): String {
        val gb = b / 1_073_741_824.0
        return if (gb >= 1) String.format(Locale.US, "%.2f GB", gb) else String.format(Locale.US, "%.0f MB", b / 1_048_576.0)
    }

    fun dateTime(iso: String?): String = try {
        OffsetDateTime.parse(iso).atZoneSameInstant(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.getDefault()))
    } catch (e: Exception) {
        iso ?: "-"
    }

    fun hm(seconds: Long): String = "${seconds / 3600}h ${(seconds % 3600) / 60}m"

    fun money(v: Double): String = "৳ " + String.format(Locale.US, "%,.0f", v)

    fun date(iso: String?): String {
        if (iso.isNullOrBlank()) return "-"
        return try {
            LocalDate.parse(iso.take(10)).format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault()))
        } catch (e: Exception) {
            iso.take(10)
        }
    }
}

object Biometrics {
    private fun authenticators(): Int =
        if (Build.VERSION.SDK_INT >= 30) BIOMETRIC_WEAK or DEVICE_CREDENTIAL else BIOMETRIC_WEAK

    fun canUse(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(authenticators()) == BiometricManager.BIOMETRIC_SUCCESS

    fun prompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String?,
        cancelText: String,
        onSuccess: () -> Unit,
        onFail: () -> Unit,
    ) {
        val auth = authenticators()
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setAllowedAuthenticators(auth)
            .apply {
                if (subtitle != null) setSubtitle(subtitle)
                if (auth and DEVICE_CREDENTIAL == 0) setNegativeButtonText(cancelText)
            }
            .build()

        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = onFail()
            }
        )
        prompt.authenticate(info)
    }
}
