package core.extensions

import core.extensions.js.ExtensionCatalogItem
import core.extensions.js.ExtensionType
import core.extensions.model.ExtensionEcosystem
import core.extensions.model.LNReaderCatalogItem
import core.extensions.model.MangayomiCatalogItem
import core.extensions.model.PaperbackVersioningManifest
import kotlinx.serialization.json.*

/**
 * Polymorphic parser capable of auto-detecting and indexing extension repositories from:
 * 1. Mangayomi (index.json, novel_index.json)
 * 2. LNReader (plugins.min.json)
 * 3. Paperback (versioning.json)
 * 4. Dokuha Native Catalogs (index.min.json, index.json)
 */
class ExtensionCatalogParser(
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
) {

    fun parseCatalog(rawBody: String, repoBaseUrl: String): List<ExtensionCatalogItem> {
        val root = try {
            json.parseToJsonElement(rawBody)
        } catch (_: Exception) {
            return emptyList()
        }

        // Branch 1: Paperback returns root JsonObject containing "sources" array
        if (root is JsonObject && root.containsKey("sources")) {
            return try {
                val manifest = json.decodeFromJsonElement<PaperbackVersioningManifest>(root)
                manifest.sources.map { src ->
                    val base = src.websiteBaseURL ?: src.website ?: ""
                    val scriptUrl = "${repoBaseUrl.trimEnd('/')}/${src.id}/index.js"
                    val repoScopedBase = "${repoBaseUrl.trimEnd('/')}/${src.id}"
                    val iconUrl = resolveExtensionIconUrl(
                        rawIconUrl = src.icon,
                        baseUrl = base,
                        repoBaseUrl = repoScopedBase
                    )
                    ExtensionCatalogItem(
                        id = src.id,
                        name = src.name,
                        baseUrl = base,
                        pkg = scriptUrl,
                        iconUrl = iconUrl,
                        version = src.version,
                        lang = src.language,
                        type = ExtensionType.COMIC,
                        isNsfw = src.contentRating.equals("ADULT", ignoreCase = true),
                        ecosystem = ExtensionEcosystem.PAPERBACK,
                        repoBaseUrl = repoBaseUrl,
                        sha256 = src.sha256
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        // Branch 2: Array-based catalogs (Mangayomi, LNReader, or native Dokuha)
        if (root is JsonArray && root.isNotEmpty()) {
            val first = root.firstOrNull() as? JsonObject ?: return emptyList()

            // LNReader contains "site" and "url"
            if (first.containsKey("site") && first.containsKey("url")) {
                return try {
                    val items = json.decodeFromJsonElement<List<LNReaderCatalogItem>>(root)
                    items.map { item ->
                        ExtensionCatalogItem(
                            id = item.id,
                            name = item.name,
                            baseUrl = item.site,
                            pkg = item.url,
                            iconUrl = resolveExtensionIconUrl(
                                rawIconUrl = item.iconUrl,
                                baseUrl = item.site,
                                repoBaseUrl = repoBaseUrl
                            ),
                            version = item.version,
                            lang = item.lang,
                            type = ExtensionType.NOVEL,
                            isNsfw = false,
                            ecosystem = ExtensionEcosystem.LNREADER,
                            repoBaseUrl = repoBaseUrl,
                            sha256 = item.sha256
                        )
                    }
                } catch (_: Exception) {
                    emptyList()
                }
            }

            // Mangayomi contains "sourceCodeLanguage" or "sourceCodeUrl"
            if (first.containsKey("sourceCodeLanguage") || first.containsKey("sourceCodeUrl")) {
                return try {
                    val items = json.decodeFromJsonElement<List<MangayomiCatalogItem>>(root)
                    items.filter { it.sourceCodeLanguage == 1 && it.itemType != 1 } // JS only, skip Anime (1)
                        .map { item ->
                            val isNovel = item.itemType == 2
                            ExtensionCatalogItem(
                                id = item.id.toString(),
                                name = item.name,
                                baseUrl = item.baseUrl,
                                pkg = item.sourceCodeUrl,
                                iconUrl = resolveExtensionIconUrl(
                                    rawIconUrl = item.iconUrl,
                                    baseUrl = item.baseUrl,
                                    repoBaseUrl = repoBaseUrl
                                ),
                                version = item.version,
                                lang = item.lang,
                                type = if (isNovel) ExtensionType.NOVEL else ExtensionType.COMIC,
                                isNsfw = item.isNsfw,
                                ecosystem = ExtensionEcosystem.MANGAYOMI,
                                repoBaseUrl = repoBaseUrl,
                                sha256 = item.sha256
                            )
                        }
                } catch (_: Exception) {
                    emptyList()
                }
            }

            // Native Dokuha catalog items (containing "pkg")
            if (first.containsKey("pkg")) {
                return try {
                    json.decodeFromJsonElement<List<ExtensionCatalogItem>>(root)
                        .map {
                            it.copy(
                                repoBaseUrl = repoBaseUrl,
                                iconUrl = resolveExtensionIconUrl(
                                    rawIconUrl = it.iconUrl,
                                    baseUrl = it.baseUrl,
                                    repoBaseUrl = repoBaseUrl
                                )
                            )
                        }
                } catch (_: Exception) {
                    emptyList()
                }
            }
        }

        return emptyList()
    }
}

/**
 * Normalizes an extension icon URL across Paperback, LNReader, Mangayomi, and native catalogs.
 * Allows only http/https schemes, resolves protocol-relative and relative paths, and falls back
 * to `https://<host>/favicon.ico` derived from [baseUrl] when [rawIconUrl] is missing.
 */
fun resolveExtensionIconUrl(
    rawIconUrl: String?,
    baseUrl: String?,
    repoBaseUrl: String?
): String? {
    val trimmed = rawIconUrl?.trim().orEmpty()
    val resolved = when {
        trimmed.isEmpty() -> null
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
        trimmed.startsWith("//") -> "https:$trimmed"
        trimmed.contains("://") || trimmed.contains(':') -> {
            // Reject unsafe/non-HTTP schemes (e.g., javascript:, data:, file:).
            null
        }
        else -> {
            val anchor = repoBaseUrl?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) }
                ?: baseUrl?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) }
            if (anchor == null) {
                null
            } else if (trimmed.startsWith("/")) {
                val origin = extractOrigin(anchor)
                origin?.let { "$it$trimmed" }
            } else {
                "${anchor.trimEnd('/')}/${trimmed.trimStart('/')}"
            }
        }
    }
    if (resolved != null) return resolved
    return extractOrigin(baseUrl)?.let { "$it/favicon.ico" }
}

private fun extractOrigin(rawUrl: String?): String? {
    val trimmed = rawUrl?.trim().orEmpty()
    val schemeEnd = trimmed.indexOf("://")
    val scheme = if (schemeEnd > 0) trimmed.substring(0, schemeEnd).lowercase() else ""
    val host = if (scheme == "http" || scheme == "https") {
        trimmed.substring(schemeEnd + 3)
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .trim()
    } else {
        ""
    }
    return if (host.isNotBlank() && host.none { it.isWhitespace() || it == '@' }) {
        "$scheme://$host"
    } else {
        null
    }
}
