package ui.screens.profile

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import core.platform.PlatformBackHandler
import core.platform.currentTimeMillis
import data.mock.PanelRepository
import data.profile.DayReadingActivity
import data.profile.LibrarySummary
import data.profile.ProfileRepository
import data.profile.ProfileStatsCalculator
import data.profile.ReadingInsights
import data.profile.ReadingStats
import data.profile.TrackerAccount
import data.profile.UserProfile
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.koinInject
import ui.components.ActivityBarChart
import ui.components.EditProfileSheet
import ui.components.GlassCollapsingTopBar
import ui.components.ProfileHeader
import ui.components.ProfileStatsRow
import ui.components.StatItem
import ui.components.TrackerRow
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.GlassQuality
import ui.glass.GlassSurfaceContext
import ui.glass.glassSource
import ui.glass.rememberPanelGlassState
import ui.theme.LocalGlassTokens
import ui.theme.PanelTheme

class ProfileScreen : Screen {

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val repository: ProfileRepository = koinInject()
        val panelRepository: PanelRepository = koinInject()

        val profile by repository.profile.collectAsState()
        val repoStats by repository.stats.collectAsState()
        val repoWeekly by repository.weeklyActivity.collectAsState()
        val trackers by repository.trackers.collectAsState()
        val repoSummary by repository.librarySummary.collectAsState()

        val libraryItems by panelRepository.getLibrary("All").collectAsState(initial = emptyList())
        val libraryStats by panelRepository.getLibraryStats().collectAsState(initial = emptyMap())
        val historyGroups by panelRepository.getHistory().collectAsState(initial = emptyList())

        val computedStats = remember(libraryItems, libraryStats, repoStats) {
            if (libraryItems.isNotEmpty() || libraryStats.isNotEmpty()) {
                ProfileStatsCalculator.computeReadingStats(libraryItems, libraryStats)
            } else {
                repoStats
            }
        }
        val computedSummary = remember(libraryItems, libraryStats, repoSummary) {
            if (libraryItems.isNotEmpty() || libraryStats.isNotEmpty()) {
                ProfileStatsCalculator.computeLibrarySummary(libraryItems, libraryStats)
            } else {
                repoSummary
            }
        }
        val computedWeekly = remember(historyGroups, repoWeekly) {
            if (historyGroups.isNotEmpty()) {
                ProfileStatsCalculator.computeWeeklyActivity(historyGroups, currentTimeMillis())
            } else {
                repoWeekly
            }
        }
        val computedInsights = remember(historyGroups) {
            if (historyGroups.isNotEmpty()) {
                ProfileStatsCalculator.computeReadingInsights(historyGroups, currentTimeMillis())
            } else {
                null
            }
        }

        ProfileScreenContent(
            profile = profile,
            stats = computedStats,
            weeklyActivity = computedWeekly,
            trackers = trackers,
            librarySummary = computedSummary,
            readingInsights = computedInsights,
            onBack = { navigator.pop() },
            onUpdateProfile = { name, colorHex ->
                repository.updateProfile(name, colorHex)
            },
            onUpdateProfileWithAvatar = { name, colorHex, avatarId ->
                repository.updateProfile(name, colorHex, avatarId)
            },
            onToggleTracker = { service ->
                repository.toggleTrackerConnection(service)
            }
        )
    }
}

@Composable
fun ProfileScreenContent(
    profile: UserProfile,
    stats: ReadingStats,
    weeklyActivity: List<DayReadingActivity>,
    trackers: List<TrackerAccount>,
    librarySummary: LibrarySummary,
    onBack: () -> Unit,
    onUpdateProfile: (String, Long) -> Unit,
    onToggleTracker: (data.profile.TrackerService) -> Unit,
    modifier: Modifier = Modifier,
    readingInsights: ReadingInsights? = null,
    onUpdateProfileWithAvatar: ((String, Long, String) -> Unit)? = null
) {
    val scrollState = rememberLazyListState()
    val glassState = rememberPanelGlassState()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var isEditSheetVisible by rememberSaveable { mutableStateOf(false) }
    val tokens = LocalGlassTokens.current

    PlatformBackHandler(enabled = isEditSheetVisible) {
        isEditSheetVisible = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .fillMaxSize()
                .glassSource(glassState)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = statusBarTop + 64.dp, bottom = 48.dp)
        ) {
            // Profile Header (Avatar + Name + Tenure + Glass Edit Button)
            item {
                Box(modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                    ProfileHeader(
                        profile = profile,
                        onEditClick = { isEditSheetVisible = true }
                    )
                }
            }

            val hasAnyProfileData = stats.chaptersRead > 0 ||
                stats.titlesCount > 0 ||
                stats.hoursRead > 0f ||
                weeklyActivity.isNotEmpty() ||
                trackers.isNotEmpty() ||
                librarySummary.readingCount > 0 ||
                librarySummary.completedCount > 0 ||
                librarySummary.planToReadCount > 0

            if (!hasAnyProfileData) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(tokens.regularTint)
                            .border(1.dp, tokens.borderMid, RoundedCornerShape(18.dp))
                            .padding(18.dp)
                    ) {
                        Column {
                            Text(
                                text = "Reading Stats & Trackers",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Your local reading history and library summary stay private on this device. Cross-device tracker sync will appear here in a future update.",
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // Reading Stats Row (Chapters Read, Titles, Hours)
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        style = GlassStyle.REGULAR,
                        context = GlassSurfaceContext.STANDARD,
                        forcedQuality = GlassQuality.BALANCED,
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        ProfileStatsRow(stats = stats)
                    }
                }

                // Weekly Reading Activity Bar Chart
                if (weeklyActivity.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(14.dp))
                        GlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            style = GlassStyle.REGULAR,
                            context = GlassSurfaceContext.STANDARD,
                            forcedQuality = GlassQuality.BALANCED,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            ActivityBarChart(
                                weeklyActivity = weeklyActivity,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                // Reading Insights (Streaks, 35-day Heatmap, Cross-Source Top Titles)
                if (readingInsights != null && readingInsights.activeDaysCount > 0) {
                    item {
                        Spacer(modifier = Modifier.height(14.dp))
                        GlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            style = GlassStyle.REGULAR,
                            context = GlassSurfaceContext.STANDARD,
                            forcedQuality = GlassQuality.BALANCED,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            ReadingInsightsCard(insights = readingInsights)
                        }
                    }
                }

                // Library Overview Breakdown
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        style = GlassStyle.REGULAR,
                        context = GlassSurfaceContext.STANDARD,
                        forcedQuality = GlassQuality.BALANCED,
                        modifier = Modifier
                            .widthIn(max = 680.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = "Library Overview",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            @OptIn(ExperimentalLayoutApi::class)
                            if (androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StatItem(value = librarySummary.readingCount.toString(), label = "Reading")
                                    StatItem(value = librarySummary.completedCount.toString(), label = "Completed")
                                    StatItem(value = librarySummary.planToReadCount.toString(), label = "Plan to Read")
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    StatItem(value = librarySummary.readingCount.toString(), label = "Reading")
                                    StatItem(value = librarySummary.completedCount.toString(), label = "Completed")
                                    StatItem(value = librarySummary.planToReadCount.toString(), label = "Plan to Read")
                                }
                            }
                        }
                    }
                }

                // Connected Trackers
                if (trackers.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(14.dp))
                        GlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            style = GlassStyle.REGULAR,
                            context = GlassSurfaceContext.STANDARD,
                            forcedQuality = GlassQuality.BALANCED,
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Trackers",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 14.dp,
                                        bottom = 4.dp
                                    )
                                )
                                trackers.forEachIndexed { idx, tracker ->
                                    TrackerRow(
                                        tracker = tracker,
                                        onToggle = { onToggleTracker(tracker.service) }
                                    )
                                    if (idx < trackers.lastIndex) {
                                        HorizontalDivider(
                                            color = tokens.borderMid.copy(alpha = 0.5f),
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Progressive Scroll-Edge Top Bar (Tachimanga / Aidoku style, no hard box)
        val scrollOffset = scrollState.firstVisibleItemScrollOffset.toFloat() +
            (scrollState.firstVisibleItemIndex * 100f)

        GlassCollapsingTopBar(
            title = profile.name,
            onBack = onBack,
            scrollOffset = scrollOffset,
            glassState = glassState
        )

        // Glass Edit Profile Sheet
        if (isEditSheetVisible) {
            EditProfileSheet(
                profile = profile,
                onSave = onUpdateProfile,
                onDismiss = { isEditSheetVisible = false },
                onSaveWithAvatar = onUpdateProfileWithAvatar
            )
        }
    }
}

@Composable
private fun ReadingInsightsCard(
    insights: ReadingInsights,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val emptyCell = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "READING INSIGHTS",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${insights.currentStreakDays}d streak · Best ${insights.longestStreakDays}d",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = primary
            )
        }

        if (insights.heatmap.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                insights.heatmap.chunked(7).forEach { weekRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        weekRow.forEach { day ->
                            val cellColor = when (day.level) {
                                0 -> emptyCell
                                1 -> primary.copy(alpha = 0.28f)
                                2 -> primary.copy(alpha = 0.50f)
                                3 -> primary.copy(alpha = 0.74f)
                                else -> primary
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(cellColor)
                                    .semantics {
                                        contentDescription = "${day.daysAgo} days ago: ${day.minutes} minutes"
                                    }
                            )
                        }
                        repeat(7 - weekRow.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (insights.topTitles.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Most Read",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                insights.topTitles.forEach { title ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title.displayTitle,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        val meta = if (title.sourceCount > 1) {
                            "${title.minutes}m · ${title.sourceCount} src"
                        } else {
                            "${title.minutes}m"
                        }
                        Text(
                            text = meta,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun ProfileScreenPreview() {
    PanelTheme {
        ProfileScreenContent(
            profile = UserProfile(),
            stats = ReadingStats(),
            weeklyActivity = listOf(
                DayReadingActivity("M", 45),
                DayReadingActivity("T", 90),
                DayReadingActivity("W", 30),
                DayReadingActivity("T", 120),
                DayReadingActivity("F", 60),
                DayReadingActivity("S", 150),
                DayReadingActivity("S", 85)
            ),
            trackers = listOf(
                TrackerAccount(data.profile.TrackerService.ANILIST, isConnected = true, username = "sujal_reads"),
                TrackerAccount(data.profile.TrackerService.MY_ANIME_LIST, isConnected = false)
            ),
            librarySummary = LibrarySummary(),
            onBack = {},
            onUpdateProfile = { _, _ -> },
            onToggleTracker = {}
        )
    }
}
