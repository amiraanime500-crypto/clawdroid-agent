package com.clawdroid.data.local
import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureKeyStore(context: Context) {
    private val mk = MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
    private val p: SharedPreferences = EncryptedSharedPreferences.create(context, "clawdroid_keys", mk, EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV, EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
    fun getApiKey(provider: String) = p.getString("key_$provider", null)
    fun setApiKey(provider: String, key: String) { p.edit().putString("key_$provider", key).apply() }
    fun hasApiKey(provider: String) = p.contains("key_$provider")
}