package core.extensions.model

/**
 * Production domain model representing an installed extension surfaced to the repository and UI layers.
 */
data class InstalledExtensionInfo(
    val id: String,
    val name: String,
    val version: String,
    val lang: String,
    val isInstalled: Boolean,
    val hasUpdate: Boolean,
    val iconUrl: String? = null
)
