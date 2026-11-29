package ui.screens.extensions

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
import androidx.compose.ui.semantics.Role
import core.platform.PlatformBackHandler
import ui.theme.LocalGlassTokens
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import data.extension.ExtensionItem
import data.extension.ExtensionStatus
import data.extension.ExtensionTrustLevel
import ui.components.PanelCircleIconButton
import ui.components.glass.GlassStyle
import ui.components.glass.GlassSurface
import ui.glass.GlassSurfaceContext
import ui.theme.BottomSheetShape
import ui.theme.CapsuleShape
import ui.theme.GlassBorder
import ui.theme.GlassBorderStrong
import ui.theme.TextMuted
import ui.theme.TextPrimary
import ui.theme.TextSecondary
import ui.theme.TextTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtensionDetailSheet(
    extension: ExtensionItem?,
    isVisible: Boolean,
    onDismiss: () -> Unit,
    onInstall: (ExtensionItem) -> Unit,
    onUpdate: (ExtensionItem) -> Unit,
    onUninstall: (ExtensionItem) -> Unit,
    onClearCache: (ExtensionItem) -> Unit,
    onBrowse: ((ExtensionItem) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (extension == null) return

    val tokens = LocalGlassTokens.current
    val brandColor = Color(extension.iconColorHex)

    PlatformBackHandler(enabled = isVisible, onBack = onDismiss)

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.60f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
            AnimatedVisibility(
                visible = isVisible,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .heightIn(max = 600.dp)
                        .statusBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {} // Consume inner click
                        ),
                    shape = BottomSheetShape,
                    style = GlassStyle.SHEET,
                    context = GlassSurfaceContext.STANDARD
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 22.dp, vertical = 14.dp)
                    ) {
                        // Minimal Sheet Drag Handle
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .size(width = 36.dp, height = 4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(tokens.borderMid)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Header Bar: Minimal Avatar, Title + Version + Verified Badge, Close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Sleek avatar
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        brush = Brush.verticalGradient(
                                            listOf(
                                                brandColor.copy(alpha = 0.22f),
                                                brandColor.copy(alpha = 0.06f)
                                            )
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        brandColor.copy(alpha = 0.35f),
                                        RoundedCornerShape(13.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = extension.name.take(2).uppercase(),
                                    color = brandColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = extension.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    // Minimal Verified / Trust Indicator Pill
                                    when (extension.trustLevel) {
                                        ExtensionTrustLevel.OFFICIAL -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(CapsuleShape)
                                                    .background(Color(0xFF00DC64).copy(alpha = 0.12f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color(0xFF00DC64),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "Verified",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF00DC64)
                                                )
                                            }
                                        }
                                        ExtensionTrustLevel.COMMUNITY -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(CapsuleShape)
                                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Shield,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "Community",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        ExtensionTrustLevel.UNTRUSTED -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(CapsuleShape)
                                                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Security,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(11.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "Untrusted",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "v${extension.versionName} • ${extension.lang}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            PanelCircleIconButton(
                                icon = Icons.Default.Close,
                                contentDescription = "Close",
                                size = 48.dp,
                                iconSize = 18.dp,
                                backgroundColor = tokens.clearTint,
                                borderColor = tokens.borderMid,
                                onClick = onDismiss
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Scrollable Body
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                        ) {
                            // Description
                            if (extension.description.isNotBlank()) {
                                Text(
                                    text = extension.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                            }

                            // Minimal Grouped Specs Card (Apple / VisionOS style)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(tokens.clearTint)
                                    .border(1.dp, tokens.borderMid, RoundedCornerShape(16.dp))
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Column {
                                    // Row 1: Source Providers
                                    if (extension.sources.isNotEmpty()) {
                                        val sourcesText = extension.sources.joinToString(", ") { it.name }
                                        MinimalInfoRow(
                                            label = "Sources",
                                            value = sourcesText
                                        )
                                        HorizontalDivider(color = tokens.borderMid, thickness = 0.5.dp)
                                    }

                                    // Row 2: Whitelisted Host / Network
                                    val domainText = extension.networkDomains.firstOrNull() ?: extension.sources.firstOrNull()?.baseUrl?.substringAfter("://")?.substringBefore('/') ?: "None"
                                    MinimalInfoRow(
                                        label = "Host",
                                        value = domainText
                                    )
                                    HorizontalDivider(color = tokens.borderMid, thickness = 0.5.dp)

                                    // Row 3: Cache Storage
                                    val cacheMb = extension.cachedBytes / (1024 * 1024)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .padding(vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Storage",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 13.sp
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (cacheMb > 0) "$cacheMb MB" else "Zero cache",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 13.sp
                                            )
                                            if (cacheMb > 0) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable(role = Role.Button) { onClearCache(extension) }
                                                        .padding(horizontal = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "Clear",
                                                        color = MaterialTheme.colorScheme.error,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = tokens.borderMid, thickness = 0.5.dp)

                                    // Row 4: Package identifier (clean mono)
                                    MinimalInfoRow(
                                        label = "Package",
                                        value = extension.pkgName.substringAfterLast("."),
                                        subValue = extension.pkgName
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))
                        }

                        // Bottom Actions
                        when (extension.status) {
                            ExtensionStatus.UPDATE_AVAILABLE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PrimarySheetButton(
                                        text = "Update (${extension.updateVersion ?: ""})",
                                        backgroundColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onUpdate(extension) }
                                    )
                                    SecondarySheetButton(
                                        text = "Uninstall",
                                        modifier = Modifier.weight(0.6f),
                                        onClick = { onUninstall(extension) }
                                    )
                                }
                            }
                            ExtensionStatus.AVAILABLE -> {
                                PrimarySheetButton(
                                    text = "Install Extension",
                                    backgroundColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onInstall(extension) }
                                )
                            }
                            ExtensionStatus.INSTALLED -> {
                                if (onBrowse != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        PrimarySheetButton(
                                            text = "Browse Source",
                                            backgroundColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.weight(1f),
                                            onClick = { onBrowse(extension) }
                                        )
                                        SecondarySheetButton(
                                            text = "Uninstall",
                                            modifier = Modifier.weight(0.6f),
                                            onClick = { onUninstall(extension) }
                                        )
                                    }
                                } else {
                                    SecondarySheetButton(
                                        text = "Uninstall Extension",
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onUninstall(extension) }
                                    )
                                }
                            }
                            ExtensionStatus.INSTALLING -> {
                                PrimarySheetButton(
                                    text = "Installing ${(extension.installProgress * 100).toInt()}%...",
                                    backgroundColor = tokens.clearTint,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    enabled = false,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {}
                                )
                            }
                            ExtensionStatus.UNINSTALLING -> {
                                PrimarySheetButton(
                                    text = "Uninstalling...",
                                    backgroundColor = tokens.clearTint,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    enabled = false,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {}
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalInfoRow(
    label: String,
    value: String,
    subValue: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subValue.isNullOrBlank() && subValue != value) {
                Text(
                    text = subValue,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PrimarySheetButton(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SecondarySheetButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalGlassTokens.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.clearTint)
            .border(1.dp, tokens.borderMid, RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
