package core.extensions

import core.extensions.js.*
import core.extensions.lnreader.LNReaderManifest
import core.extensions.lnreader.LNReaderSourceAdapter
import core.extensions.mangayomi.MangayomiManifest
import core.extensions.mangayomi.MangayomiSourceAdapter
import core.extensions.model.ExtensionEcosystem
import core.extensions.model.InstalledExtensionInfo
import core.extensions.paperback.PaperbackManifest
import core.extensions.paperback.PaperbackSourceAdapter
import core.logging.AppLogger
import core.source.ContentSource
import core.storage.KeyValueStorage
import data.mock.PanelRepository
import data.settings.SettingsRepository
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.contentLength
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Manages the lifecycle of extensions across all supported ecosystems (Mangayomi, LNReader,
 * Paperback, and Dokuha native): indexing repositories, downloading scripts, validating SHA-256
 * checksums, persisting bundles, pooled sandbox activation, and registering dynamic sources into PanelRepository.
 */
class ExtensionManager(
    private val storage: KeyValueStorage,
    private val panelRepository: PanelRepository? = null,
    private val httpClient: HttpClient? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val antiBotResolver: AntiBotResolver? = null,
    private val enginePool: JsEnginePool = JsEnginePool(),
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
    private val autoSeedDefaults: Boolean = false,
    private val deferInit: Boolean = false
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val catalogParser = ExtensionCatalogParser(json)
    private val bridge = JsBridge(httpClient = httpClient, antiBotResolver = antiBotResolver)

    private val _installedExtensions = MutableStateFlow<List<JsExtensionManifest>>(emptyList())
    val installedExtensions: StateFlow<List<JsExtensionManifest>> = _installedExtensions.asStateFlow()

    private val _availableExtensions = MutableStateFlow<List<ExtensionCatalogItem>>(emptyList())
    val availableExtensions: StateFlow<List<ExtensionCatalogItem>> = _availableExtensions.asStateFlow()
    private val installGenerations = MutableStateFlow<Map<String, Long>>(emptyMap())

    /**
     * Maps installed extensions against [available] catalog items into domain [InstalledExtensionInfo]
     * models using semantic version comparison.
     */
    fun installedExtensionInfosFlow(
        available: Flow<List<ExtensionCatalogItem>> = availableExtensions
    ): Flow<List<InstalledExtensionInfo>> =
        combine(installedExtensions, available) { installedList, availableList ->
            installedList.map { inst ->
                val catalogMatch = availableList.firstOrNull { it.id == inst.id }
                val hasUpdate = catalogMatch != null && isNewerVersion(catalogMatch.version, inst.version)
                InstalledExtensionInfo(
                    id = inst.id,
                    name = inst.name,
                    version = inst.version,
                    lang = inst.lang,
                    isInstalled = true,
                    hasUpdate = hasUpdate,
                    iconUrl = inst.iconUrl
                )
            }
        }

    val installedExtensionInfos: Flow<List<InstalledExtensionInfo>> = installedExtensionInfosFlow()

    /**
     * Maps the deduplication key ("name::lang") to all catalog variants available for that
     * extension across all configured repositories. Only populated when more than one repo
     * provides the same extension, so the UI can offer a repo-picker instead of silently
     * choosing the highest-version winner.
     */
    private val _extensionVariants = MutableStateFlow<Map<String, List<ExtensionCatalogItem>>>(emptyMap())
    val extensionVariants: StateFlow<Map<String, List<ExtensionCatalogItem>>> = _extensionVariants.asStateFlow()

    private val _repoUrls = MutableStateFlow<List<String>>(emptyList())
    val repoUrls: StateFlow<List<String>> = _repoUrls.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    private val activeSources = MutableStateFlow<Map<String, ContentSource>>(emptyMap())
    private val initMutex = Mutex()
    private var isInitialized = false

    init {
        if (!deferInit) {
            initializeSync()
            startBackgroundObservers()
        }
    }

    /**
     * Ensures repositories, installed extensions, and catalog sync are initialized off the main thread.
     * Safe to call multiple times; subsequent calls are no-ops once initialized.
     */
    suspend fun ensureInitialized() {
        if (isInitialized) return
        initMutex.withLock {
            if (isInitialized) return
            withContext(Dispatchers.Default) {
                initializeSync()
                startBackgroundObservers()
            }
        }
    }

    private fun initializeSync() {
        if (isInitialized) return
        runCatching {
            loadRepositories()
            restoreInstalledExtensions()
            if (autoSeedDefaults) {
                seedDefaultsIfEmpty()
            }
        }.onFailure { err ->
            if (err is kotlinx.coroutines.CancellationException) throw err
            _initError.value = err.message ?: "Failed to restore extensions"
        }
        isInitialized = true
    }

    private fun startBackgroundObservers() {
        settingsRepository?.let { settings ->
            coroutineScope.launch(Dispatchers.Default) {
                settings.extensionRepos.collect { repos ->
                    val urls = repos.map { it.url }
                    if (urls != _repoUrls.value) {
                        _repoUrls.value = urls
                        saveRepositories(urls)
                    }
                    refreshCatalog()
                }
            }
        }
        coroutineScope.launch(Dispatchers.Default) {
            refreshCatalog()
        }
    }

    /**
     * Adds and persists a new repository URL after validation.
     */
    fun addRepository(url: String): ExtensionRepoValidator.ValidationResult {
        val result = ExtensionRepoValidator.validateAndNormalize(url)
        if (!result.isValid || result.normalizedUrl == null) {
            return result
        }

        val current = _repoUrls.value.toMutableList()
        if (!current.contains(result.normalizedUrl)) {
            current.add(result.normalizedUrl)
            _repoUrls.value = current
            saveRepositories(current)
            coroutineScope.launch {
                refreshCatalog()
            }
        }
        return result
    }

    /**
     * Removes a persisted repository URL and refreshes the extension catalog.
     */
    fun removeRepository(url: String): Boolean {
        val normalized = ExtensionRepoValidator.validateAndNormalize(url).normalizedUrl ?: url.trim()
        val current = _repoUrls.value.toMutableList()
        val removed = current.removeAll { it == normalized || it == url.trim() }
        if (removed) {
            _repoUrls.value = current
            saveRepositories(current)
            coroutineScope.launch {
                refreshCatalog()
            }
        }
        return removed
    }

    /**
     * Refreshes the extension catalog from all configured repository URLs across all ecosystems.
     */
    suspend fun refreshCatalog() = withContext(Dispatchers.Default) {
        val client = httpClient
        val items = mutableListOf<ExtensionCatalogItem>()

        if (client != null) {
            val candidateEndpoints = listOf(
                "index.min.json",
                "index.json",
                "novel_index.json",
                "plugins.min.json",
                "versioning.json"
            )

            for (repoUrl in _repoUrls.value) {
                val endpoints = if (repoUrl.endsWith(".json")) {
                    listOf("", "index.json", "novel_index.json", "plugins.min.json", "versioning.json")
                } else {
                    candidateEndpoints
                }

                for (endpoint in endpoints) {
                    try {
                        val fullUrl = if (endpoint.isEmpty()) repoUrl else "${repoUrl.trimEnd('/')}/$endpoint"
                        val response = client.get(fullUrl) {
                            timeout { requestTimeoutMillis = ExtensionRepoValidator.FETCH_TIMEOUT_MS }
                        }
                        if (response.status.value in 200..299) {
                            val contentLength = response.contentLength()
                            if (contentLength != null && contentLength > ExtensionRepoValidator.MAX_RESPONSE_BYTES) {
                                AppLogger.w("ExtensionManager", "Skipping oversized repo response ($contentLength bytes) from $fullUrl")
                                continue
                            }
                            val body = response.bodyAsText()
                            if (body.length > ExtensionRepoValidator.MAX_RESPONSE_BYTES) {
                                AppLogger.w("ExtensionManager", "Skipping oversized repo body (${body.length} chars) from $fullUrl")
                                continue
                            }
                            if (body.isNotBlank()) {
                                val parsed = catalogParser.parseCatalog(body, repoUrl)
                                if (parsed.isNotEmpty()) {
                                    AppLogger.d("ExtensionManager", "Discovered ${parsed.size} extensions from repo endpoint")
                                    items.addAll(parsed)
                                }
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Skip unreachable endpoint or 404
                    }
                }
            }
        }

        // Build variants map BEFORE deduplicating by id so alternate-repo entries are preserved.
        val variantsByKey = items
            .distinctBy { it.id to it.repoBaseUrl }
            .groupBy { "${it.name.lowercase().trim()}::${it.lang.lowercase().trim()}" }
            .filter { (_, group) -> group.map { it.repoBaseUrl }.distinct().size > 1 }
        _extensionVariants.value = variantsByKey

        // Collapse to the highest-version winner per name::lang::ecosystem for the main catalog
        val allItems = items
            .groupBy { "${it.name.lowercase().trim()}::${it.lang.lowercase().trim()}::${it.ecosystem}" }
            .map { (_, group) ->
                group.reduce { best, candidate ->
                    if (isNewerVersion(candidate.version, best.version)) candidate else best
                }
            }
        _availableExtensions.value = allItems

        // Auto-update installed extensions when a newer version exists in the refreshed catalog
        for (installed in _installedExtensions.value) {
            val catalogMatch = allItems.firstOrNull { it.id == installed.id }
            if (catalogMatch != null && isNewerVersion(catalogMatch.version, installed.version)) {
                val repoBase = catalogMatch.repoBaseUrl.ifBlank {
                    _repoUrls.value.firstOrNull() ?: ""
                }
                coroutineScope.launch {
                    AppLogger.i("ExtensionManager", "Auto-updating ${installed.name} from v${installed.version} to v${catalogMatch.version}")
                    installExtension(catalogMatch, repoBase)
                }
            }
        }
    }

    private fun isNewerVersion(newVer: String, currentVer: String): Boolean =
        core.extensions.isNewerVersion(newVer, currentVer)

    /**
     * Downloads, validates, and installs an extension from a repository.
     */
    suspend fun installExtension(
        catalogItem: ExtensionCatalogItem,
        repoBaseUrl: String,
        allowUnverified: Boolean = false
    ): Boolean {
        val client = httpClient
        val pkgUrl = validateAndResolvePackageUrl(catalogItem, repoBaseUrl, allowUnverified)
        if (client == null || pkgUrl == null) {
            return false
        }
        val installGeneration = bumpInstallGeneration(catalogItem.id)

        return try {
            val response = client.get(pkgUrl) {
                timeout { requestTimeoutMillis = ExtensionRepoValidator.FETCH_TIMEOUT_MS }
            }
            val contentLength = response.contentLength()
            val script = if (response.status.value in 200..299) {
                if (contentLength != null && contentLength > ExtensionRepoValidator.MAX_RESPONSE_BYTES) {
                    core.logging.AppLogger.w("ExtensionManager", "Package ${catalogItem.id} exceeds max size ($contentLength bytes)")
                    null
                } else {
                    response.bodyAsText().takeIf { it.length <= ExtensionRepoValidator.MAX_RESPONSE_BYTES }
                }
            } else {
                core.logging.AppLogger.w("ExtensionManager", "Failed to download ${catalogItem.id}: HTTP ${response.status.value}")
                null
            }

            if (script == null || !verifyScriptChecksum(catalogItem, script, allowUnverified)) {
                false
            } else if (installGenerations.value[catalogItem.id] != installGeneration) {
                core.logging.AppLogger.w("ExtensionManager", "Install cancelled or superseded for ${catalogItem.id}")
                false
            } else {
                val manifest = JsExtensionManifest(
                    id = catalogItem.id,
                    name = catalogItem.name,
                    version = catalogItem.version,
                    lang = catalogItem.lang,
                    baseUrl = catalogItem.baseUrl,
                    type = catalogItem.type,
                    iconUrl = catalogItem.iconUrl,
                    isNsfw = catalogItem.isNsfw,
                    script = script,
                    ecosystem = catalogItem.ecosystem
                )

                saveManifest(manifest)
                registerAndActivateSource(manifest)

                if (installGenerations.value[catalogItem.id] == installGeneration) {
                    _installedExtensions.update { current ->
                        current.filter { it.id != manifest.id } + manifest
                    }
                    true
                } else {
                    uninstallExtension(catalogItem.id)
                    false
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            core.logging.AppLogger.e("ExtensionManager", "Failed to install extension ${catalogItem.id}: ${e.message}", e)
            false
        }
    }

    private fun validateAndResolvePackageUrl(
        catalogItem: ExtensionCatalogItem,
        repoBaseUrl: String,
        allowUnverified: Boolean
    ): String? {
        val expectedSha256 = catalogItem.sha256.trim()
        val isNonDemo = !catalogItem.pkg.startsWith("demo://") && catalogItem.pkg.isNotBlank()
        if (!isNonDemo || (!allowUnverified && !SHA256_HEX_REGEX.matches(expectedSha256))) {
            if (isNonDemo) {
                core.logging.AppLogger.w(
                    "ExtensionManager",
                    "Missing or invalid SHA-256 checksum for ${catalogItem.id}; rejecting unverified remote install"
                )
            }
            return null
        }

        val pkgUrl = if (catalogItem.pkg.startsWith("http://") || catalogItem.pkg.startsWith("https://")) {
            catalogItem.pkg
        } else {
            "${repoBaseUrl.trimEnd('/')}/${catalogItem.pkg.trimStart('/')}"
        }
        val isHttpUrl = pkgUrl.startsWith("http://", ignoreCase = true) ||
            pkgUrl.startsWith("https://", ignoreCase = true)
        if (!isHttpUrl) {
            core.logging.AppLogger.w("ExtensionManager", "Rejected non-HTTP extension URL for ${catalogItem.id}")
        }
        return pkgUrl.takeIf { isHttpUrl }
    }

    private fun verifyScriptChecksum(
        catalogItem: ExtensionCatalogItem,
        script: String,
        allowUnverified: Boolean
    ): Boolean {
        val expectedSha256 = catalogItem.sha256.trim()
        if (allowUnverified && expectedSha256.isEmpty()) return true
        val computedHash = Sha256.hashHex(script).lowercase()
        val matches = computedHash.equals(expectedSha256, ignoreCase = true)
        if (!matches) {
            core.logging.AppLogger.w(
                "ExtensionManager",
                "Checksum mismatch for ${catalogItem.id}: expected $expectedSha256, got $computedHash"
            )
        }
        return matches
    }

    /**
     * Installs an extension directly from a single .js bundle script containing embedded manifest.
     */
    suspend fun installExtensionFromBundle(bundleScript: String): Boolean {
        val manifest = extractManifest(bundleScript) ?: return false

        // Persist manifest and script
        saveManifest(manifest)

        // Instantiate, initialize, and register the source
        registerAndActivateSource(manifest)

        _installedExtensions.update { current ->
            current.filter { it.id != manifest.id } + manifest
        }

        return true
    }

    /**
     * Uninstalls an extension and removes it from storage and PanelRepository.
     */
    fun uninstallExtension(extensionId: String) {
        bumpInstallGeneration(extensionId)
        val source = activeSources.getAndUpdate { it - extensionId }[extensionId]
        if (source != null) {
            panelRepository?.unregisterSource(source.id)
            if (source is AutoCloseable) {
                try {
                    source.close()
                } catch (_: Exception) {}
            }
            coroutineScope.launch {
                enginePool.evict(source.id)
            }
        }

        storage.remove(storageManifestKey(extensionId))
        val currentIds = getStoredInstalledIds().toMutableList()
        currentIds.remove(extensionId)
        storage.putString(KEY_INSTALLED_IDS, json.encodeToString(currentIds))

        _installedExtensions.update { current -> current.filter { it.id != extensionId } }
    }

    private fun bumpInstallGeneration(extensionId: String): Long {
        var nextGen = 0L
        installGenerations.update { current ->
            nextGen = (current[extensionId] ?: 0L) + 1L
            current + (extensionId to nextGen)
        }
        return nextGen
    }

    fun getInstalledSource(extensionId: String): ContentSource? = activeSources.value[extensionId]

    fun getAllInstalledSources(): List<ContentSource> = activeSources.value.values.toList()

    private suspend fun registerAndActivateSource(manifest: JsExtensionManifest) {
        try {
            when (manifest.ecosystem) {
                ExtensionEcosystem.MANGAYOMI -> {
                    val numericId = manifest.id.toLongOrNull() ?: ((manifest.id.hashCode().toLong() and 0x7FFFFFFF) + 10_000L)
                    val mManifest = MangayomiManifest(
                        id = numericId,
                        name = manifest.name,
                        baseUrl = manifest.baseUrl,
                        lang = manifest.lang,
                        version = manifest.version,
                        isNovel = manifest.type == ExtensionType.NOVEL,
                        isNsfw = manifest.isNsfw,
                        script = manifest.script,
                        iconUrl = manifest.iconUrl
                    )
                    val adapter = MangayomiSourceAdapter(mManifest, enginePool, bridge)
                    activeSources.update { it + (manifest.id to adapter) }
                    panelRepository?.registerSource(adapter)
                }
                ExtensionEcosystem.LNREADER -> {
                    val lnManifest = LNReaderManifest(
                        id = manifest.id,
                        name = manifest.name,
                        site = manifest.baseUrl,
                        lang = manifest.lang,
                        version = manifest.version,
                        script = manifest.script,
                        iconUrl = manifest.iconUrl
                    )
                    val adapter = LNReaderSourceAdapter(lnManifest, enginePool, bridge)
                    activeSources.update { it + (manifest.id to adapter) }
                    panelRepository?.registerSource(adapter)
                }
                ExtensionEcosystem.PAPERBACK -> {
                    val pbManifest = PaperbackManifest(
                        id = manifest.id,
                        name = manifest.name,
                        websiteBaseURL = manifest.baseUrl,
                        language = manifest.lang,
                        version = manifest.version,
                        contentRating = if (manifest.isNsfw) "ADULT" else "EVERYONE",
                        script = manifest.script,
                        iconUrl = manifest.iconUrl
                    )
                    val isV9 = !manifest.script.contains("Sources") && !manifest.script.contains("window.Sources")
                    val adapter = PaperbackSourceAdapter(pbManifest, enginePool, bridge, isV9 = isV9)
                    activeSources.update { it + (manifest.id to adapter) }
                    panelRepository?.registerSource(adapter)
                }
                ExtensionEcosystem.CUSTOM -> {
                    // Auto-detect based on script tokens
                    when {
                        manifest.script.contains("DefaultExtension") || manifest.script.contains("MProvider") -> {
                            val numericId = manifest.id.toLongOrNull() ?: ((manifest.id.hashCode().toLong() and 0x7FFFFFFF) + 10_000L)
                            val mManifest = MangayomiManifest(
                                id = numericId,
                                name = manifest.name,
                                baseUrl = manifest.baseUrl,
                                lang = manifest.lang,
                                version = manifest.version,
                                isNovel = manifest.type == ExtensionType.NOVEL,
                                isNsfw = manifest.isNsfw,
                                script = manifest.script,
                                iconUrl = manifest.iconUrl
                            )
                            val adapter = MangayomiSourceAdapter(mManifest, enginePool, bridge)
                            activeSources.update { it + (manifest.id to adapter) }
                            panelRepository?.registerSource(adapter)
                        }
                        manifest.script.contains("module.exports") -> {
                            val lnManifest = LNReaderManifest(
                                id = manifest.id,
                                name = manifest.name,
                                site = manifest.baseUrl,
                                lang = manifest.lang,
                                version = manifest.version,
                                script = manifest.script,
                                iconUrl = manifest.iconUrl
                            )
                            val adapter = LNReaderSourceAdapter(lnManifest, enginePool, bridge)
                            activeSources.update { it + (manifest.id to adapter) }
                            panelRepository?.registerSource(adapter)
                        }
                        manifest.script.contains("globalThis.Sources") || manifest.script.contains("Sources[") -> {
                            val pbManifest = PaperbackManifest(
                                id = manifest.id,
                                name = manifest.name,
                                websiteBaseURL = manifest.baseUrl,
                                language = manifest.lang,
                                version = manifest.version,
                                contentRating = if (manifest.isNsfw) "ADULT" else "EVERYONE",
                                script = manifest.script,
                                iconUrl = manifest.iconUrl
                            )
                            val adapter = PaperbackSourceAdapter(pbManifest, enginePool, bridge, isV9 = false)
                            activeSources.update { it + (manifest.id to adapter) }
                            panelRepository?.registerSource(adapter)
                        }
                        else -> {
                            val engine = JsEngine()
                            val source = JsExtensionSource(manifest = manifest, engine = engine, bridge = bridge)
                            try {
                                source.initialize()
                                activeSources.update { it + (manifest.id to source) }
                                panelRepository?.registerSource(source)
                            } catch (e: Throwable) {
                                source.close()
                                throw e
                            }
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppLogger.w("ExtensionManager", "Failed to initialize source ${manifest.id}: ${e::class.simpleName}")
        }
    }

    private fun restoreInstalledExtensions() {
        val installedIds = getStoredInstalledIds()
        val restored = mutableListOf<JsExtensionManifest>()

        for (id in installedIds) {
            val manifestJson = storage.getString(storageManifestKey(id), "")
            if (manifestJson.isNotEmpty()) {
                try {
                    val manifest = json.decodeFromString<JsExtensionManifest>(manifestJson)
                    restored.add(manifest)
                    coroutineScope.launch {
                        registerAndActivateSource(manifest)
                    }
                } catch (e: Exception) {
                    AppLogger.w("ExtensionManager", "Failed to restore extension $id: ${e::class.simpleName}")
                }
            }
        }

        _installedExtensions.value = restored
    }

    private fun saveManifest(manifest: JsExtensionManifest) {
        val currentIds = getStoredInstalledIds().toMutableList()
        if (!currentIds.contains(manifest.id)) {
            currentIds.add(manifest.id)
            storage.putString(KEY_INSTALLED_IDS, json.encodeToString(currentIds))
        }
        storage.putString(storageManifestKey(manifest.id), json.encodeToString(manifest))
    }

    private fun getStoredInstalledIds(): List<String> {
        val idsJson = storage.getString(KEY_INSTALLED_IDS, "[]")
        return try {
            json.decodeFromString<List<String>>(idsJson)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun loadRepositories() {
        val reposJson = storage.getString(KEY_REPO_URLS, "[]")
        val repos = try {
            json.decodeFromString<List<String>>(reposJson)
                .filterNot { it.contains("RitwikGupta-0501", ignoreCase = true) }
                .toMutableList()
        } catch (_: Exception) {
            mutableListOf()
        }
        _repoUrls.value = repos
    }

    fun seedDefaultsIfEmpty() {
        if (_repoUrls.value.isEmpty()) {
            val defaultRepos = listOf(
                "https://raw.githubusercontent.com/keiyoushi/extensions/repo"
            )
            val current = _repoUrls.value.toMutableList()
            for (repo in defaultRepos) {
                if (!current.contains(repo)) current.add(repo)
            }
            _repoUrls.value = current
            saveRepositories(current)
            coroutineScope.launch {
                refreshCatalog()
            }
        }
    }

    private fun saveRepositories(repos: List<String>) {
        storage.putString(KEY_REPO_URLS, json.encodeToString(repos))
    }

    private fun storageManifestKey(id: String) = "dokuha_ext_manifest_$id"

    /**
     * Returns total persisted UTF-8 byte size of all installed extension manifests/scripts.
     */
    fun getInstalledExtensionsStorageBytes(): Long {
        var totalBytes = 0L
        for (ext in _installedExtensions.value) {
            val raw = storage.getString(storageManifestKey(ext.id), "")
            totalBytes += if (raw.isNotEmpty()) {
                raw.encodeToByteArray().size.toLong()
            } else {
                json.encodeToString(ext).encodeToByteArray().size.toLong()
            }
        }
        return totalBytes
    }

    /**
     * Extracts extension manifest metadata from a single .js bundle.
     */
    suspend fun extractManifest(script: String): JsExtensionManifest? {
        return try {
            val engine = JsEngine()
            val manifestJson = try {
                engine.evaluate(script)
                engine.evaluate("JSON.stringify(manifest)")
            } finally {
                engine.close()
            }
            val dto = json.decodeFromString<ManifestDto>(manifestJson)
            dto.toManifest(script)
        } catch (_: Exception) {
            // Regex fallback for top-level manifest JSON
            extractManifestRegex(script)
        }
    }

    private fun extractManifestRegex(script: String): JsExtensionManifest? {
        return try {
            val match = Regex("""manifest\s*=\s*(\{[\s\S]*?\});""").find(script)
            if (match != null) {
                val rawStr = match.groupValues[1]
                val cleanedJson = rawStr
                    .replace(Regex("""//.*"""), "")
                    .replace(Regex("""/\*[\s\S]*?\*/"""), "")
                val dto = json.decodeFromString<ManifestDto>(cleanedJson)
                dto.toManifest(script)
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    @Serializable
    private data class ManifestDto(
        val id: String,
        val name: String,
        val version: String,
        val lang: String,
        val baseUrl: String,
        val type: String,
        val iconUrl: String? = null,
        val isNsfw: Boolean = false,
        val ecosystem: ExtensionEcosystem = ExtensionEcosystem.CUSTOM
    ) {
        fun toManifest(script: String): JsExtensionManifest = JsExtensionManifest(
            id = id,
            name = name,
            version = version,
            lang = lang,
            baseUrl = baseUrl,
            type = try { ExtensionType.valueOf(type.uppercase()) } catch (_: Exception) { ExtensionType.COMIC },
            iconUrl = iconUrl,
            isNsfw = isNsfw,
            script = script,
            ecosystem = ecosystem
        )
    }

    companion object {
        private const val KEY_INSTALLED_IDS = "dokuha_installed_ext_ids"
        private const val KEY_REPO_URLS = "dokuha_repo_urls"
        private val SHA256_HEX_REGEX = Regex("^[0-9a-fA-F]{64}$")
    }
}

/**
 * Compares two dot-separated version strings semantically, returning true if [newVer] > [currentVer].
 */
fun isNewerVersion(newVer: String, currentVer: String): Boolean {
    val newParts = newVer.split('.').mapNotNull { it.toIntOrNull() }
    val curParts = currentVer.split('.').mapNotNull { it.toIntOrNull() }
    val maxLen = maxOf(newParts.size, curParts.size)
    for (i in 0 until maxLen) {
        val n = newParts.getOrElse(i) { 0 }
        val c = curParts.getOrElse(i) { 0 }
        if (n > c) return true
        if (n < c) return false
    }
    return false
}
