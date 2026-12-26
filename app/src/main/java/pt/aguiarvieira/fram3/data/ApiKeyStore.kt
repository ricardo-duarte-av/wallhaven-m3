package pt.aguiarvieira.fram3.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface ApiKeyStore {
    val apiKey: Flow<String?>

    /**
     * The key's owner, as given by the user: Wallhaven never says. Null without a key, and with one
     * saved before the app asked for the name.
     */
    val username: Flow<String?>

    suspend fun save(key: String, username: String)
    suspend fun saveUsername(username: String)

    /** Removes both. */
    suspend fun clear()
}

private val Context.accountDataStore: DataStore<Preferences> by preferencesDataStore("account")

/** Keeps the API key in DataStore, encrypted with an AES key held by the Android Keystore. */
class EncryptedApiKeyStore(context: Context) : ApiKeyStore {
    private val dataStore = context.applicationContext.accountDataStore

    override val apiKey: Flow<String?> = dataStore.data
        .map { it[API_KEY] }
        .distinctUntilChanged()
        .map { stored -> stored?.let(::decrypt) }
        .flowOn(Dispatchers.IO)

    override val username: Flow<String?> = dataStore.data.map { it[USERNAME] }.distinctUntilChanged()

    override suspend fun saveUsername(username: String) {
        dataStore.edit { it[USERNAME] = username }
    }

    override suspend fun save(key: String, username: String) {
        val encrypted = withContext(Dispatchers.IO) { encrypt(key) }
        dataStore.edit {
            it[API_KEY] = encrypted
            it[USERNAME] = username
        }
    }

    override suspend fun clear() {
        dataStore.edit {
            it.remove(API_KEY)
            it.remove(USERNAME)
        }
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        return Base64.encodeToString(cipher.iv + cipher.doFinal(plain.encodeToByteArray()), Base64.NO_WRAP)
    }

    /** Null if the Keystore entry is gone or changed; the user then enters the key again. */
    private fun decrypt(stored: String): String? = try {
        val bytes = Base64.decode(stored, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, bytes, 0, IV_LENGTH))
        cipher.doFinal(bytes, IV_LENGTH, bytes.size - IV_LENGTH).decodeToString()
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    @Synchronized
    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }
        (keyStore.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(
            ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
            .apply { init(spec) }
            .generateKey()
    }

    private companion object {
        val API_KEY = stringPreferencesKey("api_key")
        val USERNAME = stringPreferencesKey("username")
        const val PROVIDER = "AndroidKeyStore"
        const val ALIAS = "wallhaven_api_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
    }
}
