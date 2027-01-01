package com.enfiles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.enfiles.data.model.Credential
import com.enfiles.data.repository.CredentialRepository
import com.enfiles.data.settings.AppSettings
import com.enfiles.data.security.PinManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.os.SystemClock
import com.enfiles.data.settings.AutoLockTimeout
import com.enfiles.data.security.BackupManager
import android.net.Uri
import com.enfiles.data.repository.IconStorage
import android.util.Base64
import com.enfiles.data.security.PasswordStrength
import com.enfiles.data.security.VaultHealth
import org.json.JSONArray
import org.json.JSONObject

/**
 * Holds the vault data and the lock state for the UI.
 * Screens read [credentials] and call save/delete; they never touch the repository directly.
 */
class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CredentialRepository(application)
    private val pinManager = PinManager(application)
    val settings = AppSettings(application)
    val iconStorage = IconStorage(application)

    /** All credentials, sorted by service name (A-Z, ignoring case). */
    val credentials: StateFlow<List<Credential>> = repository.credentials
        .map { list -> list.sortedBy { it.serviceName.lowercase() } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val vaultHealth: StateFlow<VaultHealth> = repository.credentials
        .map { list -> PasswordStrength.analyzeVault(list) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = VaultHealth(0, 0, 0, 0, 100)
        )

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    fun isPinSet(): Boolean = pinManager.isPinSet()

    /** First launch: stores the new PIN, loads the vault and unlocks. */
    fun createPin(pin: String) {
        viewModelScope.launch {
            withContext(Dispatchers.Default) { pinManager.setPin(pin) }
            repository.load()
            _isUnlocked.value = true
        }
    }

    /** Changes existing PIN. */
    fun changePin(newPin: String) {
        viewModelScope.launch {
            withContext(Dispatchers.Default) { pinManager.setPin(newPin) }
        }
    }

    fun verifyPin(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val correct = withContext(Dispatchers.Default) { pinManager.verifyPin(pin) }
            onResult(correct)
        }
    }

    fun toggleFavorite(credential: Credential) {
        save(credential.copy(isFavorite = !credential.isFavorite))
    }

    /** Checks the PIN. On success loads the vault and unlocks, otherwise calls [onWrongPin]. */
    fun unlock(pin: String, onWrongPin: () -> Unit) {
        viewModelScope.launch {
            val correct = withContext(Dispatchers.Default) { pinManager.verifyPin(pin) }
            if (correct) {
                repository.load()
                _isUnlocked.value = true
            } else {
                onWrongPin()
            }
        }
    }

    /** Called after the system biometric prompt succeeded. */
    fun unlockWithBiometric() {
        viewModelScope.launch {
            repository.load()
            _isUnlocked.value = true
        }
    }

    /** Wipes the decrypted data from memory and shows the lock screen again. */
    fun lock() {
        repository.clear()
        _isUnlocked.value = false
    }

    // ---------- auto-lock ----------

    private var backgroundedAt: Long? = null


    /** Set to true right before opening a system picker, so coming back doesn't lock the vault. */
    var skipNextAutoLock = false

    /** Call when the app leaves the screen. */
    fun onAppBackgrounded() {
        if (_isUnlocked.value) backgroundedAt = SystemClock.elapsedRealtime()
    }

    /** Call when the app comes back. Locks if it was away longer than the chosen time. */
    fun onAppForegrounded() {
        val leftAt = backgroundedAt ?: return
        backgroundedAt = null

        if (skipNextAutoLock) {
            skipNextAutoLock = false
            return
        }

        if (!_isUnlocked.value) return

        val timeout = settings.autoLockTimeout.value
        if (timeout == AutoLockTimeout.NEVER) return

        val awayMillis = SystemClock.elapsedRealtime() - leftAt
        if (awayMillis >= timeout.millis) lock()
    }

    // ---------- backup ----------

    /** Returns the encrypted backup file content (accounts + logos). */
    suspend fun createBackup(password: String): ByteArray =
        withContext(Dispatchers.Default) {
            val icons = JSONObject()
            repository.credentials.value.forEach { credential ->
                iconStorage.exportBytes(credential.id)?.let { png ->
                    icons.put(credential.id, Base64.encodeToString(png, Base64.NO_WRAP))
                }
            }

            val root = JSONObject().apply {
                put("version", 2)
                put("credentials", JSONArray(repository.exportJson()))
                put("icons", icons)
            }
            BackupManager.encrypt(root.toString(), password)
        }

    /**
     * Decrypts the backup and merges it into the vault. Returns how many accounts were read.
     * Throws BackupManager.WrongPasswordException or BackupManager.InvalidBackupException.
     */
    suspend fun restoreBackup(data: ByteArray, password: String): Int {
        val json = withContext(Dispatchers.Default) { BackupManager.decrypt(data, password) }

        // Old backups are just a list of accounts, with no logos.
        if (json.trimStart().startsWith("[")) {
            return repository.importJson(json)
        }

        val root = JSONObject(json)

        // Logos first, so the cards find them as soon as the accounts appear.
        val icons = root.optJSONObject("icons")
        if (icons != null) {
            for (id in icons.keys()) {
                try {
                    val png = Base64.decode(icons.getString(id), Base64.NO_WRAP)
                    iconStorage.importBytes(id, png)
                } catch (e: IllegalArgumentException) {
                    // Skip a damaged logo and keep restoring the rest.
                }
            }
        }

        return repository.importJson(root.getJSONArray("credentials").toString())
    }

    /** Saves the logo first, then the account, so the Home list never shows a half-saved entry. */
    fun saveWithIcon(credential: Credential, newIconUri: Uri?, removeIcon: Boolean) {
        viewModelScope.launch {
            when {
                removeIcon -> iconStorage.delete(credential.id)
                newIconUri != null -> iconStorage.save(credential.id, newIconUri)
            }
            repository.save(credential)
        }
    }

    fun getById(id: String): Credential? = repository.getById(id)

    fun save(credential: Credential) {
        viewModelScope.launch { repository.save(credential) }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            repository.delete(id)
            iconStorage.delete(id)
        }
    }
}