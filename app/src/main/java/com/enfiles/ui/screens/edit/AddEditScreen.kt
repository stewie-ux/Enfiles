package com.enfiles.ui.screens.edit

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enfiles.data.model.Credential
import com.enfiles.data.model.CredentialCategories
import com.enfiles.data.model.CustomField
import com.enfiles.data.model.CustomFieldType
import com.enfiles.data.security.PasswordStrength
import com.enfiles.ui.components.ImageCropDialog
import com.enfiles.ui.components.MaterialSymbol
import com.enfiles.ui.components.PasswordGeneratorDialog
import com.enfiles.ui.viewmodel.VaultViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/** Keeps the custom fields alive across screen rotation. */
private val CustomFieldsSaver = listSaver<SnapshotStateList<CustomField>, ArrayList<Any>>(
    save = { list ->
        list.map { arrayListOf<Any>(it.id, it.label, it.value, it.isSensitive, it.type.name) }
    },
    restore = { saved ->
        saved.map {
            val typeName = it.getOrNull(4) as? String ?: CustomFieldType.TEXT.name
            val type = CustomFieldType.entries.firstOrNull { t -> t.name == typeName }
                ?: CustomFieldType.TEXT
            CustomField(
                id = it[0] as String,
                label = it[1] as String,
                value = it[2] as String,
                type = type,
                isSensitive = it[3] as Boolean
            )
        }.toMutableStateList()
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditScreen(
    credentialId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activity = LocalActivity.current as ComponentActivity
    val viewModel: VaultViewModel = viewModel(viewModelStoreOwner = activity)

    val existing = remember(credentialId) { credentialId?.let { viewModel.getById(it) } }

    val iconId = rememberSaveable { existing?.id ?: UUID.randomUUID().toString() }
    var pendingIconUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var uriToCrop by rememberSaveable { mutableStateOf<Uri?>(null) }
    var removeIcon by rememberSaveable { mutableStateOf(false) }
    var iconPreview by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(pendingIconUri, removeIcon) {
        val picked = pendingIconUri
        iconPreview = when {
            removeIcon -> null
            picked != null -> viewModel.iconStorage.preview(picked)
            else -> viewModel.iconStorage.load(iconId)
        }
    }

    val iconPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            uriToCrop = uri
        }
    }

    var serviceName by rememberSaveable { mutableStateOf(existing?.serviceName ?: "") }
    var username by rememberSaveable { mutableStateOf(existing?.username ?: "") }
    var email by rememberSaveable { mutableStateOf(existing?.email ?: "") }
    var password by rememberSaveable { mutableStateOf(existing?.password ?: "") }
    var websiteUrl by rememberSaveable { mutableStateOf(existing?.websiteUrl ?: "") }
    var notes by rememberSaveable { mutableStateOf(existing?.notes ?: "") }
    var isFavorite by rememberSaveable { mutableStateOf(existing?.isFavorite ?: false) }
    var selectedCategory by rememberSaveable { mutableStateOf(existing?.category ?: "Login") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var showGenerator by rememberSaveable { mutableStateOf(false) }

    val customFields = rememberSaveable(saver = CustomFieldsSaver) {
        (existing?.customFields ?: emptyList()).toMutableStateList()
    }

    val canSave = serviceName.isNotBlank()
    val passwordStrength = remember(password) { PasswordStrength.evaluate(password) }

    fun saveAndClose() {
        val base = existing ?: Credential(id = iconId, serviceName = "")
        viewModel.saveWithIcon(
            base.copy(
                serviceName = serviceName.trim(),
                username = username.trim(),
                email = email.trim(),
                password = password,
                websiteUrl = websiteUrl.trim(),
                notes = notes.trim(),
                isFavorite = isFavorite,
                category = selectedCategory,
                customFields = customFields.filter {
                    it.label.isNotBlank() || it.value.isNotBlank()
                }
            ),
            pendingIconUri,
            removeIcon
        )
        onBack()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existing == null) "New account" else "Edit account",
                        fontSize = 16.sp,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Medium
                        )
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        MaterialSymbol(
                            name = "close",
                            contentDescription = "close",
                            modifier = Modifier.offset(y = (-2).dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            weight = 400
                        )
                    }
                },
                actions = {
                    val starFill by animateFloatAsState(
                        targetValue = if (isFavorite) 1f else 0f,
                        animationSpec = tween(180),
                        label = "editStarFill"
                    )
                    IconButton(onClick = { isFavorite = !isFavorite }) {
                        MaterialSymbol(
                            name = "star",
                            contentDescription = "Toggle favorite",
                            modifier = Modifier.offset(y = (-2).dp),
                            tint = if (isFavorite) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fill = starFill
                        )
                    }
                    Button(
                        onClick = { saveAndClose() },
                        enabled = canSave,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = "Save",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Compact avatar picker
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.size(96.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable {
                                viewModel.skipNextAutoLock = true
                                iconPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val preview = iconPreview
                        if (preview != null) {
                            Image(
                                bitmap = preview,
                                contentDescription = "Account icon",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Text(
                                text = serviceName.trim().firstOrNull()?.uppercase() ?: "?",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        MaterialSymbol(
                            name = "image",
                            contentDescription = "Choose icon",
                            modifier = Modifier.offset(y = (-2).dp),
                            size = 18.dp,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            weight = 400
                        )
                    }
                }

                if (iconPreview != null) {
                    TextButton(
                        onClick = {
                            pendingIconUri = null
                            removeIcon = true
                        }
                    ) {
                        Text(
                            text = "Remove icon",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Category pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CredentialCategories.FOR_SELECTION.forEach { category ->
                    CategoryPill(
                        label = category,
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category }
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            // Clean Pixel tonal input fields
            MinimalTextField(
                value = serviceName,
                onValueChange = { serviceName = it },
                label = "Service or app *",
                placeholder = "Google, GitHub, Netflix"
            )

            MinimalTextField(
                value = username,
                onValueChange = { username = it },
                label = "Username"
            )

            MinimalTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                keyboardType = KeyboardType.Email
            )

            // Password field + subtle strength indicator
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MinimalTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Password",
                    keyboardType = KeyboardType.Password,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                MaterialSymbol(
                                    name = if (passwordVisible) "visibility_off" else "visibility",
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    modifier = Modifier.offset(y = (-2).dp),
                                    size = 20.dp,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    weight = 400
                                )
                            }
                            IconButton(onClick = { showGenerator = true }) {
                                MaterialSymbol(
                                    name = "password",
                                    contentDescription = "Generate password",
                                    modifier = Modifier.offset(y = (-2).dp),
                                    size = 20.dp,
                                    tint = MaterialTheme.colorScheme.primary,
                                    weight = 400
                                )
                            }
                        }
                    }
                )

                if (password.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(passwordStrength.level.color)
                        )
                        Text(
                            text = passwordStrength.level.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (showGenerator) {
                PasswordGeneratorDialog(
                    onUse = { generated ->
                        password = generated
                        passwordVisible = true
                        showGenerator = false
                    },
                    onDismiss = { showGenerator = false }
                )
            }

            MinimalTextField(
                value = websiteUrl,
                onValueChange = { websiteUrl = it },
                label = "Website",
                placeholder = "https://example.com",
                keyboardType = KeyboardType.Uri
            )

            MinimalTextField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes",
                singleLine = false,
                minLines = 3
            )

            // Custom Fields
            var showAddFieldMenu by remember { mutableStateOf(false) }
            var datePickerTargetIndex by remember { mutableStateOf<Int?>(null) }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, start = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Custom fields",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box {
                    TextButton(onClick = { showAddFieldMenu = true }) {
                        MaterialSymbol(
                            name = "add",
                            contentDescription = null,
                            modifier = Modifier.offset(y = (-2).dp),
                            size = 18.dp,
                            weight = 500
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Add field")
                    }

                    DropdownMenu(
                        expanded = showAddFieldMenu,
                        onDismissRequest = { showAddFieldMenu = false },
                        shape = MaterialTheme.shapes.medium
                    ) {
                        CustomFieldType.entries.forEach { fieldType ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    MaterialSymbol(
                                        name = symbolForFieldType(fieldType),
                                        contentDescription = null,
                                        size = 19.dp,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        weight = 400
                                    )
                                },
                                text = { Text(fieldType.label) },
                                onClick = {
                                    customFields.add(
                                        CustomField(
                                            label = "",
                                            value = "",
                                            type = fieldType,
                                            isSensitive = fieldType == CustomFieldType.HIDDEN
                                        )
                                    )
                                    showAddFieldMenu = false
                                }
                            )
                        }
                    }
                }
            }

            customFields.forEachIndexed { index, field ->
                var valueVisible by remember(field.id) { mutableStateOf(false) }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 6.dp, top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MaterialSymbol(
                                name = symbolForFieldType(field.type),
                                contentDescription = null,
                                size = 16.dp,
                                tint = MaterialTheme.colorScheme.primary,
                                weight = 400
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = field.type.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    customFields[index] = field.copy(isSensitive = !field.isSensitive)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                MaterialSymbol(
                                    name = if (field.isSensitive) "lock" else "lock_open",
                                    contentDescription = if (field.isSensitive) "Masked" else "Not masked",
                                    size = 18.dp,
                                    fill = if (field.isSensitive) 1f else 0f,
                                    tint = if (field.isSensitive) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    }
                                )
                            }
                            IconButton(
                                onClick = { customFields.removeAt(index) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                MaterialSymbol(
                                    name = "close",
                                    contentDescription = "Remove field",
                                    size = 18.dp,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        TextField(
                            value = field.label,
                            onValueChange = { customFields[index] = field.copy(label = it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(labelPlaceholderFor(field.type)) },
                            singleLine = true,
                            colors = transparentTextFieldColors()
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )

                        TextField(
                            value = field.value,
                            onValueChange = { customFields[index] = field.copy(value = it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(valueLabelFor(field.type)) },
                            singleLine = field.type != CustomFieldType.TEXT,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = keyboardTypeFor(field.type)
                            ),
                            visualTransformation = if (field.isSensitive && !valueVisible) {
                                PasswordVisualTransformation()
                            } else {
                                VisualTransformation.None
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (field.type == CustomFieldType.DATE) {
                                        IconButton(onClick = { datePickerTargetIndex = index }) {
                                            MaterialSymbol(
                                                name = "calendar_month",
                                                contentDescription = "Pick date",
                                                size = 20.dp,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    if (field.isSensitive) {
                                        IconButton(onClick = { valueVisible = !valueVisible }) {
                                            MaterialSymbol(
                                                name = if (valueVisible) "visibility_off" else "visibility",
                                                contentDescription = if (valueVisible) "Hide" else "Show",
                                                size = 20.dp,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            },
                            colors = transparentTextFieldColors()
                        )
                    }
                }
            }

            datePickerTargetIndex?.let { targetIdx ->
                if (targetIdx in customFields.indices) {
                    val datePickerState = rememberDatePickerState()
                    DatePickerDialog(
                        onDismissRequest = { datePickerTargetIndex = null },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    datePickerState.selectedDateMillis?.let { millis ->
                                        val formatter = SimpleDateFormat("yyyy MMM dd", Locale.getDefault()).apply {
                                            timeZone = TimeZone.getTimeZone("UTC")
                                        }
                                        val formatted = formatter.format(Date(millis))
                                        customFields[targetIdx] = customFields[targetIdx].copy(value = formatted)
                                    }
                                    datePickerTargetIndex = null
                                }
                            ) {
                                Text("Select")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { datePickerTargetIndex = null }) {
                                Text("Cancel")
                            }
                        }
                    ) {
                        DatePicker(state = datePickerState)
                    }
                }
            }
        }
    }

    uriToCrop?.let { sourceUri ->
        ImageCropDialog(
            imageUri = sourceUri,
            onCropped = { croppedUri ->
                pendingIconUri = croppedUri
                removeIcon = false
                uriToCrop = null
            },
            onDismiss = { uriToCrop = null }
        )
    }
}

@Composable
private fun CategoryPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            Color.Transparent
        },
        animationSpec = tween(150),
        label = "EditCategoryBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(150),
        label = "EditCategoryText"
    )

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun MinimalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        placeholder = if (placeholder != null) {
            { Text(placeholder) }
        } else null,
        singleLine = singleLine,
        minLines = minLines,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent
        )
    )
}

@Composable
private fun transparentTextFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent
)

private fun symbolForFieldType(type: CustomFieldType): String = when (type) {
    CustomFieldType.TEXT -> "text_fields"
    CustomFieldType.HIDDEN -> "password"
    CustomFieldType.PHONE -> "call"
    CustomFieldType.EMAIL -> "mail"
    CustomFieldType.DATE -> "calendar_month"
    CustomFieldType.URL -> "link"
    CustomFieldType.NUMBER -> "tag"
}

private fun keyboardTypeFor(type: CustomFieldType): KeyboardType = when (type) {
    CustomFieldType.TEXT -> KeyboardType.Text
    CustomFieldType.HIDDEN -> KeyboardType.Password
    CustomFieldType.PHONE -> KeyboardType.Phone
    CustomFieldType.EMAIL -> KeyboardType.Email
    CustomFieldType.DATE -> KeyboardType.Text
    CustomFieldType.URL -> KeyboardType.Uri
    CustomFieldType.NUMBER -> KeyboardType.Number
}

private fun labelPlaceholderFor(type: CustomFieldType): String = when (type) {
    CustomFieldType.TEXT -> "Label (e.g. Security answer)"
    CustomFieldType.HIDDEN -> "Label (e.g. Recovery key, PIN)"
    CustomFieldType.PHONE -> "Label (e.g. Recovery phone)"
    CustomFieldType.EMAIL -> "Label (e.g. Backup email)"
    CustomFieldType.DATE -> "Label (e.g. Expiry date)"
    CustomFieldType.URL -> "Label (e.g. Support portal)"
    CustomFieldType.NUMBER -> "Label (e.g. Account number)"
}

private fun valueLabelFor(type: CustomFieldType): String = when (type) {
    CustomFieldType.TEXT -> "Value"
    CustomFieldType.HIDDEN -> "Secret value"
    CustomFieldType.PHONE -> "Phone number"
    CustomFieldType.EMAIL -> "Email address"
    CustomFieldType.DATE -> "Date (tap calendar or type)"
    CustomFieldType.URL -> "URL"
    CustomFieldType.NUMBER -> "Number"
}
