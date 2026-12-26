package ui.screens.library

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ui.components.PanelCircleIconButton
import ui.theme.CapsuleShape
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import ui.theme.TextPrimary
import ui.theme.TextSecondary
import ui.theme.TextTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryFilterSheet(
    filter: LibraryFilter,
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onApply: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    var draftFilter by remember(filter, isVisible) { mutableStateOf(filter) }
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val tokens = ui.theme.LocalGlassTokens.current

    core.platform.PlatformBackHandler(enabled = isVisible) {
        onDismiss()
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it })
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .heightIn(max = 620.dp)
                        .clip(sheetShape)
                        .background(tokens.sheetTint)
                        .border(1.dp, GlassBorderStrong, sheetShape)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(top = 10.dp, bottom = 16.dp)
                    ) {
                        // Top drag handle indicator
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .size(width = 38.dp, height = 4.dp)
                                .clip(CapsuleShape)
                                .background(tokens.subtextOnGlass.copy(alpha = 0.25f))
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Header Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = null,
                                    tint = tokens.textOnGlass,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Filter & Sort",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (draftFilter.activeFilterCount > 0) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${draftFilter.activeFilterCount}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (draftFilter.isActive) {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(tokens.shapeSm)
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                            .clickable(role = androidx.compose.ui.semantics.Role.Button) { draftFilter = LibraryFilter() }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.RestartAlt,
                                                contentDescription = null,
                                                tint = TextSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Reset",
                                                color = TextSecondary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                PanelCircleIconButton(
                                    icon = Icons.Default.Close,
                                    contentDescription = "Close",
                                    size = 34.dp,
                                    iconSize = 16.dp,
                                    onClick = onDismiss
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(
                            color = GlassBorder,
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        // Scrollable filter options
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Column {
                                Spacer(modifier = Modifier.height(6.dp))
                                // SECTION 1: Sort By & Direction
                                FilterSectionHeader(title = "Sort By")
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    LibrarySort.entries.forEach { sortOption ->
                                        FilterChoiceChip(
                                            label = sortOption.label,
                                            isSelected = draftFilter.sortBy == sortOption,
                                            onClick = {
                                                draftFilter = draftFilter.copy(sortBy = sortOption)
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChoiceChip(
                                        label = if (draftFilter.sortBy == LibrarySort.TITLE) "A → Z" else "Ascending",
                                        isSelected = draftFilter.sortAscending,
                                        icon = Icons.Default.ArrowUpward,
                                        onClick = { draftFilter = draftFilter.copy(sortAscending = true) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChoiceChip(
                                        label = if (draftFilter.sortBy == LibrarySort.TITLE) "Z → A" else "Descending",
                                        isSelected = !draftFilter.sortAscending,
                                        icon = Icons.Default.ArrowDownward,
                                        onClick = { draftFilter = draftFilter.copy(sortAscending = false) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Column {
                                // SECTION 2: Publication Status
                                FilterSectionHeader(title = "Status")
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    MangaStatusFilter.entries.forEach { statusOption ->
                                        FilterChoiceChip(
                                            label = statusOption.label,
                                            isSelected = draftFilter.status == statusOption,
                                            onClick = { draftFilter = draftFilter.copy(status = statusOption) }
                                        )
                                    }
                                }
                            }

                            Column {
                                // SECTION 3: Content Format
                                FilterSectionHeader(title = "Format")
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ContentTypeFilter.entries.forEach { typeOption ->
                                        FilterChoiceChip(
                                            label = typeOption.label,
                                            isSelected = draftFilter.contentType == typeOption,
                                            onClick = { draftFilter = draftFilter.copy(contentType = typeOption) }
                                        )
                                    }
                                }
                            }

                            Column {
                                // SECTION 4: Reading Progress
                                FilterSectionHeader(title = "Reading Progress")
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    ReadStatusFilter.entries.forEach { readOption ->
                                        FilterChoiceChip(
                                            label = readOption.label,
                                            isSelected = draftFilter.readStatus == readOption,
                                            onClick = { draftFilter = draftFilter.copy(readStatus = readOption) }
                                        )
                                    }
                                }
                            }

                            Column {
                                // SECTION 5: Offline Downloaded Only
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                        .toggleable(
                                            value = draftFilter.downloadedOnly,
                                            role = androidx.compose.ui.semantics.Role.Switch,
                                            onValueChange = {
                                                draftFilter = draftFilter.copy(downloadedOnly = it)
                                            }
                                        )
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Downloaded Only",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Show titles with downloaded chapters",
                                            fontSize = 11.sp,
                                            color = TextSecondary
                                        )
                                    }
                                    Switch(
                                        checked = draftFilter.downloadedOnly,
                                        onCheckedChange = null,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                                            uncheckedThumbColor = tokens.subtextOnGlass,
                                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                // SECTION 6: Bookmarked Chapters Only
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                        .toggleable(
                                            value = draftFilter.bookmarkedOnly,
                                            role = androidx.compose.ui.semantics.Role.Switch,
                                            onValueChange = {
                                                draftFilter = draftFilter.copy(bookmarkedOnly = it)
                                            }
                                        )
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Bookmarked Chapters",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Show titles with bookmarked chapters",
                                            fontSize = 11.sp,
                                            color = TextSecondary
                                        )
                                    }
                                    Switch(
                                        checked = draftFilter.bookmarkedOnly,
                                        onCheckedChange = null,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                                            uncheckedThumbColor = tokens.subtextOnGlass,
                                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Bottom Action Button: Apply Filter
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(tokens.shapeSm)
                                .background(MaterialTheme.colorScheme.primary)
                                .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                    onApply(draftFilter)
                                    onDismiss()
                                }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (draftFilter.isActive) "Apply Filters (${draftFilter.activeFilterCount})" else "Apply",
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = TextSecondary
    )
}

@Composable
fun FilterChoiceChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val tokens = ui.theme.LocalGlassTokens.current
    val shape = tokens.shapeSm
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else tokens.textOnGlass
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else GlassBorder

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(shape)
            .background(backgroundColor)
            .border(1.dp, borderColor, shape)
            .clickable(role = androidx.compose.ui.semantics.Role.Checkbox, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                color = contentColor,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ActiveFilterPillRow(
    filter: LibraryFilter,
    onUpdateFilter: (LibraryFilter) -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!filter.isActive) return
    val tokens = ui.theme.LocalGlassTokens.current

    androidx.compose.foundation.lazy.LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (filter.status != MangaStatusFilter.ALL) {
            item(key = "filter_status") {
                ActiveFilterChip(
                    label = filter.status.label,
                    onDismiss = { onUpdateFilter(filter.copy(status = MangaStatusFilter.ALL)) }
                )
            }
        }

        if (filter.contentType != ContentTypeFilter.ALL) {
            item(key = "filter_content") {
                ActiveFilterChip(
                    label = filter.contentType.label,
                    onDismiss = { onUpdateFilter(filter.copy(contentType = ContentTypeFilter.ALL)) }
                )
            }
        }

        if (filter.readStatus != ReadStatusFilter.ALL) {
            item(key = "filter_read") {
                ActiveFilterChip(
                    label = filter.readStatus.label,
                    onDismiss = { onUpdateFilter(filter.copy(readStatus = ReadStatusFilter.ALL)) }
                )
            }
        }

        if (filter.downloadedOnly) {
            item(key = "filter_downloaded") {
                ActiveFilterChip(
                    label = "Downloaded",
                    onDismiss = { onUpdateFilter(filter.copy(downloadedOnly = false)) }
                )
            }
        }

        if (filter.bookmarkedOnly) {
            item(key = "filter_bookmarked") {
                ActiveFilterChip(
                    label = "Bookmarked",
                    onDismiss = { onUpdateFilter(filter.copy(bookmarkedOnly = false)) }
                )
            }
        }

        if (filter.sortBy != LibrarySort.TITLE || !filter.sortAscending) {
            item(key = "filter_sort") {
                val dirLabel = if (filter.sortAscending) "Asc" else "Desc"
                ActiveFilterChip(
                    label = "${filter.sortBy.label} ($dirLabel)",
                    onDismiss = { onUpdateFilter(filter.copy(sortBy = LibrarySort.TITLE, sortAscending = true)) }
                )
            }
        }

        item(key = "filter_clear_all") {
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(tokens.shapeSm)
                    .background(tokens.destructiveTint)
                    .border(1.dp, tokens.destructiveBorder, tokens.shapeSm)
                    .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onResetAll)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Clear All",
                    color = tokens.destructiveContent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ActiveFilterChip(
    label: String,
    onDismiss: () -> Unit
) {
    val tokens = ui.theme.LocalGlassTokens.current
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(tokens.shapeSm)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .border(1.dp, GlassBorder, tokens.shapeSm)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onDismiss)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = tokens.textOnGlass,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove $label filter",
                tint = tokens.subtextOnGlass,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}
