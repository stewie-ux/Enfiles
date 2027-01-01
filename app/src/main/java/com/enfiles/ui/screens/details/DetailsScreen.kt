package com.enfiles.ui.screens.details

import android.content.ClipData
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enfiles.data.model.CustomField
import com.enfiles.data.model.CustomFieldType
import com.enfiles.data.security.PasswordStrength
import com.enfiles.ui.components.AccountAvatar
import com.enfiles.ui.components.MaterialSymbol
import com.enfiles.ui.viewmodel.VaultViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun DetailsScreen(
    credentialId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activity = LocalActivity.current as ComponentActivity
    val viewModel: VaultViewModel = viewModel(viewModelStoreOwner = activity)
    val credentials by viewModel.credentials.collectAsState()
    val credential = credentials.firstOrNull { it.id == credentialId }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val haptic = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    fun copyToClipboard(label: String, text: String, sensitive: Boolean) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            val clip = ClipData.newPlainText(label, text)
            if (sensitive) {
                clip.description.extras = PersistableBundle().apply {
                    putBoolean("android.content.extra.IS_SENSITIVE", true)
                }
            }
            clipboard.setClipEntry(ClipEntry(clip))
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun openWebsite(url: String) {
        val fixed = if (url.contains("://")) url else "https://$url"
        try {
            uriHandler.openUri(fixed)
        } catch (_: Exception) {
            Toast.makeText(context, "Cannot open website: $url", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        MaterialSymbol(
                            name = "arrow_back",
                            contentDescription = "Back",
                            modifier = Modifier.offset(y = (-2).dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            weight = 400
                        )
                    }
                },
                actions = {
                    if (credential != null) {
                        val starFill by animateFloatAsState(
                            targetValue = if (credential.isFavorite) 1f else 0f,
                            animationSpec = tween(180),
                            label = "favStarFill"
                        )
                        IconButton(onClick = { viewModel.toggleFavorite(credential) }) {
                            MaterialSymbol(
                                name = "star",
                                contentDescription = "Favorite",
                                modifier = Modifier.offset(y = (-2).dp),
                                tint = if (credential.isFavorite) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fill = starFill
                            )
                        }
                    }
                    IconButton(onClick = { onEdit(credentialId) }) {
                        MaterialSymbol(
                            name = "edit",
                            contentDescription = "edit",
                            modifier = Modifier.offset(y = (-2).dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            weight = 400
                        )
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        MaterialSymbol(
                            name = "delete",
                            contentDescription = "Delete",
                            modifier = Modifier.offset(y = (-2).dp),
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            weight = 400
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (credential == null) {
            Box(Modifier.padding(innerPadding).fillMaxSize())
            return@Scaffold
        }

        val strength = remember(credential.password) {
            PasswordStrength.evaluate(credential.password)
        }

        // Build ordered list of card blocks so grouped corner radii stay seamless
        val detailCards = buildList<@Composable (Shape) -> Unit> {
            if (credential.username.isNotBlank()) {
                add { shape ->
                    DetailCardRow(
                        label = "Username",
                        value = credential.username,
                        shape = shape,
                        onLongClick = { copyToClipboard("Username", credential.username, false) }
                    )
                }
            }
            if (credential.email.isNotBlank()) {
                add { shape ->
                    DetailCardRow(
                        label = "Email",
                        value = credential.email,
                        shape = shape,
                        onLongClick = { copyToClipboard("Email", credential.email, false) }
                    )
                }
            }
            if (credential.password.isNotBlank()) {
                add { shape ->
                    PasswordCardRow(
                        password = credential.password,
                        strengthLabel = strength.level.label,
                        strengthColor = strength.level.color,
                        shape = shape,
                        onLongClick = { copyToClipboard("Password", credential.password, true) }
                    )
                }
            }
            if (credential.websiteUrl.isNotBlank()) {
                add { shape ->
                    DetailCardRow(
                        label = "Website",
                        value = credential.websiteUrl,
                        shape = shape,
                        onClick = { openWebsite(credential.websiteUrl) },
                        onLongClick = { copyToClipboard("Website", credential.websiteUrl, false) },
                        trailingSymbol = "open_in_new"
                    )
                }
            }
            credential.customFields.forEach { field ->
                add { shape ->
                    CustomFieldCardRow(
                        field = field,
                        shape = shape,
                        onCopy = {
                            copyToClipboard(
                                field.label.ifBlank { field.type.label },
                                field.value,
                                field.isSensitive
                            )
                        },
                        onOpenWebsite = if (field.type == CustomFieldType.URL && field.value.isNotBlank()) {
                            { openWebsite(field.value) }
                        } else null,
                        onCallPhone = if (field.type == CustomFieldType.PHONE && field.value.isNotBlank()) {
                            {
                                try {
                                    uriHandler.openUri("tel:${field.value.trim()}")
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Cannot open dialer", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else null,
                        onSendEmail = if (field.type == CustomFieldType.EMAIL && field.value.isNotBlank()) {
                            {
                                try {
                                    uriHandler.openUri("mailto:${field.value.trim()}")
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Cannot open email app", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else null
                    )
                }
            }
            if (credential.notes.isNotBlank()) {
                add { shape ->
                    DetailCardRow(
                        label = "Notes",
                        value = credential.notes,
                        shape = shape,
                        onLongClick = { copyToClipboard("Notes", credential.notes, false) }
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal Pixel header
            Spacer(Modifier.height(4.dp))
            AccountAvatar(
                credentialId = credential.id,
                serviceName = credential.serviceName,
                version = credential.updatedAt,
                size = 76.dp
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = credential.serviceName,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            if (credential.category.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = credential.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                detailCards.forEachIndexed { index, card ->
                    card(groupedDetailShape(index, detailCards.size))
                }
            }

            Spacer(Modifier.height(24.dp))

            val dateStr = remember(credential.updatedAt) {
                SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                    .format(Date(credential.updatedAt))
            }
            Text(
                text = "Updated $dateStr",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete account?") },
            text = {
                Text("\"${credential?.serviceName ?: ""}\" will be permanently deleted from your vault.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.delete(credentialId)
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete", fontWeight = FontWeight.Medium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

private fun groupedDetailShape(index: Int, total: Int): Shape = when {
    total <= 1 -> RoundedCornerShape(20.dp)
    index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == total - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    else -> RoundedCornerShape(6.dp)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PasswordCardRow(
    password: String,
    strengthLabel: String,
    strengthColor: Color,
    shape: Shape,
    onLongClick: () -> Unit
) {
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = { passwordVisible = !passwordVisible },
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Password",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(strengthColor)
                        )
                        Text(
                            text = strengthLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = if (passwordVisible) password else "••••••••••••",
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = if (passwordVisible) FontFamily.Monospace else MaterialTheme.typography.bodyLarge.fontFamily,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                MaterialSymbol(
                    name = if (passwordVisible) "visibility_off" else "visibility",
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                    modifier = Modifier.offset(y = (-2).dp),
                    size = 20.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    weight = 400
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DetailCardRow(
    label: String,
    value: String,
    shape: Shape,
    onLongClick: () -> Unit,
    onClick: () -> Unit = {},
    trailingSymbol: String? = null
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (trailingSymbol != null) {
                Spacer(Modifier.width(12.dp))
                MaterialSymbol(
                    name = trailingSymbol,
                    contentDescription = label,
                    modifier = Modifier.offset(y = (-2).dp),
                    size = 20.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    weight = 400
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CustomFieldCardRow(
    field: CustomField,
    shape: Shape,
    onCopy: () -> Unit,
    onOpenWebsite: (() -> Unit)? = null,
    onCallPhone: (() -> Unit)? = null,
    onSendEmail: (() -> Unit)? = null
) {
    var visible by rememberSaveable(field.id) { mutableStateOf(!field.isSensitive) }
    val displayLabel = field.label.ifBlank { field.type.label }
    val primaryAction = onCallPhone ?: onSendEmail ?: onOpenWebsite
    val trailingSymbol = when {
        field.isSensitive -> if (visible) "visibility_off" else "visibility"
        onCallPhone != null -> "call"
        onSendEmail != null -> "mail"
        onOpenWebsite != null -> "open_in_new"
        else -> null
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = {
                    when {
                        field.isSensitive -> visible = !visible
                        primaryAction != null -> primaryAction()
                    }
                },
                onLongClick = onCopy
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = displayLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (field.isSensitive && !visible) "••••••••••••" else field.value,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (trailingSymbol != null) {
                Spacer(Modifier.width(12.dp))
                MaterialSymbol(
                    name = trailingSymbol,
                    contentDescription = displayLabel,
                    modifier = Modifier.offset(y = (-2).dp),
                    size = 20.dp,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    weight = 400
                )
            }
        }
    }
}
