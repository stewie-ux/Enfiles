package com.enfiles.data.repository

import android.content.Context
import com.enfiles.data.model.Credential
import com.enfiles.data.model.CustomField
import com.enfiles.data.model.CustomFieldType
import com.enfiles.data.security.CryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Keeps all credentials in memory (as a StateFlow the UI can observe)
 * and stores them on disk as ONE encrypted file.
 */
class CredentialRepository(context: Context) {

    private val dir = context.applicationContext.filesDir
    private val file = File(dir, "vault.enc")
    private val tempFile = File(dir, "vault.enc.tmp")
    private val mutex = Mutex()

    private val _credentials = MutableStateFlow<List<Credential>>(emptyList())
    val credentials: StateFlow<List<Credential>> = _credentials.asStateFlow()

    /** Reads and decrypts the vault file. Call once after the vault is unlocked. */
    suspend fun load() = mutex.withLock {
        withContext(Dispatchers.IO) {
            _credentials.value = readFromDisk()
        }
    }

    /** Adds a new credential, or replaces the one with the same id. */
    suspend fun save(credential: Credential) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val current = _credentials.value
            val exists = current.any { it.id == credential.id }
            val updated = if (exists) {
                current.map {
                    if (it.id == credential.id) {
                        credential.copy(updatedAt = System.currentTimeMillis())
                    } else {
                        it
                    }
                }
            } else {
                current + credential
            }
            writeToDisk(updated)
            _credentials.value = updated
        }
    }

    suspend fun delete(id: String) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val updated = _credentials.value.filterNot { it.id == id }
            writeToDisk(updated)
            _credentials.value = updated
        }
    }

    /** Removes the decrypted data from memory (the encrypted file stays on disk). */
    fun clear() {
        _credentials.value = emptyList()
    }

    // ---------- backup ----------

    /** All credentials as plain JSON text. Only ever pass this to BackupManager. */
    fun exportJson(): String {
        val array = JSONArray()
        _credentials.value.forEach { array.put(it.toJson()) }
        return array.toString()
    }

    /** Merges credentials from backup JSON into the vault. Returns how many were read. */
    suspend fun importJson(json: String): Int = mutex.withLock {
        withContext(Dispatchers.IO) {
            val array = JSONArray(json)
            val imported = List(array.length()) { index -> array.getJSONObject(index).toCredential() }

            val merged = _credentials.value.associateBy { it.id }.toMutableMap()
            imported.forEach { merged[it.id] = it }

            val updated = merged.values.toList()
            writeToDisk(updated)
            _credentials.value = updated
            imported.size
        }
    }

    fun getById(id: String): Credential? = _credentials.value.firstOrNull { it.id == id }

    // ---------- disk ----------

    private fun readFromDisk(): List<Credential> {
        if (!file.exists()) return emptyList()
        val json = String(CryptoManager.decrypt(file.readBytes()), Charsets.UTF_8)
        val array = JSONArray(json)
        return List(array.length()) { index -> array.getJSONObject(index).toCredential() }
    }

    private fun writeToDisk(list: List<Credential>) {
        val array = JSONArray()
        list.forEach { array.put(it.toJson()) }
        val encrypted = CryptoManager.encrypt(array.toString().toByteArray(Charsets.UTF_8))

        // Write to a temp file first, then rename, so a crash can't corrupt the vault.
        tempFile.writeBytes(encrypted)
        if (!tempFile.renameTo(file)) {
            file.delete()
            tempFile.renameTo(file)
        }
    }

    // ---------- JSON conversion ----------

    private fun Credential.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("serviceName", serviceName)
        put("username", username)
        put("email", email)
        put("password", password)
        put("websiteUrl", websiteUrl)
        put("notes", notes)
        put("isFavorite", isFavorite)
        put("category", category)
        put("createdAt", createdAt)
        put("updatedAt", updatedAt)
        put("customFields", JSONArray().also { fields ->
            customFields.forEach { field ->
                fields.put(JSONObject().apply {
                    put("id", field.id)
                    put("label", field.label)
                    put("value", field.value)
                    put("type", field.type.name)
                    put("isSensitive", field.isSensitive)
                })
            }
        })
    }

    private fun JSONObject.toCredential(): Credential {
        val fieldsArray = optJSONArray("customFields") ?: JSONArray()
        val fields = List(fieldsArray.length()) { index ->
            val obj = fieldsArray.getJSONObject(index)
            val isSensitive = obj.optBoolean("isSensitive", true)
            val typeName = obj.optString("type", "")
            val type = CustomFieldType.entries.firstOrNull { it.name == typeName }
                ?: if (isSensitive) CustomFieldType.HIDDEN else CustomFieldType.TEXT
            CustomField(
                id = obj.getString("id"),
                label = obj.getString("label"),
                value = obj.getString("value"),
                type = type,
                isSensitive = isSensitive
            )
        }
        return Credential(
            id = getString("id"),
            serviceName = getString("serviceName"),
            username = optString("username", ""),
            email = optString("email", ""),
            password = optString("password", ""),
            websiteUrl = optString("websiteUrl", ""),
            notes = optString("notes", ""),
            customFields = fields,
            isFavorite = optBoolean("isFavorite", false),
            category = optString("category", "Login"),
            createdAt = optLong("createdAt", System.currentTimeMillis()),
            updatedAt = optLong("updatedAt", System.currentTimeMillis())
        )
    }
}