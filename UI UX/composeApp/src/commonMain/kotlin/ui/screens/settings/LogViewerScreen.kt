package ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.logging.AppLogger
import core.logging.LogEntry
import core.logging.LogLevel
import ui.components.GlassCollapsingTopBar
import ui.theme.BadgeRed
import ui.theme.LocalGlassTokens

class LogViewerScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val logs by AppLogger.logs.collectAsState()
        LogViewerScreenContent(
            logs = logs,
            onBack = { navigator.pop() },
            onShareLogs = {
                if (logs.isNotEmpty()) {
                    AppLogger.shareLogs()
                }
            },
            onClearLogs = { AppLogger.clear() }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogViewerScreenContent(
    logs: List<LogEntry>,
    onBack: () -> Unit,
    onShareLogs: () -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilterName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedFilter = selectedFilterName?.let { name -> LogLevel.entries.firstOrNull { it.name == name } }
    val listState = rememberLazyListState()
    val tokens = LocalGlassTokens.current

    val filteredLogs = remember(logs, searchQuery, selectedFilter) {
        logs.filter { entry ->
            val matchesSearch = if (searchQuery.isBlank()) true else {
                entry.tag.contains(searchQuery, ignoreCase = true) ||
                    entry.message.contains(searchQuery, ignoreCase = true)
            }
            val matchesLevel = when (selectedFilter) {
                null -> true
                LogLevel.ERROR -> entry.level == LogLevel.ERROR
                LogLevel.WARN -> entry.level == LogLevel.WARN || entry.level == LogLevel.ERROR
                else -> entry.level == selectedFilter
            }
            matchesSearch && matchesLevel
        }
    }

    val scrollOffset = listState.firstVisibleItemScrollOffset.toFloat() + (listState.firstVisibleItemIndex * 120f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(top = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header / Search Bar
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            "Filter logs by tag or keyword...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = tokens.borderMid,
                        focusedContainerColor = tokens.regularTint,
                        unfocusedContainerColor = tokens.regularTint
                    ),
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Filter Chips and Action Buttons (FlowRow prevents 320dp + 2x font overflow)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = { selectedFilterName = null },
                            label = { Text("All", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        FilterChip(
                            selected = selectedFilter == LogLevel.WARN,
                            onClick = { selectedFilterName = if (selectedFilter == LogLevel.WARN) null else LogLevel.WARN.name },
                            label = { Text("Warn+", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFD97706).copy(alpha = 0.2f),
                                selectedLabelColor = Color(0xFFD97706),
                                labelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        FilterChip(
                            selected = selectedFilter == LogLevel.ERROR,
                            onClick = { selectedFilterName = if (selectedFilter == LogLevel.ERROR) null else LogLevel.ERROR.name },
                            label = { Text("Errors", fontSize = 11.sp, maxLines = 1, softWrap = false) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BadgeRed.copy(alpha = 0.2f),
                                selectedLabelColor = BadgeRed,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }

                    Row {
                        IconButton(
                            onClick = onShareLogs,
                            enabled = logs.isNotEmpty(),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "Export Logs",
                                tint = if (logs.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onClearLogs,
                            enabled = logs.isNotEmpty(),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = "Clear Logs",
                                tint = if (logs.isNotEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Log List
            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (logs.isEmpty()) "No logs recorded yet" else "No matching logs",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(
                        items = filteredLogs,
                        key = { index, entry -> "${index}_${entry.timestamp}_${entry.level}_${entry.tag}" }
                    ) { _, entry ->
                        val levelColor = when (entry.level) {
                            LogLevel.ERROR -> Color(0xFFDC2626)
                            LogLevel.WARN -> Color(0xFFD97706)
                            LogLevel.INFO -> Color(0xFF059669)
                            LogLevel.DEBUG -> MaterialTheme.colorScheme.onSurfaceVariant
                            LogLevel.VERBOSE -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tokens.regularTint, RoundedCornerShape(8.dp))
                                .border(1.dp, tokens.borderMid, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "[${entry.level.name}] ${entry.tag}",
                                color = levelColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = entry.message,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            if (entry.throwable != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = entry.throwable,
                                    color = Color(0xFFDC2626),
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }
        }

        GlassCollapsingTopBar(
            title = "Diagnostic Logs",
            onBack = onBack,
            scrollOffset = scrollOffset
        )
    }
}
