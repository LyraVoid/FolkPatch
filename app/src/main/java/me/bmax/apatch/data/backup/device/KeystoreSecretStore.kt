package me.bmax.apatch.data.backup.device

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.core.content.edit
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import me.bmax.apatch.data.backup.SecretCodec
import me.bmax.apatch.data.backup.SecretStore

class KeystoreSecretStore(
    context: Context,
    private val prefsName: String = PREFS_NAME,
    private val alias: String = KEY_ALIAS,
) : SecretStore {

    private val prefs = context.applicationContext.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    override fun put(key: String, value: String) {
        val record = runCatching { SecretCodec.encryptWithGeneratedIv(secretKey(), value) }
            .onFailure { Log.w(TAG, "Unable to encrypt secret", it) }
            .getOrNull() ?: return
        prefs.edit { putString(key, record) }
    }

    override fun get(key: String): String? {
        val record = prefs.getString(key, null) ?: return null
        return runCatching { SecretCodec.decrypt(secretKey(), record) }
            .onFailure { Log.w(TAG, "Unable to decrypt secret", it) }
            .getOrNull()
    }

    override fun remove(key: String) {
        prefs.edit { remove(key) }
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        const val PREFS_NAME = "backup_secrets"
        private const val TAG = "KeystoreSecretStore"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "folkpatch_backup_secret_v1"
    }
}
