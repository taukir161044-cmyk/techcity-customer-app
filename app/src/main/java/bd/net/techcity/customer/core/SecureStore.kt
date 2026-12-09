package bd.net.techcity.customer.core

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Token ar sensitive jinish Android Keystore (AES-256-GCM) diye encrypt kore SharedPreferences e rakhe.
 * Key phone er bhitor theke ber hoy na. Backup bondho (manifest e allowBackup=false).
 */
class SecureStore(context: Context) {
    private val prefs = context.getSharedPreferences("secure_store", Context.MODE_PRIVATE)
    private val alias = "techcity_master_key"

    @Volatile private var cachedToken: String? = null
    @Volatile private var tokenLoaded = false

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encrypt(plain: String): String {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val ct = c.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(c.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String? = try {
        val parts = stored.split(":", limit = 2)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
        String(c.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
    } catch (e: Exception) {
        null
    }

    private fun getSecret(name: String): String? = prefs.getString(name, null)?.let { decrypt(it) }

    private fun putSecret(name: String, value: String?) {
        val e = prefs.edit()
        if (value == null) e.remove(name) else e.putString(name, encrypt(value))
        e.apply()
    }

    var lockEnabled: Boolean
        get() = prefs.getBoolean("lock_enabled", false)
        set(v) {
            prefs.edit().putBoolean("lock_enabled", v).apply()
        }

    var lastCode: String?
        get() = getSecret("last_code")
        set(v) = putSecret("last_code", v)

    /** Ei phone er nijosho random ID (ANDROID_ID na). Server e device wise logout er jonno. */
    fun deviceId(): String = getSecret("device_id") ?: UUID.randomUUID().toString().also { putSecret("device_id", it) }

    fun token(): String? {
        if (!tokenLoaded) {
            cachedToken = getSecret("token")
            tokenLoaded = true
        }
        return cachedToken
    }

    fun tokenExpiresAt(): String? = getSecret("token_exp")

    fun hasSession(): Boolean = token() != null

    fun saveSession(token: String, expiresAt: String) {
        putSecret("token", token)
        putSecret("token_exp", expiresAt)
        cachedToken = token
        tokenLoaded = true
    }

    fun clearSession() {
        putSecret("token", null)
        putSecret("token_exp", null)
        cachedToken = null
        tokenLoaded = true
    }
}
