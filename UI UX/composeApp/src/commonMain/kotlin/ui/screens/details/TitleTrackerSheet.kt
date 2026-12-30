package ui.screens.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import core.platform.hapticLongClickable
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.PanelGlassState
import ui.glass.glassPress
import ui.theme.CapsuleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import core.logging.AppCoroutineExceptionHandler
import core.logging.launchSafe
import kotlinx.coroutines.flow.flowOf
import ui.components.rememberCoverImageRequest
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.source.MangaStatus
import core.source.SourceChapter
import core.source.SourceManga
import core.download.DownloadManager
import core.download.DownloadStatus
import core.platform.PlatformBackHandler
import core.platform.currentTimeMillis
import data.mock.PanelRepository
import data.updates.ReleaseSchedulePredictor
import kotlinx.coroutines.flow.onEach
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ui.components.ButtonVariant
import ui.components.ChapterRowItem
import ui.components.PanelCircleIconButton
import ui.components.glass.GlassDialog
import ui.components.glass.GlassSnackbarHost
import ui.theme.LocalGlassTokens
import ui.components.PanelButton
import ui.glass.BindGlassScrollState
import ui.glass.glassPress
import ui.glass.glassSource
import ui.glass.nonGlassPress
import ui.glass.rememberPanelGlassState
import ui.screens.novelreader.NovelReaderScreen
import ui.screens.webtoonreader.WebtoonReaderScreen
import ui.theme.CapsuleShape
import ui.theme.GlassBorder
import ui.theme.PanelBackground
import ui.theme.PanelTheme
import ui.theme.TextPrimary
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import ui.theme.TextSecondary


@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TrackModalSheet(
    manga: SourceManga,
    latestReadChapterNumber: Int,
    isIncognito: Boolean = false,
    trackerRepository: data.tracker.TrackerRepository,
    onDismiss: () -> Unit
) {
    val tokens = LocalGlassTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope { AppCoroutineExceptionHandler }
    val trackers by trackerRepository.trackers.collectAsState()
    var selectedService by rememberSaveable { mutableStateOf(data.profile.TrackerService.ANILIST) }
    val activeAccount = trackers.firstOrNull { it.service == selectedService }
    var tokenInput by remember { mutableStateOf("") }
    var searchQuery by rememberSaveable(manga.title) { mutableStateOf(manga.title) }
    var searchResults by remember { mutableStateOf<List<data.tracker.TrackSearchResult>>(emptyList()) }
    var currentBinding by remember(manga.url, selectedService) {
        mutableStateOf(trackerRepository.getBinding(manga.url, selectedService))
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = tokens.sheetTint,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Track Progress",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (isIncognito) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Incognito mode is active — tracker changes and sync are paused.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    data.profile.TrackerService.ANILIST to "AniList",
                    data.profile.TrackerService.MY_ANIME_LIST to "MyAnimeList"
                ).forEach { (service, label) ->
                    val isSelected = selectedService == service
                    val primary = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(tokens.shapeSm)
                            .background(if (isSelected) primary.copy(alpha = 0.2f) else tokens.clearTint)
                            .border(1.dp, if (isSelected) primary else tokens.borderMid, tokens.shapeSm)
                            .clickable(role = Role.Tab) { selectedService = service; statusMessage = null }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (activeAccount?.isConnected != true) {
                Text(
                    text = "Paste your ${if (selectedService == data.profile.TrackerService.ANILIST) "AniList" else "MyAnimeList"} OAuth access token to sync:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.material3.OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    placeholder = { Text("Access token", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                PanelButton(
                    text = if (isBusy) "Connecting..." else "Connect",
                    variant = if (isIncognito) ButtonVariant.OUTLINE else ButtonVariant.PRIMARY,
                    onClick = {
                        if (isIncognito) {
                            statusMessage = "Paused while Incognito mode is active."
                        } else if (!isBusy) {
                            isBusy = true
                            scope.launchSafe(
                                tag = "TrackModalSheet",
                                onError = { err ->
                                    isBusy = false
                                    statusMessage = err.message ?: "Connection failed"
                                }
                            ) {
                                try {
                                    val res = trackerRepository.connectWithToken(selectedService, tokenInput)
                                    statusMessage = res.fold(
                                        onSuccess = { "Connected as ${it.username ?: "User"}" },
                                        onFailure = { it.message ?: "Connection failed" }
                                    )
                                } finally {
                                    isBusy = false
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text(
                    text = "Connected as ${activeAccount.username ?: "User"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                val binding = currentBinding
                if (binding == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        PanelButton(
                            text = if (isBusy) "..." else "Search",
                            onClick = {
                                if (!isBusy) {
                                    isBusy = true
                                    scope.launchSafe(
                                        tag = "TrackModalSheet",
                                        onError = { err ->
                                            isBusy = false
                                            statusMessage = err.message ?: "Search failed"
                                        }
                                    ) {
                                        try {
                                            val res = trackerRepository.searchMedia(selectedService, searchQuery)
                                            res.onSuccess { searchResults = it }
                                                .onFailure { statusMessage = it.message }
                                        } finally {
                                            isBusy = false
                                        }
                                    }
                                }
                            }
                        )
                    }

                    searchResults.take(4).forEach { result ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.clearTint)
                                .border(1.dp, tokens.borderMid, RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) {
                                    if (isIncognito) {
                                        statusMessage = "Paused while Incognito mode is active."
                                        return@clickable
                                    }
                                    val newBinding = data.tracker.TrackBinding(
                                        mangaUrl = manga.url,
                                        service = selectedService,
                                        remoteId = result.remoteId,
                                        remoteTitle = result.title,
                                        lastChapterRead = latestReadChapterNumber,
                                        totalChapters = result.totalChapters
                                    )
                                    trackerRepository.saveBinding(newBinding)
                                    currentBinding = newBinding
                                    searchResults = emptyList()
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = result.title,
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bind",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Text(
                        text = binding.remoteTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chapters: ${binding.lastChapterRead}${binding.totalChapters?.let { " / $it" } ?: ""}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        PanelButton(
                            text = "Use Read ($latestReadChapterNumber)",
                            variant = ButtonVariant.OUTLINE,
                            onClick = {
                                currentBinding = binding.copy(lastChapterRead = latestReadChapterNumber)
                            }
                        )
                    }
                    PanelButton(
                        text = if (isBusy) "Syncing..." else "Sync Progress",
                        variant = if (isIncognito) ButtonVariant.OUTLINE else ButtonVariant.PRIMARY,
                        onClick = {
                            if (isIncognito) {
                                statusMessage = "Paused while Incognito mode is active."
                            } else if (!isBusy) {
                                isBusy = true
                                scope.launchSafe(
                                    tag = "TrackModalSheet",
                                    onError = { err ->
                                        isBusy = false
                                        statusMessage = err.message ?: "Sync failed"
                                    }
                                ) {
                                    try {
                                        val res = trackerRepository.syncProgress(binding)
                                        statusMessage = res.fold(
                                            onSuccess = {
                                                currentBinding = it
                                                "Synced chapter ${it.lastChapterRead}"
                                            },
                                            onFailure = { it.message ?: "Sync failed" }
                                        )
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
