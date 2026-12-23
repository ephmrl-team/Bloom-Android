package pw.ephmrl.bloom.sdk.storage

import android.annotation.SuppressLint
import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import pw.ephmrl.bloom.core.BloomLog
import pw.ephmrl.bloom.sdk.BloomSdkException
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object BloomStorage {
    private const val PREFERENCES = "bloom_sdk"
    private const val DATABASE_KEY = "db_encryption_key"
    private const val RECOVERY_KEY = "recovery_key"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "bloom_root_db_key"
    private const val TAG = "BloomStorage"
    private const val KEY_LENGTH = 32
    private const val IV_LENGTH = 12
    private const val GCM_TAG_BITS = 128

    fun databaseDirectory(context: Context): File =
        File(context.filesDir, "bloom-root").apply { mkdirs() }


    fun resetDatabase(context: Context) {
        databaseDirectory(context).listFiles()?.forEach { it.deleteRecursively() }
    }

    @SuppressLint("ApplySharedPref")
    fun databaseKey(context: Context): ByteArray {

        val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
        val stored = preferences.getString(DATABASE_KEY, null)

        if (stored != null) {
            decrypt(stored)?.let { return it }



            BloomLog.w(TAG, "stored database key is unreadable, creating a new one")
            preferences.edit().remove(DATABASE_KEY).commit()
            runCatching {
                KeyStore.getInstance(KEYSTORE).apply { load(null) }.deleteEntry(KEY_ALIAS)
            }
            resetDatabase(context)
        }

        val key = randomKey()
        val encoded = try {
            encrypt(key)
        } catch (error: Exception) {
            throw BloomSdkException.DatabaseKeyUnavailable(error)
        }
        preferences.edit().putString(DATABASE_KEY, encoded).commit()
        return key
    }

    fun randomKey(): ByteArray = ByteArray(KEY_LENGTH).also { SecureRandom().nextBytes(it) }

    @SuppressLint("ApplySharedPref")
    fun saveRecoveryKey(context: Context, rawKey: String) {
        val encoded = encrypt(rawKey.toByteArray(Charsets.UTF_8))
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .putString(RECOVERY_KEY, encoded)
            .commit()
    }

    fun recoveryKey(context: Context): String? {
        val stored = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .getString(RECOVERY_KEY, null) ?: return null
        return decrypt(stored)?.toString(Charsets.UTF_8)
    }

    @SuppressLint("ApplySharedPref")
    fun clearRecoveryKey(context: Context) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
            .edit()
            .remove(RECOVERY_KEY)
            .commit()
    }

    private fun encrypt(plainText: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val ciphertext = cipher.doFinal(plainText)
        val payload = cipher.iv + ciphertext
        return Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): ByteArray? = try {
        val payload = Base64.decode(encoded, Base64.DEFAULT)
        if (payload.size <= IV_LENGTH) {
            null
        } else {
            val iv = payload.copyOfRange(0, IV_LENGTH)
            val ciphertext = payload.copyOfRange(IV_LENGTH, payload.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        }
    } catch (_: Exception) {
        null
    }

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let {
            return it.secretKey
        }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }
}
