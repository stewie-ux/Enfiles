package com.enfiles.ui.screens.home

import android.content.ClipData
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.enfiles.data.model.Credential
import com.enfiles.data.model.CredentialCategories
import com.enfiles.ui.components.AccountAvatar
import com.enfiles.ui.components.MaterialSymbol
import com.enfiles.ui.viewmodel.VaultViewModel
import kotlinx.coroutines.launch

enum class VaultSortOption(val label: String) {
    NAME_ASC("Name (A–Z)"),
    NAME_DESC("Name (Z–A)"),
    RECENTLY_UPDATED("Recently updated"),
    RECENTLY_ADDED("Recently added")
}

@Composable
fun HomeScreen(
    onSearchClick: () -> Unit,
    onAddClick: () -> Unit,
    onCredentialClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activity = LocalActivity.current as ComponentActivity
    val viewModel: VaultViewModel = viewModel(viewModelStoreOwner = activity)
    val credentials by viewModel.credentials.collectAsState()

    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var sortOption by rememberSaveable { mutableStateOf(VaultSortOption.NAME_ASC) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    fun copyPassword(credential: Credential) {
        if (credential.password.isBlank()) {
            Toast.makeText(context, "No password saved for ${credential.serviceName}", Toast.LENGTH_SHORT).show()
            return
        }
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            val clip = ClipData.newPlainText("Password", credential.password)
            clip.description.extras = PersistableBundle().apply {
                putBoolean("android.content.extra.IS_SENSITIVE", true)
            }
            clipboard.setClipEntry(ClipEntry(clip))
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                Toast.makeText(context, "Password copied", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val filteredCredentials = remember(credentials, selectedCategory, sortOption) {
        val filtered = when (selectedCategory) {
            "All" -> credentials
            "Favorites" -> credentials.filter { it.isFavorite }
            else -> credentials.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
        when (sortOption) {
            VaultSortOption.NAME_ASC -> filtered.sortedBy { it.serviceName.lowercase() }
            VaultSortOption.NAME_DESC -> filtered.sortedByDescending { it.serviceName.lowercase() }
            VaultSortOption.RECENTLY_UPDATED -> filtered.sortedByDescending { it.updatedAt }
            VaultSortOption.RECENTLY_ADDED -> filtered.sortedByDescending { it.createdAt }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Full-width Pixel-style fake search bar
            Surface(
                onClick = onSearchClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(52.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MaterialSymbol(
                        name = "search",
                        contentDescription = null,
                        modifier = Modifier.offset(y = (-2).dp),
                        size = 22.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        weight = 400
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Search",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Compact filter & sort row (Pixel Contacts style)
            if (credentials.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Category filter dropdown
                    Box {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showCategoryMenu = true }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MaterialSymbol(
                                name = "label",
                                contentDescription = null,
                                modifier = Modifier.offset(y = (-2).dp),
                                size = 18.dp,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                weight = 400
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (selectedCategory == "All") "All accounts" else selectedCategory,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(2.dp))
                            MaterialSymbol(
                                name = "arrow_drop_down",
                                contentDescription = "Filter category",
                                modifier = Modifier.offset(y = (-2).dp),
                                size = 20.dp,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                weight = 400
                            )
                        }

                        DropdownMenu(
                            expanded = showCategoryMenu,
                            onDismissRequest = { showCategoryMenu = false },
                            shape = MaterialTheme.shapes.medium
                        ) {
                            CredentialCategories.ALL.forEach { category ->
                                val isCurrent = category == selectedCategory
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (category == "All") "All accounts" else category,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isCurrent) FontWeight.Medium else FontWeight.Normal,
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    },
                                    trailingIcon = if (isCurrent) {
                                        {
                                            MaterialSymbol(
                                                name = "check",
                                                contentDescription = null,
                                                modifier = Modifier.offset(y = (-2).dp),
                                                size = 18.dp,
                                                tint = MaterialTheme.colorScheme.primary,
                                                weight = 500
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedCategory = category
                                        showCategoryMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Sort dropdown
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            MaterialSymbol(
                                name = "filter_list",
                                contentDescription = "Sort",
                                modifier = Modifier.offset(y = (-2).dp),
                                size = 22.dp,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                weight = 400
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            shape = MaterialTheme.shapes.medium
                        ) {
                            VaultSortOption.entries.forEach { option ->
                                val isCurrent = option == sortOption
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isCurrent) FontWeight.Medium else FontWeight.Normal,
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    },
                                    trailingIcon = if (isCurrent) {
                                        {
                                            MaterialSymbol(
                                                name = "check",
                                                contentDescription = null,
                                                modifier = Modifier.offset(y = (-2).dp),
                                                size = 18.dp,
                                                tint = MaterialTheme.colorScheme.primary,
                                                weight = 500
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        sortOption = option
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    credentials.isEmpty() -> {
                        EmptyVaultState(
                            onAddClick = onAddClick,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    filteredCredentials.isEmpty() -> {
                        EmptyFilterState(
                            category = selectedCategory,
                            onClearFilter = { selectedCategory = "All" },
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 2.dp,
                                bottom = 152.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            itemsIndexed(
                                items = filteredCredentials,
                                key = { _, item -> item.id }
                            ) { index, credential ->
                                CredentialCardRow(
                                    credential = credential,
                                    shape = groupedItemShape(index, filteredCredentials.size),
                                    onClick = { onCredentialClick(credential.id) },
                                    onCopyPassword = { copyPassword(credential) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Stacked FABs: Lock (secondary) + Add (primary)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SmallFloatingActionButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.lock()
                },
                shape = RoundedCornerShape(14.dp),
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 2.dp,
                    pressedElevation = 4.dp
                )
            ) {
                MaterialSymbol(
                    name = "lock",
                    contentDescription = "Lock vault",
                    modifier = Modifier.offset(y = (-2).dp),
                    size = 20.dp,
                    weight = 400
                )
            }

            FloatingActionButton(
                onClick = onAddClick,
                shape = RoundedCornerShape(16.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 2.dp,
                    pressedElevation = 4.dp
                )
            ) {
                MaterialSymbol(
                    name = "add",
                    contentDescription = "Add account",
                    modifier = Modifier.offset(y = (-2).dp),
                    weight = 500
                )
            }
        }
    }
}

private fun groupedItemShape(index: Int, total: Int): Shape = when {
    total <= 1 -> RoundedCornerShape(20.dp)
    index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == total - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    else -> RoundedCornerShape(6.dp)
}

@Composable
private fun CredentialCardRow(
    credential: Credential,
    shape: Shape,
    onClick: () -> Unit,
    onCopyPassword: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subtitle = remember(credential.username, credential.email) {
        credential.username.ifBlank { credential.email }.trim()
    }

    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccountAvatar(
                credentialId = credential.id,
                serviceName = credential.serviceName,
                version = credential.updatedAt,
                size = 42.dp
            )

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = credential.serviceName,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (credential.isFavorite) {
                        Spacer(Modifier.width(6.dp))
                        MaterialSymbol(
                            name = "star",
                            contentDescription = "Favorite",
                            modifier = Modifier.offset(y = (-2).dp),
                            size = 15.dp,
                            tint = MaterialTheme.colorScheme.primary,
                            fill = 1f
                        )
                    }
                }

                if (subtitle.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (credential.password.isNotBlank()) {
                IconButton(onClick = onCopyPassword) {
                    MaterialSymbol(
                        name = "content_copy",
                        contentDescription = "Copy password",
                        modifier = Modifier.offset(y = (-2).dp),
                        size = 20.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        weight = 350
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultState(
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "No accounts yet",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Your saved logins will appear here.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        FilledTonalButton(
            onClick = onAddClick,
            shape = CircleShape
        ) {
            MaterialSymbol(
                name = "add",
                contentDescription = null,
                modifier = Modifier.offset(y = (-2).dp),
                size = 18.dp,
                weight = 500
            )
            Spacer(Modifier.width(6.dp))
            Text("Add account")
        }
    }
}

@Composable
private fun EmptyFilterState(
    category: String,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "No $category accounts",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(onClick = onClearFilter) {
            Text("Show all")
        }
    }
}
