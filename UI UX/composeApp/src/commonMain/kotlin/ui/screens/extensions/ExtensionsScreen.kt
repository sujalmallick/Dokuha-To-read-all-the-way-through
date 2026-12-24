package ui.screens.extensions

import core.logging.AppLogger
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import core.platform.hapticLongClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import ui.glass.BindGlassScrollState
import ui.theme.LocalGlassTokens
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.extensions.ExtensionManager
import core.extensions.js.ExtensionCatalogItem
import core.extensions.js.ExtensionType
import core.extensions.isNewerVersion
import core.extensions.js.JsExtensionManifest
import core.extensions.model.ExtensionEcosystem
import core.extensions.resolveExtensionIconUrl
import core.extensions.js.CloudflareChallengeHeuristics
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import data.extension.DefaultExtensionRepository
import data.extension.ExtensionItem
import data.extension.ExtensionRepository
import data.extension.ExtensionSourceInfo
import data.extension.ExtensionStatus
import data.extension.ExtensionTrustLevel
import data.mock.PanelRepository
import kotlinx.coroutines.launch
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ui.components.GlassSegmentedControl
import ui.components.PanelBottomNavBar
import ui.components.PanelTab
import ui.components.glass.GlassCard
import ui.components.glass.GlassStyle
import ui.glass.glassPress
import ui.glass.glassSource
import ui.glass.rememberPanelGlassState
import ui.screens.browse.BrowseScreen
import ui.screens.browse.SourceDetailScreen
import ui.screens.library.LibraryScreen
import ui.screens.maintab.MainTabScreen
import ui.screens.more.MoreScreen
import ui.screens.updates.UpdatesScreen
import ui.theme.CapsuleShape
import ui.theme.ElectricBlue
import ui.theme.ElectricBlueLight
import ui.theme.GlassBorder
import ui.theme.LocalGlassTokens
import ui.theme.PanelBackground
import ui.theme.PanelTheme
import ui.theme.TextMuted
import ui.theme.TextPrimary
import ui.theme.TextSecondary
import ui.theme.TextTertiary

class ExtensionsScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repository: ExtensionRepository = koinInject()
        val panelRepository: PanelRepository = koinInject()
        val extensionManager: ExtensionManager = koinInject()
        val settingsRepository: data.settings.SettingsRepository = koinInject()
        val coroutineScope = rememberCoroutineScope()

        val languageFilters by settingsRepository.languageFilters.collectAsState()
        val showNsfw by settingsRepository.showNsfw.collectAsState()

        val installedExts by extensionManager.installedExtensions.collectAsState(initial = emptyList())
        val availableCatalog by extensionManager.availableExtensions.collectAsState(initial = emptyList())
        val repoExtensions by panelRepository.getExtensions().collectAsState(initial = emptyList())
        val extensionVariants by extensionManager.extensionVariants.collectAsState(initial = emptyMap())
        val initError by extensionManager.initError.collectAsState()
        val fallbackMockExtensions by repository.extensions.collectAsState(initial = emptyList())

        val extensionInfoById = remember(repoExtensions) {
            repoExtensions.associateBy { it.id }
        }

        // Map live ExtensionManager data to upstream ExtensionItem models
        val effectiveExtensions = remember(installedExts, availableCatalog, extensionInfoById, fallbackMockExtensions) {
            val list = mutableListOf<ExtensionItem>()
            val installedIds = installedExts.map { it.id }.toSet()
            val installedKeys = installedExts.map { "${it.name.lowercase().trim()}::${it.lang.lowercase().trim()}" }.toSet()

            // 1. Installed extensions
            for (inst in installedExts) {
                // Check if an update is available in catalog
                val catalogMatch = availableCatalog.firstOrNull { it.id == inst.id }
                val hasUpdate = extensionInfoById[inst.id]?.hasUpdate
                    ?: (catalogMatch != null && isNewerVersion(catalogMatch.version, inst.version))

                list.add(
                    ExtensionItem(
                        id = inst.id,
                        name = inst.name,
                        pkgName = "dokuha.extension.${inst.id.replace('-', '.')}",
                        versionName = inst.version,
                        versionCode = 1L,
                        lang = inst.lang.uppercase(),
                        isNsfw = inst.isNsfw,
                        trustLevel = trustLevelFor(inst.ecosystem, inst.baseUrl),
                        repoUrl = inst.baseUrl,
                        status = if (hasUpdate) ExtensionStatus.UPDATE_AVAILABLE else ExtensionStatus.INSTALLED,
                        updateVersion = if (hasUpdate) catalogMatch?.version else null,
                        iconColorHex = brandColorFor(inst.name),
                        iconUrl = resolveExtensionIconUrl(inst.iconUrl, inst.baseUrl, null),
                        description = "Installed extension for reading ${if (inst.type == ExtensionType.NOVEL) "web novels" else "manga & comics"} from ${inst.name}.",
                        sources = listOf(
                            ExtensionSourceInfo(
                                id = inst.id,
                                name = inst.name,
                                baseUrl = inst.baseUrl,
                                languages = listOf(inst.lang.uppercase()),
                                contentType = if (inst.type == ExtensionType.NOVEL) "Novel" else "Manga"
                            )
                        ),
                        networkDomains = listOf(inst.baseUrl.substringAfter("://").substringBefore('/'))
                    )
                )
            }

            // 2. Available extensions (deduplicated against installed and other catalog variants)
            val seenKeys = mutableSetOf<String>()
            for (avail in availableCatalog) {
                val key = "${avail.name.lowercase().trim()}::${avail.lang.lowercase().trim()}"
                if (installedIds.contains(avail.id) || installedKeys.contains(key) || seenKeys.contains(key)) {
                    continue
                }
                seenKeys.add(key)
                list.add(
                    ExtensionItem(
                        id = avail.id,
                        name = avail.name,
                        pkgName = avail.pkg.ifBlank { "dokuha.extension.${avail.id.replace('-', '.')}" },
                        versionName = avail.version,
                        versionCode = 1L,
                        lang = avail.lang.uppercase(),
                        isNsfw = avail.isNsfw,
                        trustLevel = trustLevelFor(avail.ecosystem, avail.repoBaseUrl),
                        repoUrl = avail.repoBaseUrl,
                        status = ExtensionStatus.AVAILABLE,
                        iconColorHex = brandColorFor(avail.name),
                        iconUrl = resolveExtensionIconUrl(avail.iconUrl, avail.baseUrl, avail.repoBaseUrl),
                        description = "Community extension for ${if (avail.type == ExtensionType.NOVEL) "web novels" else "manga"} from ${avail.name}.",
                        sources = listOf(
                            ExtensionSourceInfo(
                                id = avail.id,
                                name = avail.name,
                                baseUrl = avail.baseUrl,
                                languages = listOf(avail.lang.uppercase()),
                                contentType = if (avail.type == ExtensionType.NOVEL) "Novel" else "Manga"
                            )
                        ),
                        networkDomains = listOf(avail.baseUrl.substringAfter("://").substringBefore('/'))
                    )
                )
            }

            // Also include sideloaded/custom extensions from repository
            val extraRepoExtensions = fallbackMockExtensions.filterNot { extra ->
                list.any { it.id == extra.id }
            }
            list + extraRepoExtensions
        }

        // Pending install that needs repo selection (set when multiple repos provide the extension)
        var pendingInstallItem by remember { mutableStateOf<ExtensionItem?>(null) }

        val pendingVariants = remember(pendingInstallItem, extensionVariants) {
            val item = pendingInstallItem ?: return@remember emptyList()
            val key = "${item.name.lowercase().trim()}::${item.lang.lowercase().trim()}"
            extensionVariants[key] ?: emptyList()
        }

        val pendingItem = pendingInstallItem
        if (pendingItem != null && pendingVariants.isNotEmpty()) {
            RepoPickerDialog(
                extensionName = pendingItem.name,
                variants = pendingVariants,
                onSelect = { chosen ->
                    pendingInstallItem = null
                    coroutineScope.launch {
                        val success = extensionManager.installExtension(chosen, chosen.repoBaseUrl)
                        AppLogger.d("ExtensionsScreen", "Install from repo picker result: $success")
                    }
                },
                onDismiss = { pendingInstallItem = null }
            )
        }

        val filteredExtensions = remember(effectiveExtensions, languageFilters, showNsfw) {
            effectiveExtensions.filter { ext ->
                core.source.matchesSourceContentFilters(
                    languages = listOf(ext.lang),
                    isNsfw = ext.isNsfw,
                    languageFilters = languageFilters,
                    showNsfw = showNsfw
                )
            }
        }

        ExtensionsScreenContent(
            extensions = filteredExtensions,
            extensionRepository = repository,
            initError = initError,
            onInstall = { ext ->
                val key = "${ext.name.lowercase().trim()}::${ext.lang.lowercase().trim()}"
                val variants = extensionVariants[key] ?: emptyList()
                if (variants.size > 1) {
                    pendingInstallItem = ext
                } else {
                    coroutineScope.launch {
                        val catalogItem = availableCatalog.firstOrNull { it.id == ext.id }
                        if (catalogItem != null) {
                            val repoBase = catalogItem.repoBaseUrl.ifBlank {
                                extensionManager.repoUrls.value.firstOrNull() ?: ""
                            }
                            extensionManager.installExtension(catalogItem, repoBase)
                        } else {
                            repository.installExtension(ext.id)
                        }
                    }
                }
            },
            onUpdate = { ext ->
                coroutineScope.launch {
                    val catalogItem = availableCatalog.firstOrNull { it.id == ext.id }
                    if (catalogItem != null) {
                        val repoBase = catalogItem.repoBaseUrl.ifBlank {
                            extensionManager.repoUrls.value.firstOrNull() ?: ""
                        }
                        extensionManager.installExtension(catalogItem, repoBase)
                    } else {
                        repository.updateExtension(ext.id)
                    }
                }
            },
            onUninstall = { ext ->
                coroutineScope.launch {
                    extensionManager.uninstallExtension(ext.id)
                    repository.uninstallExtension(ext.id)
                }
            },
            onClearCache = { ext ->
                repository.clearExtensionCache(ext.id)
            },
            onBrowse = { ext ->
                navigator.push(SourceDetailScreen(ext.id, ext.name))
            },
            onAddRepo = { url, name ->
                val result = extensionManager.addRepository(url)
                repository.addRepository(url, name)
                coroutineScope.launch {
                    extensionManager.refreshCatalog()
                }
                result.isValid
            },
            onRemoveRepo = { repoId ->
                val repoUrl = repository.repositories.value.find { it.id == repoId }?.url
                if (repoUrl != null) {
                    extensionManager.removeRepository(repoUrl)
                }
                repository.removeRepository(repoId)
            },
            onUpdateAll = {
                repository.updateAllExtensions()
            },
            onRefresh = {
                coroutineScope.launch {
                    extensionManager.refreshCatalog()
                }
            },
            onLongClick = { ext ->
                val key = "${ext.name.lowercase().trim()}::${ext.lang.lowercase().trim()}"
                val variants = extensionVariants[key] ?: emptyList()
                if (variants.isNotEmpty()) {
                    pendingInstallItem = ext
                }
            },
            onTabSelected = { tab ->
                navigator.replaceAll(MainTabScreen(tab))
            }
        )
    }
}

@Composable
fun ExtensionsScreenContent(
    extensions: List<ExtensionItem> = emptyList(),
    extensionRepository: ExtensionRepository? = null,
    initError: String? = null,
    onTabSelected: (PanelTab) -> Unit = {},
    onInstall: (ExtensionItem) -> Unit = {},
    onUpdate: (ExtensionItem) -> Unit = {},
    onUninstall: (ExtensionItem) -> Unit = {},
    onClearCache: (ExtensionItem) -> Unit = {},
    onBrowse: (ExtensionItem) -> Unit = {},
    onAddRepo: (url: String, name: String?) -> Boolean = { _, _ -> true },
    onRemoveRepo: (repoId: String) -> Boolean = { true },
    onUpdateAll: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onLongClick: (ExtensionItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val repository = remember(extensionRepository) {
        extensionRepository ?: DefaultExtensionRepository()
    }
    val repos by repository.repositories.collectAsState()

    val tokens = LocalGlassTokens.current
    val glassState = rememberPanelGlassState()
    val bgGlassState = rememberPanelGlassState()
    val listState = rememberLazyListState()
    BindGlassScrollState(glassState, listState)
    BindGlassScrollState(bgGlassState, listState)

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedLang by rememberSaveable { mutableStateOf("ALL") }
    val hasInstalled = extensions.any { it.status == ExtensionStatus.INSTALLED || it.status == ExtensionStatus.UPDATE_AVAILABLE }
    var selectedStatusTab by rememberSaveable { mutableStateOf(if (hasInstalled) "Installed" else "Available") }

    var selectedExtensionForSheet by remember { mutableStateOf<ExtensionItem?>(null) }
    var isAddRepoVisible by rememberSaveable { mutableStateOf(false) }
    var isSideloadVisible by rememberSaveable { mutableStateOf(false) }

    // Derive languages from actual extensions list + standard defaults
    val languages = remember(extensions) {
        val extra = extensions.map { it.lang }.filter { it.isNotBlank() && it != "ALL" }.distinct().sorted()
        (listOf("ALL", "EN", "JA", "KO", "ES", "FR") + extra).distinct()
    }

    // Tab counts
    val installedCount = extensions.count { it.status == ExtensionStatus.INSTALLED || it.status == ExtensionStatus.UPDATE_AVAILABLE }
    val updatesCount = extensions.count { it.status == ExtensionStatus.UPDATE_AVAILABLE }
    val availableCount = extensions.count { it.status == ExtensionStatus.AVAILABLE || it.status == ExtensionStatus.INSTALLING }

    val statusTabs = listOf(
        "Installed ($installedCount)",
        "Updates ($updatesCount)",
        "Available ($availableCount)"
    )

    val currentTabIndex = when (selectedStatusTab) {
        "Updates" -> 1
        "Available" -> 2
        else -> 0
    }

    val filteredExtensions = extensions.filter { ext ->
        // Status filter
        val matchesStatus = when (selectedStatusTab) {
            "Installed" -> ext.status == ExtensionStatus.INSTALLED || ext.status == ExtensionStatus.UPDATE_AVAILABLE
            "Updates" -> ext.status == ExtensionStatus.UPDATE_AVAILABLE
            "Available" -> ext.status == ExtensionStatus.AVAILABLE || ext.status == ExtensionStatus.INSTALLING
            else -> true
        }

        // Language filter
        val matchesLang = if (selectedLang == "ALL") true else ext.lang.equals(selectedLang, ignoreCase = true) || ext.lang == "ALL"

        // Search query
        val matchesSearch = if (searchQuery.isBlank()) true else {
            ext.name.contains(searchQuery, ignoreCase = true) ||
                    ext.sources.any { it.name.contains(searchQuery, ignoreCase = true) } ||
                    ext.pkgName.contains(searchQuery, ignoreCase = true)
        }

        matchesStatus && matchesLang && matchesSearch
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Ambient Liquid glow gradients (sibling background glass source)
        Canvas(modifier = Modifier.fillMaxSize().glassSource(bgGlassState)) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.08f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.25f),
                    radius = (size.width * 0.65f).coerceAtLeast(1f)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFA855F7).copy(alpha = 0.07f), Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.55f),
                    radius = (size.width * 0.60f).coerceAtLeast(1f)
                )
            )
        }

        // Main Scrollable Content Layer
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .glassSource(glassState),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 110.dp
            )
        ) {
            // Header Bar
            item {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    if (!initError.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.14f))
                                .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Extension restore warning: $initError",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp
                            )
                        }
                    }
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Extensions",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            letterSpacing = (-0.5).sp
                        )

                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Refresh Button
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(tokens.clearTint)
                                    .border(1.dp, tokens.borderMid, CircleShape)
                                    .clickable(role = Role.Button) { onRefresh() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Catalog",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Sideload Pill Button
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(tokens.radiusSm))
                                    .background(tokens.clearTint)
                                    .border(1.dp, tokens.borderMid, RoundedCornerShape(tokens.radiusSm))
                                    .clickable(role = Role.Button) { isSideloadVisible = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Code,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Sideload",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Add Repo Pill Button
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(tokens.radiusSm))
                                    .background(tokens.clearTint)
                                    .border(1.dp, tokens.borderMid, RoundedCornerShape(tokens.radiusSm))
                                    .clickable(role = Role.Button) { isAddRepoVisible = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Repo",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Shared Glass Search Field (48dp clear target + Light-mode tokens)
                    ui.components.glass.GlassSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search extensions or sources...",
                        glassState = bgGlassState,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Glass Segmented Status Tabs (wrap/scroll cleanly at large font scales to avoid mid-word breaks)
                    val isLargeFont = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.4f
                    if (isLargeFont) {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            statusTabs.forEachIndexed { index, label ->
                                val selected = index == currentTabIndex
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(tokens.radiusSm))
                                        .background(if (selected) MaterialTheme.colorScheme.primary else tokens.clearTint)
                                        .border(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else tokens.borderMid,
                                            RoundedCornerShape(tokens.radiusSm)
                                        )
                                        .clickable(role = Role.Tab) {
                                            selectedStatusTab = when (index) {
                                                1 -> "Updates"
                                                2 -> "Available"
                                                else -> "Installed"
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    } else {
                        GlassSegmentedControl(
                            items = statusTabs,
                            selectedIndex = currentTabIndex,
                            onItemSelected = { index ->
                                selectedStatusTab = when (index) {
                                    1 -> "Updates"
                                    2 -> "Available"
                                    else -> "Installed"
                                }
                            },
                            labelProvider = { it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Language Filter Chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp)
                    ) {
                        items(languages, key = { it }) { lang ->
                            val isSelected = selectedLang == lang
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(tokens.radiusSm))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else tokens.clearTint)
                                    .border(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary else tokens.borderMid,
                                        RoundedCornerShape(tokens.radiusSm)
                                    )
                                    .clickable(role = Role.Tab) { selectedLang = lang }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lang,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Extension Items List
            if (filteredExtensions.isEmpty()) {
                item {
                    if (repos.isEmpty() && extensions.isEmpty() && searchQuery.isEmpty()) {
                        // Zero-repo clean empty state
                        Box(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(top = 28.dp, bottom = 48.dp, start = 16.dp, end = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ui.components.glass.GlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                style = ui.components.glass.GlassStyle.CLEAR,
                                context = ui.glass.GlassSurfaceContext.STANDARD,
                                glassState = bgGlassState,
                                isHoveredOrFocused = true,
                                forcedQuality = ui.glass.GlassQuality.FULL,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 32.dp)
                                ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "No Repositories Added",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Add an extension repository or sideload an extension script to discover manga and comic sources.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primary)
                                            .clickable(role = Role.Button) { isAddRepoVisible = true }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Add Repository",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tokens.clearTint)
                                            .border(1.dp, tokens.borderMid, RoundedCornerShape(12.dp))
                                            .clickable(role = Role.Button) { isSideloadVisible = true }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Sideload",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (searchQuery.isNotEmpty()) "No extensions match \"$searchQuery\""
                                else "No extensions found in this section",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                if (selectedStatusTab == "Updates" && updatesCount > 0) {
                    item {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tokens.clearTint)
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .clickable(role = Role.Button) { onUpdateAll() }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Update All ($updatesCount)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "Update",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                items(filteredExtensions, key = { it.id }) { ext ->
                    ExtensionCardItem(
                        extension = ext,
                        onCardClick = { selectedExtensionForSheet = ext },
                        onBrowseClick = { onBrowse(ext) },
                        onInstallClick = { onInstall(ext) },
                        onUpdateClick = { onUpdate(ext) },
                        onSettingsClick = { selectedExtensionForSheet = ext },
                        onLongClick = if (ext.status == ExtensionStatus.AVAILABLE) {
                            { onLongClick(ext) }
                        } else null,
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // LAYER 2: Floating Liquid Glass Bottom Navigation Dock
        PanelBottomNavBar(
            selectedTab = PanelTab.MORE,
            onTabSelected = onTabSelected,
            glassState = glassState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        )

        // LAYER 3: Extension Details Sheet Modal
        ExtensionDetailSheet(
            extension = selectedExtensionForSheet,
            isVisible = selectedExtensionForSheet != null,
            onDismiss = { selectedExtensionForSheet = null },
            onBrowse = { ext ->
                selectedExtensionForSheet = null
                onBrowse(ext)
            },
            onInstall = { ext ->
                onInstall(ext)
                selectedExtensionForSheet = null
            },
            onUpdate = { ext ->
                onUpdate(ext)
                selectedExtensionForSheet = null
            },
            onUninstall = { ext ->
                onUninstall(ext)
                selectedExtensionForSheet = null
            },
            onClearCache = { ext ->
                onClearCache(ext)
            }
        )

        // LAYER 4: Add Repository Dialog
        AddRepoDialog(
            isVisible = isAddRepoVisible,
            onDismiss = { isAddRepoVisible = false },
            onAddRepo = { url, name ->
                onAddRepo(url, name)
            },
            repositories = repos,
            onRemoveRepo = { repoId ->
                onRemoveRepo(repoId)
            }
        )

        // LAYER 5: Sideload Extension Dialog
        SideloadExtensionDialog(
            isVisible = isSideloadVisible,
            onDismiss = { isSideloadVisible = false },
            repository = repository,
            onExtensionInstalled = {
                onRefresh()
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExtensionCardItem(
    extension: ExtensionItem,
    onCardClick: () -> Unit,
    onInstallClick: () -> Unit,
    onUpdateClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onBrowseClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    val brandColor = Color(extension.iconColorHex)

    val isLargeFont = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.4f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .glassPress(interactionSource)
            .clip(shape)
            .background(tokens.regularTint)
            .border(
                width = 1.dp,
                color = tokens.borderMid,
                shape = shape
            )
            .hapticLongClickable(
                interactionSource = interactionSource,
                indication = null,
                useLocalIndicationWhenNull = false,
                onClick = onCardClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Extension icon avatar in liquid glass frame
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                listOf(
                                    brandColor.copy(alpha = 0.22f),
                                    brandColor.copy(alpha = 0.08f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    LocalGlassTokens.current.borderHighlightTopLeft,
                                    brandColor.copy(alpha = 0.30f)
                                )
                            ),
                            RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = extension.name.take(2).uppercase(),
                        color = brandColor,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val resolvedIcon = extension.iconUrl
                    if (!resolvedIcon.isNullOrBlank()) {
                        val context = LocalPlatformContext.current
                        val refererBase = extension.sources.firstOrNull()?.baseUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
                        val iconRequest = remember(context, resolvedIcon, refererBase) {
                            ImageRequest.Builder(context)
                                .data(resolvedIcon)
                                .crossfade(true)
                                .apply {
                                    val headers = NetworkHeaders.Builder().apply {
                                        add("User-Agent", CloudflareChallengeHeuristics.defaultReaderUserAgent())
                                        if (refererBase != null) {
                                            add("Referer", refererBase)
                                        }
                                    }.build()
                                    httpHeaders(headers)
                                }
                                .build()
                        }
                        AsyncImage(
                            model = iconRequest,
                            contentDescription = "${extension.name} icon",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                // Title, Version, Language & Trust Badges
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = extension.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        // Language Chip
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(tokens.clearTint)
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = extension.lang,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "v${extension.versionName}",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Trust indicator icon
                        Spacer(modifier = Modifier.width(6.dp))
                        when (extension.trustLevel) {
                            ExtensionTrustLevel.OFFICIAL -> {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Official",
                                    tint = Color(0xFF00DC64),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            ExtensionTrustLevel.COMMUNITY -> {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Community",
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            ExtensionTrustLevel.UNTRUSTED -> {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = "Untrusted",
                                    tint = Color(0xFFEF4444),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                if (!isLargeFont) {
                    Spacer(modifier = Modifier.width(8.dp))
                    ExtensionCardActionButtons(
                        extension = extension,
                        onInstallClick = onInstallClick,
                        onUpdateClick = onUpdateClick,
                        onSettingsClick = onSettingsClick,
                        onBrowseClick = onBrowseClick
                    )
                }
            }

            if (isLargeFont) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExtensionCardActionButtons(
                        extension = extension,
                        onInstallClick = onInstallClick,
                        onUpdateClick = onUpdateClick,
                        onSettingsClick = onSettingsClick,
                        onBrowseClick = onBrowseClick
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtensionCardActionButtons(
    extension: ExtensionItem,
    onInstallClick: () -> Unit,
    onUpdateClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onBrowseClick: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    // Action Button
    when (extension.status) {
                ExtensionStatus.UPDATE_AVAILABLE -> {
                    val updateInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(tokens.radiusSm))
                            .glassPress(updateInteraction)
                            .background(tokens.clearTint)
                            .border(0.75.dp, tokens.borderMid, RoundedCornerShape(tokens.radiusSm))
                            .clickable(
                                interactionSource = updateInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onUpdateClick
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Update",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                ExtensionStatus.AVAILABLE -> {
                    val installInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(tokens.radiusSm))
                            .glassPress(installInteraction)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(
                                interactionSource = installInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onInstallClick
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Install",
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                ExtensionStatus.INSTALLING -> {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(tokens.radiusSm))
                            .background(tokens.clearTint)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${(extension.installProgress * 100).toInt()}%",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                ExtensionStatus.INSTALLED -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val browseInteraction = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(tokens.radiusSm))
                                .glassPress(browseInteraction)
                                .background(tokens.clearTint)
                                .border(0.75.dp, tokens.borderMid, RoundedCornerShape(tokens.radiusSm))
                                .clickable(
                                    interactionSource = browseInteraction,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onBrowseClick
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Browse",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClick = onSettingsClick),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                ExtensionStatus.UNINSTALLING -> {
                    Text(
                        text = "Removing...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
}

/**
 * Liquid glass dialog shown when multiple repositories provide the same extension.
 * Lists each repo variant with its version and repository URL.
 */
@Composable
internal fun RepoPickerDialog(
    extensionName: String,
    variants: List<ExtensionCatalogItem>,
    onSelect: (ExtensionCatalogItem) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(tokens.sheetTint)
                .border(1.dp, tokens.borderMid, RoundedCornerShape(24.dp))
                .padding(22.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Header
                Text(
                    text = "Choose Repository",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Multiple repositories provide \"$extensionName\". Pick the variant to install:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = tokens.borderMid)

                // One row per repo variant
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    variants.forEach { variant ->
                        RepoVariantRow(variant = variant, onClick = { onSelect(variant) })
                    }
                }

                HorizontalDivider(color = tokens.borderMid)

                // Cancel Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun RepoVariantRow(
    variant: ExtensionCatalogItem,
    onClick: () -> Unit
) {
    GlassCard(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        style = GlassStyle.CLEAR,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val displayRepo = variant.repoBaseUrl
                    .removePrefix("https://")
                    .removePrefix("http://")
                    .trimEnd('/')
                Text(
                    text = displayRepo.ifBlank { "Unknown Repository" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "v${variant.version} • ${variant.lang.uppercase()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .clip(CapsuleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Install",
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

internal fun brandColorFor(name: String): Long {
    val lower = name.lowercase()
    return when {
        lower.contains("mangadex") -> 0xFFFF6740
        lower.contains("comick") -> 0xFF60A5FA
        lower.contains("asura") -> 0xFFA855F7
        lower.contains("webnovel") -> 0xFFEC4899
        lower.contains("flame") -> 0xFFF97316
        lower.contains("mangayomi") || lower.contains("kodjodevf") -> 0xFF00DC64
        lower.contains("lnreader") -> 0xFF8B5CF6
        lower.contains("paperback") -> 0xFFF59E0B
        else -> {
            val palette = listOf(0xFF38BDF8, 0xFFA855F7, 0xFFEC4899, 0xFF10B981, 0xFFF59E0B, 0xFF6366F1, 0xFF06B6D4)
            palette[name.hashCode().mod(palette.size)]
        }
    }
}

private fun trustLevelFor(ecosystem: ExtensionEcosystem, repoUrl: String): ExtensionTrustLevel {
    val lower = repoUrl.lowercase()
    return when {
        lower.contains("dokuha") || lower.contains("tachiyomi") || ecosystem == ExtensionEcosystem.CUSTOM -> ExtensionTrustLevel.OFFICIAL
        lower.contains("keiyoushi") || lower.contains("mangayomi") || lower.contains("lnreader") || lower.contains("paperback") -> ExtensionTrustLevel.COMMUNITY
        else -> ExtensionTrustLevel.COMMUNITY
    }
}

@Preview
@Composable
fun ExtensionsScreenPreview() {
    PanelTheme {
        ExtensionsScreenContent()
    }
}
