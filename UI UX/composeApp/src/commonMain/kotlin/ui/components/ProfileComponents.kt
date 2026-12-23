package ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import data.profile.DayReadingActivity
import data.profile.ReadingStats
import data.profile.TrackerAccount
import data.profile.UserProfile
import org.jetbrains.compose.ui.tooling.preview.Preview
import ui.theme.BottomSheetShape
import ui.theme.LocalGlassTokens
import ui.theme.PanelTheme

/**
 * Large avatar (initials on solid color, no gradient) with a circular glass edit button.
 */
@Composable
fun ProfileHeader(
    profile: UserProfile,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar with edit badge (30dp visual circle, 48dp touch target)
        Box(
            modifier = Modifier.size(92.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            // Avatar circle (initials or pixel-art sprite)
            ProfileAvatarContent(
                profile = profile,
                initialsFontSize = 28.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(76.dp)
                    .clip(CircleShape)
                    .border(2.dp, tokens.borderMid, CircleShape)
            )

            // Compact edit badge anchored cleanly on the bottom-right edge with a full 48dp tap target
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = androidx.compose.ui.semantics.Role.Button,
                        onClick = onEditClick
                    )
                    .semantics { contentDescription = "Edit Profile" },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.name,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = profile.memberSince,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Stats displayed as a plain row of 3 numbers with small labels beneath.
 * (Chapters read, Titles, Hours). No cards, no pills, no icons per stat.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileStatsRow(
    stats: ReadingStats,
    modifier: Modifier = Modifier
) {
    val dividerColor = LocalGlassTokens.current.borderMid
    val isLargeFont = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f
    if (isLargeFont) {
        FlowRow(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatItem(value = stats.chaptersRead.toString(), label = "Chapters read")
            StatItem(value = stats.titlesCount.toString(), label = "Titles")
            StatItem(value = "${stats.hoursRead.toInt()}h", label = "Hours")
        }
    } else {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem(
                value = stats.chaptersRead.toString(),
                label = "Chapters read"
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(dividerColor)
            )
            StatItem(
                value = stats.titlesCount.toString(),
                label = "Titles"
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(30.dp)
                    .background(dividerColor)
            )
            StatItem(
                value = "${stats.hoursRead.toInt()}h",
                label = "Hours"
            )
        }
    }
}

@Composable
fun StatItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Flat weekly reading activity bar chart drawn in Canvas.
 * Single accent color, value label only on selected bar, no glow, no gradient fill.
 */
@Composable
fun ActivityBarChart(
    weeklyActivity: List<DayReadingActivity>,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    var selectedIndex by remember(weeklyActivity.size) {
        mutableIntStateOf((weeklyActivity.size - 1).coerceAtLeast(0))
    } // default Today selected

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        val selectedActivity = weeklyActivity.getOrNull(selectedIndex)
        val weeklyTotal = weeklyActivity.sumOf { it.minutes }
        val isLargeFont = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.5f
        if (isLargeFont) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "WEEKLY READING",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selectedActivity != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${selectedActivity.minutes}m · ${weeklyTotal}m/wk",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WEEKLY READING",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (selectedActivity != null) {
                    Text(
                        text = "${selectedActivity.minutes}m · ${weeklyTotal}m/wk",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Canvas Flat Bar Chart
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(weeklyActivity) {
                        detectTapGestures { offset ->
                            if (weeklyActivity.isEmpty() || size.width <= 0) return@detectTapGestures
                            val barSlotWidth = size.width.toFloat() / weeklyActivity.size
                            val tappedIndex = (offset.x / barSlotWidth).toInt().coerceIn(0, weeklyActivity.size - 1)
                            selectedIndex = tappedIndex
                        }
                    }
            ) {
                if (weeklyActivity.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas
                val maxMinutes = weeklyActivity.maxOfOrNull { it.minutes }?.coerceAtLeast(60) ?: 120
                val barWidth = 24.dp.toPx()
                val totalWidth = size.width
                val slotWidth = totalWidth / weeklyActivity.size
                val chartHeight = (size.height - 24.dp.toPx()).coerceAtLeast(0f)

                weeklyActivity.forEachIndexed { index, activity ->
                    val isSelected = index == selectedIndex
                    val barHeight = (activity.minutes.toFloat() / maxMinutes) * chartHeight
                    val x = index * slotWidth + (slotWidth - barWidth) / 2
                    val y = chartHeight - barHeight

                    // Flat bar (single accent color, slightly dimmer when not selected)
                    val barColor = if (isSelected) accentColor else accentColor.copy(alpha = 0.35f)

                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(x, y),
                        size = Size(barWidth, barHeight.coerceAtLeast(4.dp.toPx())),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }
        }

        // Days labels row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            weeklyActivity.forEachIndexed { index, activity ->
                val isSelected = index == selectedIndex
                Text(
                    text = activity.dayLabel,
                    fontSize = if (isLargeFont) 10.sp else 12.sp,
                    maxLines = 1,
                    softWrap = false,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Service tracker row: service name, secondary text, and plain accent text button ("Connect" / "Disconnect").
 * No status badge.
 */
@Composable
fun TrackerRow(
    tracker: TrackerAccount,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tracker.service.displayName,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (tracker.isConnected) {
                    tracker.username?.takeIf { it.isNotBlank() }?.let { "Connected as $it" } ?: "Connected"
                } else {
                    "Not connected"
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (tracker.isConnected) "Disconnect" else "Connect",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Edit profile modal sheet: Name field and avatar solid color choice only.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProfileSheet(
    profile: UserProfile,
    onSave: (String, Long) -> Unit,
    onDismiss: () -> Unit,
    onSaveWithAvatar: ((String, Long, String) -> Unit)? = null
) {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var selectedColor by rememberSaveable { mutableStateOf(profile.avatarColorHex) }
    var selectedAvatarId by rememberSaveable { mutableStateOf(profile.avatarId) }
    val tokens = LocalGlassTokens.current

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val colorOptions = listOf(
        0xFF007AFF, // Electric Blue
        0xFFA855F7, // Amethyst
        0xFFEF4444, // Ruby
        0xFF10B981, // Emerald
        0xFFF59E0B, // Amber
        0xFF3B82F6  // Cobalt
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = BottomSheetShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Edit Profile",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Name field
            val primaryColor = MaterialTheme.colorScheme.primary
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Display Name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedBorderColor = primaryColor,
                    unfocusedBorderColor = tokens.borderMid,
                    focusedLabelColor = primaryColor,
                    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Avatar Color",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Avatar Color choices (48dp touch targets + FlowRow for 320dp)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                colorOptions.forEachIndexed { index, colorHex ->
                    val isSelected = selectedColor == colorHex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics { contentDescription = "Avatar color ${index + 1}" }
                            .clickable(role = Role.Button) { selectedColor = colorHex },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(colorHex))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else tokens.borderMid,
                                    shape = CircleShape
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Avatar Style",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PixelAvatarPreset.entries.forEach { preset ->
                    val isSelected = selectedAvatarId == preset.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { selectedAvatarId = preset.id }
                            .padding(4.dp)
                    ) {
                        ProfileAvatarContent(
                            profile = profile.copy(
                                name = name.trim().ifEmpty { profile.name },
                                avatarColorHex = selectedColor,
                                avatarId = preset.id
                            ),
                            initialsFontSize = 18.sp,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else tokens.borderMid,
                                    shape = CircleShape
                                )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = preset.label,
                            fontSize = 10.sp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancel",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) {
                            val cleanName = name.trim().ifEmpty { profile.name }
                            if (onSaveWithAvatar != null) {
                                onSaveWithAvatar(cleanName, selectedColor, selectedAvatarId)
                            } else {
                                onSave(cleanName, selectedColor)
                            }
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Save",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Preview
@Composable
fun ProfileComponentsPreview() {
    PanelTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            ProfileHeader(
                profile = UserProfile(),
                onEditClick = {}
            )
            ProfileStatsRow(stats = ReadingStats())
        }
    }
}
