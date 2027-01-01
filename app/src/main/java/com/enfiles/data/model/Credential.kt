package com.enfiles.data.model

import java.util.UUID

enum class CustomFieldType(val label: String) {
    TEXT("Text"),
    HIDDEN("Secret"),
    PHONE("Phone"),
    EMAIL("Email"),
    DATE("Date"),
    URL("Website"),
    NUMBER("Number")
}

/**
 * A user-defined extra field, e.g. "Recovery code", "Phone", or "Expiry date".
 */
data class CustomField(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val value: String,
    val type: CustomFieldType = CustomFieldType.TEXT,
    val isSensitive: Boolean = type == CustomFieldType.HIDDEN
)

/**
 * One saved account. Several credentials can share the same serviceName
 * (e.g. three different Gmail accounts), because each has its own id.
 * Only serviceName is required; everything else is optional.
 */
data class Credential(
    val id: String = UUID.randomUUID().toString(),
    val serviceName: String,
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val websiteUrl: String = "",
    val notes: String = "",
    val customFields: List<CustomField> = emptyList(),
    val isFavorite: Boolean = false,
    val category: String = "Login",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object CredentialCategories {
    val ALL = listOf("All", "Favorites", "Login", "Finance", "Social", "Work", "Personal")
    val FOR_SELECTION = listOf("Login", "Finance", "Social", "Work", "Personal", "Other")
}
