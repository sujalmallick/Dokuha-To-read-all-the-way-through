package ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import core.platform.hapticLongClickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import ui.theme.PanelAccentColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import data.profile.UserProfile
import ui.components.ProfileAvatarContent
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import core.source.SourceChapter
import core.source.SourceManga
import data.mock.LibraryMangaStats
import org.jetbrains.compose.resources.stringResource
import panelreader.composeapp.generated.resources.Res
import panelreader.composeapp.generated.resources.library_action_mark_read
import panelreader.composeapp.generated.resources.library_action_move_category
import panelreader.composeapp.generated.resources.library_action_open
import panelreader.composeapp.generated.resources.library_action_remove
import panelreader.composeapp.generated.resources.library_more_actions_a11y
import panelreader.composeapp.generated.resources.library_profile_a11y
import panelreader.composeapp.generated.resources.library_read_cta
import ui.components.rememberCoverImageRequest
import ui.components.glass.GlassBackdropHint
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.GlassQuality
import ui.glass.GlassSurfaceContext
import ui.glass.PanelGlassState
import ui.theme.CapsuleShape
import ui.theme.StatusOngoingGreen
import kotlin.math.roundToInt
import ui.theme.LocalGlassTokens

internal fun computeTitleInitials(title: String): String {
    val words = title.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return "?"
    if (words.size == 1) return words[0].take(1).uppercase()
    return (words[0].take(1) + words[1].take(1)).uppercase()
}

@Composable
internal fun LibraryCoverArt(
    title: String,
    thumbnailUrl: String?,
    shape: Shape,
    modifier: Modifier = Modifier,
    initialsSize: TextUnit = 18.sp
) {
    val hasValidUrl = !thumbnailUrl.isNullOrBlank() && (
        thumbnailUrl.startsWith("http://", ignoreCase = true) ||
            thumbnailUrl.startsWith("https://", ignoreCase = true) ||
            thumbnailUrl.startsWith("file:", ignoreCase = true)
        )
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
        contentAlignment = Alignment.Center
    ) {
        if (hasValidUrl) {
            AsyncImage(
                model = rememberCoverImageRequest(thumbnailUrl, widthPx = 280, heightPx = 380),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = computeTitleInitials(title),
                style = MaterialTheme.typography.titleMedium,
                fontSize = initialsSize,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun LibraryV2HeaderRow(
    categories: List<String>,
    selectedCategory: String,
    onOpenProfile: () -> Unit,
    onCategorySelected: (String) -> Unit,
    onEditCategoriesClick: () -> Unit,
    modifier: Modifier = Modifier,
    userProfile: UserProfile? = null,
    glassState: PanelGlassState? = null
) {
    val tokens = LocalGlassTokens.current
    val profileA11y = stringResource(Res.string.library_profile_a11y)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenProfile)
                .semantics { contentDescription = profileA11y },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (userProfile != null) {
                    ProfileAvatarContent(
                        profile = userProfile,
                        initialsFontSize = 15.sp,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        LazyRow(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    val fadePx = 28.dp.toPx().coerceAtMost(size.width * 0.25f)
                    if (fadePx > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Black, Color.Transparent),
                                startX = size.width - fadePx,
                                endX = size.width
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(categories, key = { it }) { catName ->
                val isSelected = catName == selectedCategory
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CapsuleShape)
                            .background(MaterialTheme.colorScheme.onSurface)
                            .clickable(role = Role.Tab) { onCategorySelected(catName) }
                            .semantics { selected = true }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = catName,
                            color = MaterialTheme.colorScheme.surface,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                } else {
                    GlassSurface(
                        shape = CapsuleShape,
                        style = GlassStyle.CLEAR,
                        context = GlassSurfaceContext.STANDARD,
                        glassState = glassState,
                        isHoveredOrFocused = true,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CapsuleShape)
                            .clickable(role = Role.Tab) { onCategorySelected(catName) }
                            .semantics { selected = false }
                    ) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = catName,
                                color = tokens.textOnGlass,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            item(key = "edit_categories_chip") {
                val chipShape = RoundedCornerShape(12.dp)
                GlassSurface(
                    shape = chipShape,
                    style = GlassStyle.CLEAR,
                    context = GlassSurfaceContext.STANDARD,
                    glassState = glassState,
                    isHoveredOrFocused = true,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 40.dp)
                        .clip(chipShape)
                        .clickable(role = Role.Button, onClick = onEditCategoriesClick)
                        .semantics { contentDescription = "Manage categories" }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = tokens.textOnGlass,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LibraryV2GreetingRow(
    greetingText: String,
    subtitleText: String,
    hasActiveFilter: Boolean,
    isSearchActive: Boolean,
    onOpenFilter: () -> Unit,
    onEnterSelection: () -> Unit,
    onToggleSearch: () -> Unit,
    onUpdateFiltered: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    glassState: PanelGlassState? = null
) {
    val fontScale = LocalDensity.current.fontScale
    var overflowExpanded by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val collapseToOverflow = maxWidth <= 360.dp || fontScale >= 1.5f

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = greetingText,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (collapseToOverflow) {
                Box {
                    LibraryRoundedIconButton(
                        icon = Icons.Default.MoreVert,
                        contentDescription = stringResource(Res.string.library_more_actions_a11y),
                        glassState = glassState,
                        onClick = { overflowExpanded = true }
                    )
                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Filter library") },
                            leadingIcon = { Icon(Icons.Default.FilterList, contentDescription = null) },
                            onClick = {
                                overflowExpanded = false
                                onOpenFilter()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Select titles") },
                            leadingIcon = { Icon(Icons.Default.Checklist, contentDescription = null) },
                            onClick = {
                                overflowExpanded = false
                                onEnterSelection()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isSearchActive) "Close search" else "Search library") },
                            leadingIcon = {
                                Icon(
                                    if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                overflowExpanded = false
                                onToggleSearch()
                            }
                        )
                        if (onUpdateFiltered != null) {
                            DropdownMenuItem(
                                text = { Text("Update filtered") },
                                leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                                onClick = {
                                    overflowExpanded = false
                                    onUpdateFiltered()
                                }
                            )
                        }
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        LibraryRoundedIconButton(
                            icon = Icons.Default.FilterList,
                            contentDescription = "Filter library",
                            glassState = glassState,
                            onClick = onOpenFilter
                        )
                        if (hasActiveFilter) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                            )
                        }
                    }
                    LibraryRoundedIconButton(
                        icon = Icons.Default.Checklist,
                        contentDescription = "Select titles",
                        glassState = glassState,
                        onClick = onEnterSelection
                    )
                    LibraryRoundedIconButton(
                        icon = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = if (isSearchActive) "Close search" else "Search library",
                        glassState = glassState,
                        onClick = onToggleSearch
                    )
                    if (onUpdateFiltered != null && (hasActiveFilter || isSearchActive)) {
                        LibraryRoundedIconButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = "Update filtered titles",
                            glassState = glassState,
                            onClick = onUpdateFiltered
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LibraryRoundedIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalGlassTokens.current.textOnGlass,
    glassState: PanelGlassState? = null
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            shape = shape,
            style = GlassStyle.CLEAR,
            context = GlassSurfaceContext.STANDARD,
            glassState = glassState,
            isHoveredOrFocused = true,
            modifier = Modifier.size(38.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
internal fun LibraryV2CarouselCard(
    manga: SourceManga,
    chapter: SourceChapter,
    unreadCount: Int?,
    showUnreadBadge: Boolean,
    onResume: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coverShape = RoundedCornerShape(16.dp)
    val badgeShape = RoundedCornerShape(10.dp)
    val chapterLabel = chapter.name.takeIf { it.isNotBlank() }
        ?: chapter.chapterNumber.takeIf { it >= 0f }?.let { "Ch. ${it.toInt()}" }
    val formatLabel = if (manga.isNovel) "Novel" else "Manga"
    val subtitle = listOfNotNull(chapterLabel, formatLabel).joinToString(" · ")

    Column(
        modifier = modifier
            .width(124.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.75f)
                .clip(coverShape)
        ) {
            LibraryCoverArt(
                title = manga.title,
                thumbnailUrl = manga.thumbnailUrl,
                shape = coverShape,
                initialsSize = 24.sp,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .defaultMinSize(minWidth = 36.dp, minHeight = 36.dp)
                    .clip(badgeShape)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, badgeShape)
                    .clickable(role = Role.Button, onClick = onResume)
                    .semantics { contentDescription = "Resume ${manga.title}" },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (showUnreadBadge && unreadCount != null && unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Text(
                text = manga.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        if (subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LibraryV2HeroCard(
    manga: SourceManga,
    chapter: SourceChapter,
    stats: LibraryMangaStats?,
    isIncognito: Boolean,
    isFavorite: Boolean = true,
    onToggleFavorite: (() -> Unit)? = null,
    onAssignCategory: () -> Unit,
    onOpen: () -> Unit,
    onMarkRead: () -> Unit,
    onRemove: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
    glassState: PanelGlassState? = null
) {
    val tokens = LocalGlassTokens.current
    val cardShape = RoundedCornerShape(22.dp)
    val chapterLabel = chapter.name.takeIf { it.isNotBlank() }
        ?: chapter.chapterNumber.takeIf { it >= 0f }?.let { "Chapter ${it.toInt()}" }
    val remainingCount = if (stats != null && stats.totalChapters > 0) {
        (stats.totalChapters - stats.readChapters).coerceAtLeast(0)
    } else null
    val subtitleLine = listOfNotNull(
        chapterLabel,
        remainingCount?.takeIf { it > 0 }?.let { "$it left" }
    ).joinToString(" · ")

    var menuExpanded by remember { mutableStateOf(false) }

    GlassSurface(
        shape = cardShape,
        style = GlassStyle.CLEAR,
        context = GlassSurfaceContext.STANDARD,
        backdropHint = GlassBackdropHint.OVER_BRIGHT_ART,
        glassState = glassState,
        isHoveredOrFocused = true,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(role = Role.Button, onClick = onOpen)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
        ) {
            val compactHero = maxWidth < 330.dp
            val coverWidth = if (compactHero) 72.dp else 88.dp
            val coverHeight = if (compactHero) 98.dp else 118.dp
            val innerPadding = if (compactHero) 12.dp else 16.dp
            val rowSpacing = if (compactHero) 12.dp else 16.dp

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(innerPadding),
                verticalAlignment = Alignment.Top
            ) {
                LibraryCoverArt(
                    title = manga.title,
                    thumbnailUrl = manga.thumbnailUrl,
                    shape = RoundedCornerShape(14.dp),
                    initialsSize = if (compactHero) 22.sp else 26.sp,
                    modifier = Modifier.size(width = coverWidth, height = coverHeight)
                )

                Spacer(modifier = Modifier.width(rowSpacing))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = coverHeight),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = manga.title,
                            style = if (compactHero) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.textOnGlass,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitleLine.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subtitleLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.subtextOnGlass,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onToggleFavorite != null) {
                                LibraryRoundedIconButton(
                                    icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = if (isFavorite) "Remove ${manga.title} from favorites" else "Add ${manga.title} to favorites",
                                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else tokens.subtextOnGlass,
                                    onClick = onToggleFavorite
                                )
                            }
                            Box {
                                LibraryRoundedIconButton(
                                    icon = Icons.Default.MoreHoriz,
                                    contentDescription = "More options for ${manga.title}",
                                    onClick = { menuExpanded = true }
                                )
                                LibraryItemOverflowMenu(
                                    expanded = menuExpanded,
                                    isIncognito = isIncognito,
                                    isFavorite = isFavorite,
                                    onDismiss = { menuExpanded = false },
                                    onOpen = onOpen,
                                    onToggleFavorite = onToggleFavorite,
                                    onMoveToCategory = onAssignCategory,
                                    onMarkRead = onMarkRead,
                                    onRemove = onRemove
                                )
                            }
                        }

                        // Clean rounded Read button
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minWidth = if (compactHero) 76.dp else 88.dp, minHeight = 44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)),
                                    role = Role.Button,
                                    onClick = onResume
                                )
                                .padding(horizontal = if (compactHero) 12.dp else 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(Res.string.library_read_cta),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryV2ListRow(
    manga: SourceManga,
    stats: LibraryMangaStats?,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    showUnreadBadge: Boolean,
    isIncognito: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpen: () -> Unit,
    onMoveToCategory: () -> Unit,
    onMarkRead: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val unread = if (stats != null) (stats.totalChapters - stats.readChapters).coerceAtLeast(0) else null
    val subtitle = when {
        stats != null && stats.totalChapters > 0 && stats.readChapters > 0 ->
            "${stats.readChapters}/${stats.totalChapters} ch"
        stats != null && stats.totalChapters > 0 ->
            "${stats.totalChapters} ch"
        else -> manga.author?.takeIf { it.isNotBlank() }.orEmpty()
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .hapticLongClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LibraryCoverArt(
            title = manga.title,
            thumbnailUrl = manga.thumbnailUrl,
            shape = RoundedCornerShape(10.dp),
            initialsSize = 16.sp,
            modifier = Modifier.size(48.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = manga.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textOnGlass,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.subtextOnGlass,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (showUnreadBadge && unread != null && unread > 0 && !isSelectionMode) {
            Box(
                modifier = Modifier
                    .padding(end = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = unread.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        width = 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        } else {
            Box {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = { menuExpanded = true })
                        .semantics { contentDescription = "More options for ${manga.title}" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = null,
                        tint = tokens.subtextOnGlass,
                        modifier = Modifier.size(20.dp)
                    )
                }
                LibraryItemOverflowMenu(
                    expanded = menuExpanded,
                    isIncognito = isIncognito,
                    onDismiss = { menuExpanded = false },
                    onOpen = onOpen,
                    onMoveToCategory = onMoveToCategory,
                    onMarkRead = onMarkRead,
                    onRemove = onRemove
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryV2GridCard(
    manga: SourceManga,
    stats: LibraryMangaStats?,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    showUnreadBadge: Boolean,
    isIncognito: Boolean,
    isFavorite: Boolean = true,
    onToggleFavorite: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onOpen: () -> Unit,
    onMoveToCategory: () -> Unit,
    onMarkRead: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val cardShape = RoundedCornerShape(16.dp)
    var menuExpanded by remember { mutableStateOf(false) }

    val unreadCount = if (stats != null && stats.totalChapters > 0) {
        (stats.totalChapters - stats.readChapters).coerceAtLeast(0)
    } else null
    val progressFraction = if (stats != null && stats.totalChapters > 0 && stats.readChapters > 0) {
        (stats.readChapters.toFloat() / stats.totalChapters.toFloat()).coerceIn(0f, 1f)
    } else null
    val readPercent = if (stats != null && stats.totalChapters > 0 && stats.readChapters > 0) {
        ((stats.readChapters * 100f) / stats.totalChapters.toFloat()).roundToInt().coerceIn(1, 100)
    } else null
    val chapterLine = when {
        stats != null && stats.readChapters > 0 && stats.totalChapters > 0 ->
            "Ch. ${stats.readChapters} / ${stats.totalChapters}"
        stats != null && stats.readChapters > 0 ->
            "Ch. ${stats.readChapters}"
        stats != null && stats.totalChapters > 0 ->
            "${stats.totalChapters} ch"
        else -> ""
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .hapticLongClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(cardShape)
                .then(
                    if (isSelected) {
                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, cardShape)
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, cardShape)
                    }
                )
        ) {
            LibraryCoverArt(
                title = manga.title,
                thumbnailUrl = manga.thumbnailUrl,
                shape = cardShape,
                initialsSize = 30.sp,
                modifier = Modifier.fillMaxSize()
            )

            // Unread badge or Selection checkmark (top-left)
            if (isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            } else if (showUnreadBadge && unreadCount != null && unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = unreadCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (!isSelectionMode && readPercent != null && readPercent > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth((readPercent / 100f).coerceIn(0.02f, 1f))
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }

            // Overflow menu button (top-right)
            if (!isSelectionMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.84f))
                            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = { menuExpanded = true })
                            .semantics { contentDescription = "More options for ${manga.title}" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    LibraryItemOverflowMenu(
                        expanded = menuExpanded,
                        isIncognito = isIncognito,
                        isFavorite = isFavorite,
                        onDismiss = { menuExpanded = false },
                        onOpen = onOpen,
                        onToggleFavorite = onToggleFavorite,
                        onMoveToCategory = onMoveToCategory,
                        onMarkRead = onMarkRead,
                        onRemove = onRemove
                    )
                }
            }

            // Reading progress bar along bottom edge of cover (only when progress > 0)
            if (progressFraction != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(7.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .padding(bottom = 4.dp)
        ) {
            Text(
                text = manga.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.textOnGlass,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (chapterLine.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = chapterLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.subtextOnGlass,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun LibraryItemOverflowMenu(
    expanded: Boolean,
    isIncognito: Boolean,
    isFavorite: Boolean = true,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    onMoveToCategory: () -> Unit,
    onMarkRead: () -> Unit,
    onRemove: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.library_action_open)) },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
            onClick = {
                onDismiss()
                onOpen()
            }
        )
        if (onToggleFavorite != null) {
            DropdownMenuItem(
                text = { Text(if (isFavorite) "Remove from Favorites" else "Add to Favorites") },
                leadingIcon = {
                    Icon(
                        if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = {
                    onDismiss()
                    onToggleFavorite()
                }
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.library_action_move_category)) },
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.DriveFileMove, contentDescription = null) },
            onClick = {
                onDismiss()
                onMoveToCategory()
            }
        )
        DropdownMenuItem(
            text = {
                Text(
                    if (isIncognito) {
                        "${stringResource(Res.string.library_action_mark_read)} (Incognito)"
                    } else {
                        stringResource(Res.string.library_action_mark_read)
                    }
                )
            },
            leadingIcon = { Icon(Icons.Default.DoneAll, contentDescription = null) },
            onClick = {
                onDismiss()
                onMarkRead()
            }
        )
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(Res.string.library_action_remove),
                    color = MaterialTheme.colorScheme.error
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            onClick = {
                onDismiss()
                onRemove()
            }
        )
    }
}

@Composable
internal fun LibraryV2SkeletonCard(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    GlassSurface(
        shape = shape,
        style = GlassStyle.REGULAR,
        context = GlassSurfaceContext.STANDARD,
        forcedQuality = GlassQuality.BALANCED,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            repeat(3) { idx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.32f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        )
                    }
                }
                if (idx < 2) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        thickness = 0.5.dp
                    )
                }
            }
        }
    }
}
