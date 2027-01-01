package com.enfiles.ui.screens.settings

import android.content.ClipData
import android.net.Uri
import android.os.Build
import android.os.PersistableBundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enfiles.data.security.BackupManager
import com.enfiles.data.settings.AutoLockTimeout
import com.enfiles.data.settings.ChipShapeStyle
import com.enfiles.data.settings.ColorTheme
import com.enfiles.data.settings.ThemeMode
import com.enfiles.ui.components.MaterialSymbol
import com.enfiles.ui.components.PasswordGeneratorDialog
import com.enfiles.ui.screens.lock.BiometricAuth
import com.enfiles.ui.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.ColorFilter
import com.enfiles.R

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val activity = LocalActivity.current as ComponentActivity
    val viewModel: VaultViewModel = viewModel(viewModelStoreOwner = activity)
    val settings = viewModel.settings
    val context = LocalContext.current

    val themeMode by settings.themeMode.collectAsState()
    val dynamicColor by settings.dynamicColor.collectAsState()
    val colorTheme by settings.colorTheme.collectAsState()
    val chipShapeStyle by settings.chipShapeStyle.collectAsState()
    val biometricEnabled by settings.biometricEnabled.collectAsState()
    val autoLock by settings.autoLockTimeout.collectAsState()
    val biometricAvailable = remember { BiometricAuth.isAvailable(context) }

    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showColorThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showChipShapeDialog by rememberSaveable { mutableStateOf(false) }
    var showAutoLockDialog by rememberSaveable { mutableStateOf(false) }
    var showChangePinDialog by rememberSaveable { mutableStateOf(false) }
    var showGenerator by rememberSaveable { mutableStateOf(false) }
    var showAboutSheet by rememberSaveable { mutableStateOf(false) }

    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()

    var importUri by remember { mutableStateOf<Uri?>(null) }
    var importBusy by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        importUri = uri
    }

    var showExportDialog by rememberSaveable { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val password = exportPassword
        exportPassword = ""
        if (uri != null && password.isNotEmpty()) {
            scope.launch {
                try {
                    val data = viewModel.createBackup(password)
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(data) }
                            ?: throw IOException("Can't open file")
                    }
                    Toast.makeText(context, "Encrypted backup saved", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Log.e("BackupExport", "Backup failed", e)
                    Toast.makeText(context, "Backup failed: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp)
    ) {
        // Header
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 8.dp)
            )
        }

        // Appearance
        item {
            SectionLabel("Appearance")
            val appearanceItems = buildList<@Composable (Shape) -> Unit> {
                add { shape ->
                    SettingsCardRow(
                        symbolName = "colors",
                        title = "Theme",
                        subtitle = themeMode.label,
                        shape = shape,
                        onClick = { showThemeDialog = true }
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add { shape ->
                        SettingsCardRow(
                            symbolName = "color_lens",
                            title = "Dynamic color",
                            subtitle = if (dynamicColor) "From wallpaper" else "Custom palette",
                            shape = shape,
                            onClick = { settings.setDynamicColor(!dynamicColor) },
                            trailing = {
                                Switch(
                                    checked = dynamicColor,
                                    onCheckedChange = { settings.setDynamicColor(it) }
                                )
                            }
                        )
                    }
                }
                if (!dynamicColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    add { shape ->
                        SettingsCardRow(
                            symbolName = "color_lens",
                            title = "Color palette",
                            subtitle = colorTheme.label,
                            shape = shape,
                            onClick = { showColorThemeDialog = true }
                        )
                    }
                }
                add { shape ->
                    SettingsCardRow(
                        symbolName = "rounded_corner",
                        title = "Chip shape",
                        subtitle = chipShapeStyle.label,
                        shape = shape,
                        onClick = { showChipShapeDialog = true }
                    )
                }
            }
            SettingsGroup(appearanceItems)
        }

        // Security
        item {
            SectionLabel("Security")
            SettingsGroup(
                listOf(
                    { shape ->
                        SettingsCardRow(
                            symbolName = "lock",
                            title = "Biometric unlock",
                            subtitle = if (biometricAvailable) {
                                "Fingerprint or face"
                            } else {
                                "Not enrolled on device"
                            },
                            shape = shape,
                            onClick = if (biometricAvailable) {
                                { settings.setBiometricEnabled(!biometricEnabled) }
                            } else null,
                            trailing = {
                                Switch(
                                    checked = biometricEnabled && biometricAvailable,
                                    onCheckedChange = { settings.setBiometricEnabled(it) },
                                    enabled = biometricAvailable
                                )
                            }
                        )
                    },
                    { shape ->
                        SettingsCardRow(
                            symbolName = "timer",
                            title = "Auto-lock",
                            subtitle = autoLock.label,
                            shape = shape,
                            onClick = { showAutoLockDialog = true }
                        )
                    },
                    { shape ->
                        SettingsCardRow(
                            symbolName = "lock_reset",
                            title = "Change PIN",
                            subtitle = "Update 4-digit passcode",
                            shape = shape,
                            onClick = { showChangePinDialog = true }
                        )
                    }
                )
            )
        }

        // Tools
        item {
            SectionLabel("Tools")
            SettingsGroup(
                listOf { shape ->
                    SettingsCardRow(
                        symbolName = "password",
                        title = "Password generator",
                        subtitle = "Create strong passwords",
                        shape = shape,
                        onClick = { showGenerator = true }
                    )
                }
            )
        }

        // Backup & Restore
        item {
            SectionLabel("Backup")
            SettingsGroup(
                listOf(
                    { shape ->
                        SettingsCardRow(
                            symbolName = "upload",
                            title = "Export backup",
                            subtitle = "Encrypted .pussy file",
                            shape = shape,
                            onClick = { showExportDialog = true }
                        )
                    },
                    { shape ->
                        SettingsCardRow(
                            symbolName = "download",
                            title = "Restore backup",
                            subtitle = "Import from file",
                            shape = shape,
                            onClick = {
                                viewModel.skipNextAutoLock = true
                                importLauncher.launch(arrayOf("*/*"))
                            }
                        )
                    }
                )
            )
        }

        // About
        item {
            SectionLabel("About")
            SettingsGroup(
                listOf(
                    { shape ->
                        SettingsCardRow(
                            symbolName = "info",
                            title = "Enfiles",
                            subtitle = "Version 1.0.01",
                            shape = shape,
                            onClick = { showAboutSheet = true }
                        )
                    },
                    { shape ->
                        SettingsCardRow(
                            symbolName = "shield",
                            title = "Encryption",
                            subtitle = "PBKDF2 (120,000 rounds) · AES-256 GCM",
                            shape = shape
                        )
                    }
                )
            )
        }
    }

    if (showThemeDialog) {
        ChoiceSheet(
            title = "Theme",
            options = ThemeMode.entries,
            selected = themeMode,
            label = { it.label },
            onSelect = { settings.setThemeMode(it) },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showColorThemeDialog) {
        ChoiceSheet(
            title = "Color palette",
            options = ColorTheme.entries,
            selected = colorTheme,
            label = { it.label },
            onSelect = { settings.setColorTheme(it) },
            onDismiss = { showColorThemeDialog = false }
        )
    }

    if (showChipShapeDialog) {
        ChoiceSheet(
            title = "Chip shape",
            options = ChipShapeStyle.entries,
            selected = chipShapeStyle,
            label = { it.label },
            onSelect = { settings.setChipShapeStyle(it) },
            onDismiss = { showChipShapeDialog = false }
        )
    }

    if (showAutoLockDialog) {
        ChoiceSheet(
            title = "Auto-lock",
            options = AutoLockTimeout.entries,
            selected = autoLock,
            label = { it.label },
            onSelect = { settings.setAutoLockTimeout(it) },
            onDismiss = { showAutoLockDialog = false }
        )
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            onConfirm = { newPin ->
                viewModel.changePin(newPin)
                Toast.makeText(context, "PIN updated", Toast.LENGTH_SHORT).show()
                showChangePinDialog = false
            },
            onDismiss = { showChangePinDialog = false }
        )
    }

    if (showGenerator) {
        PasswordGeneratorDialog(
            confirmLabel = "Copy password",
            onUse = { generated ->
                scope.launch {
                    val clip = ClipData.newPlainText("Password", generated)
                    clip.description.extras = PersistableBundle().apply {
                        putBoolean("android.content.extra.IS_SENSITIVE", true)
                    }
                    clipboard.setClipEntry(ClipEntry(clip))
                    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                        Toast.makeText(context, "Password copied", Toast.LENGTH_SHORT).show()
                    }
                }
                showGenerator = false
            },
            onDismiss = { showGenerator = false }
        )
    }

    if (showAboutSheet) {
        AboutAppSheet(onDismiss = { showAboutSheet = false })
    }

    if (showExportDialog) {
        ExportPasswordDialog(
            onConfirm = { password ->
                exportPassword = password
                showExportDialog = false
                viewModel.skipNextAutoLock = true
                val stamp = SimpleDateFormat("yyyy-MM-dd-HH-mm", Locale.US).format(Date())
                exportLauncher.launch("backup-$stamp.pussy")
            },
            onDismiss = { showExportDialog = false }
        )
    }

    importUri?.let { uri ->
        ImportPasswordDialog(
            busy = importBusy,
            onConfirm = { password ->
                importBusy = true
                scope.launch {
                    try {
                        val data = withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                ?: throw IOException("Can't open file")
                        }
                        val count = viewModel.restoreBackup(data, password)
                        Toast.makeText(context, "Restored $count accounts", Toast.LENGTH_LONG).show()
                        importUri = null
                    } catch (e: BackupManager.WrongPasswordException) {
                        Toast.makeText(context, "Incorrect backup password or corrupted file", Toast.LENGTH_LONG).show()
                    } catch (e: BackupManager.InvalidBackupException) {
                        Toast.makeText(context, "Invalid backup format", Toast.LENGTH_LONG).show()
                        importUri = null
                    } catch (e: Exception) {
                        Log.e("BackupImport", "Restore failed", e)
                        Toast.makeText(context, "Restore failed: ${e.message}", Toast.LENGTH_LONG).show()
                        importUri = null
                    } finally {
                        importBusy = false
                    }
                }
            },
            onDismiss = { if (!importBusy) importUri = null }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsGroup(items: List<@Composable (Shape) -> Unit>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items.forEachIndexed { index, item ->
            item(groupedSettingsShape(index, items.size))
        }
    }
}

private fun groupedSettingsShape(index: Int, total: Int): Shape = when {
    total <= 1 -> RoundedCornerShape(20.dp)
    index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == total - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    else -> RoundedCornerShape(6.dp)
}

@Composable
private fun SettingsCardRow(
    symbolName: String,
    title: String,
    subtitle: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MaterialSymbol(
                name = symbolName,
                contentDescription = null,
                modifier = Modifier.offset(y = (-2).dp),
                size = 22.dp,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                weight = 400
            )

            Spacer(Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> ChoiceSheet(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )

            Spacer(Modifier.height(4.dp))

            options.forEach { option ->
                val isSelected = option == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelect(option)
                            onDismiss()
                        }
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (isSelected) {
                        MaterialSymbol(
                            name = "check",
                            contentDescription = null,
                            size = 20.dp,
                            tint = MaterialTheme.colorScheme.primary,
                            weight = 500
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangePinDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change PIN", fontWeight = FontWeight.Medium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter a new 4-digit PIN.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DialogPinField(
                    value = newPin,
                    onValueChange = {
                        if (it.length <= 4 && it.all { c -> c.isDigit() }) {
                            newPin = it
                            error = null
                        }
                    },
                    label = "New PIN",
                    keyboardType = KeyboardType.NumberPassword
                )
                DialogPinField(
                    value = confirmPin,
                    onValueChange = {
                        if (it.length <= 4 && it.all { c -> c.isDigit() }) {
                            confirmPin = it
                            error = null
                        }
                    },
                    label = "Confirm PIN",
                    keyboardType = KeyboardType.NumberPassword
                )
                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newPin.length != 4) {
                        error = "PIN must be 4 digits"
                    } else if (newPin != confirmPin) {
                        error = "PINs didn't match"
                    } else {
                        onConfirm(newPin)
                    }
                },
                shape = CircleShape
            ) {
                Text("Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ExportPasswordDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }

    val tooShort = password.length < 8
    val mismatch = password != confirm

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Backup password", fontWeight = FontWeight.Medium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Choose a password to encrypt this backup. You'll need it to restore later.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DialogPinField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password (min. 8 chars)",
                    keyboardType = KeyboardType.Password
                )
                DialogPinField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = "Confirm password",
                    isError = confirm.isNotEmpty() && mismatch,
                    keyboardType = KeyboardType.Password
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(password) },
                enabled = !tooShort && !mismatch,
                shape = CircleShape
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ImportPasswordDialog(
    busy: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore backup", fontWeight = FontWeight.Medium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter the password used when this backup was created.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DialogPinField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Backup password",
                    enabled = !busy,
                    keyboardType = KeyboardType.Password
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(password) },
                enabled = password.isNotEmpty() && !busy,
                shape = CircleShape
            ) { Text("Restore") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
        }
    )
}

@Composable
private fun DialogPinField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    enabled: Boolean = true,
    isError: Boolean = false
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        isError = isError,
        shape = RoundedCornerShape(14.dp),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            errorIndicatorColor = Color.Transparent
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutAppSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val details = listOf(
        "Developer" to "@oi.dipan",
        "Version" to "1.0.01",
        "Target" to "Android",
        "Encryption" to "PBKDF2 · AES-256-GCM",
        "Storage" to "Offline"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_simple_logo),
                        contentDescription = "App icon",
                        modifier = Modifier.size(42.dp),
                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimaryContainer)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Enfiles",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(6.dp))

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = "v1.0.01",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                details.forEachIndexed { index, (label, value) ->
                    Surface(
                        shape = groupedSettingsShape(index, details.size),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
