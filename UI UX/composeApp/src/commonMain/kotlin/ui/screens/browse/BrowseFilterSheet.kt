package ui.screens.browse

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import core.platform.PlatformBackHandler
import core.source.AvailableBrowseGenres
import core.source.BrowseFilters
import core.source.BrowseSortOrder
import core.source.MangaStatus
import ui.components.PanelCircleIconButton
import ui.components.glass.GlassSegmentedControl
import ui.glass.PanelGlassState
import ui.glass.glassPress
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import ui.theme.LocalGlassTokens
import ui.theme.TextPrimary
import ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrowseFilterBottomSheet(
    visible: Boolean,
    currentFilters: BrowseFilters,
    glassState: PanelGlassState,
    onApplyFilters: (BrowseFilters) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tempSortBy by remember(currentFilters, visible) { mutableStateOf(currentFilters.sortBy) }
    var tempStatus by remember(currentFilters, visible) { mutableStateOf(currentFilters.status) }
    var tempIsNovel by remember(currentFilters, visible) { mutableStateOf(currentFilters.isNovel) }
    var tempGenres by remember(currentFilters, visible) { mutableStateOf(currentFilters.genres) }

    val sortOptions = listOf(
        BrowseSortOrder.POPULARITY,
        BrowseSortOrder.LATEST,
        BrowseSortOrder.ALPHABETICAL
    )

    val statusOptions = listOf(null, MangaStatus.ONGOING, MangaStatus.COMPLETED)
    val statusLabels = listOf("All", "Ongoing", "Completed")

    val typeOptions = listOf(null, false, true)
    val tokens = LocalGlassTokens.current

    PlatformBackHandler(enabled = visible, onBack = onDismiss)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )

            AnimatedVisibility(
                visible = visible,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .heightIn(max = 620.dp)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .clip(sheetShape)
                        .background(tokens.sheetTint)
                        .border(1.dp, tokens.borderMid, sheetShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { /* Intercept clicks */ }
                        )
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Sheet Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Filter & Sort",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Refine catalog search results",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            PanelCircleIconButton(
                                icon = Icons.Default.Close,
                                size = 48.dp,
                                iconSize = 20.dp,
                                backgroundColor = tokens.clearTint,
                                borderColor = tokens.borderMid,
                                contentDescription = "Close",
                                onClick = onDismiss
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // SECTION 1: Sort By
                        Text(
                            text = "SORT BY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        GlassSegmentedControl(
                            options = sortOptions,
                            selected = tempSortBy,
                            onSelect = { tempSortBy = it },
                            labelOf = { it.displayName },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // SECTION 2: Status
                        Text(
                            text = "STATUS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        GlassSegmentedControl(
                            options = statusOptions,
                            selected = tempStatus,
                            onSelect = { tempStatus = it },
                            labelOf = { status ->
                                when (status) {
                                    null -> "All"
                                    MangaStatus.ONGOING -> "Ongoing"
                                    MangaStatus.COMPLETED -> "Completed"
                                    else -> status.name
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // SECTION 3: Content Format
                        Text(
                            text = "FORMAT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        GlassSegmentedControl(
                            options = typeOptions,
                            selected = tempIsNovel,
                            onSelect = { tempIsNovel = it },
                            labelOf = { isNovel ->
                                when (isNovel) {
                                    null -> "All"
                                    false -> "Manga"
                                    true -> "Novels"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // SECTION 4: Genres Multi-Select
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "GENRES (${tempGenres.size} selected)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (tempGenres.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .clip(RoundedCornerShape(tokens.radiusSm))
                                        .clickable(role = Role.Button) { tempGenres = emptySet() }
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Clear",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AvailableBrowseGenres.forEach { genre ->
                                val isSelected = tempGenres.contains(genre)
                                val chipInteraction = remember { MutableInteractionSource() }

                                val chipShape = RoundedCornerShape(tokens.radiusSm)

                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(chipShape)
                                        .glassPress(chipInteraction)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            else tokens.clearTint
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else tokens.borderMid,
                                            shape = chipShape
                                        )
                                        .clickable(
                                            interactionSource = chipInteraction,
                                            indication = null,
                                            role = Role.Checkbox,
                                            onClick = {
                                                tempGenres = if (isSelected) {
                                                    tempGenres - genre
                                                } else {
                                                    tempGenres + genre
                                                }
                                            }
                                        )
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = genre,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(28.dp))

                        // SECTION 5: Bottom Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Reset Button
                            val buttonShape = RoundedCornerShape(tokens.radiusMd)
                            val resetInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(buttonShape)
                                    .glassPress(resetInteraction)
                                    .background(tokens.clearTint)
                                    .border(1.dp, tokens.borderMid, buttonShape)
                                    .clickable(
                                        interactionSource = resetInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            tempSortBy = BrowseSortOrder.POPULARITY
                                            tempStatus = null
                                            tempIsNovel = null
                                            tempGenres = emptySet()
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Reset",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Apply Button
                            val applyInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .weight(1.5f)
                                    .heightIn(min = 48.dp)
                                    .clip(buttonShape)
                                    .glassPress(applyInteraction)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .clickable(
                                        interactionSource = applyInteraction,
                                        indication = null,
                                        role = Role.Button,
                                        onClick = {
                                            onApplyFilters(
                                                BrowseFilters(
                                                    genres = tempGenres,
                                                    status = tempStatus,
                                                    isNovel = tempIsNovel,
                                                    sortBy = tempSortBy
                                                )
                                            )
                                            onDismiss()
                                        }
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Apply Filters",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}
