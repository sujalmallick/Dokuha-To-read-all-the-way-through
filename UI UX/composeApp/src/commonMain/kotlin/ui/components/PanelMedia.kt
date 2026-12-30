package ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import coil3.request.crossfade
import core.extensions.js.CloudflareChallengeHeuristics
import ui.theme.GlassBorderStrong
import ui.theme.LocalGlassTokens

/**
 * Extracts the `scheme://host[:port]` origin from an HTTP/HTTPS URL for safe `Referer` headers.
 */
internal fun extractHttpOrigin(rawUrl: String?): String? {
    val trimmed = rawUrl?.trim().orEmpty()
    val schemeEnd = trimmed.indexOf("://")
    val scheme = if (schemeEnd > 0) trimmed.substring(0, schemeEnd).lowercase() else ""
    val host = if (scheme == "http" || scheme == "https") {
        trimmed.substring(schemeEnd + 3)
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .trim()
    } else {
        ""
    }
    return if (host.isNotBlank() && host.none { it.isWhitespace() || it == '@' }) {
        "$scheme://$host"
    } else {
        null
    }
}

/**
 * Builds a Coil [ImageRequest] with the app's configured reader `User-Agent` and an optional
 * `Referer` header derived from [refererBaseUrl] or [imageUrl].
 */
@Composable
internal fun rememberPanelImageRequest(
    imageUrl: String,
    refererBaseUrl: String? = null
): ImageRequest {
    val context = LocalPlatformContext.current
    val userAgent = CloudflareChallengeHeuristics.defaultReaderUserAgent()
    val referer = remember(refererBaseUrl, imageUrl) {
        extractHttpOrigin(refererBaseUrl) ?: extractHttpOrigin(imageUrl)
    }
    return remember(context, imageUrl, userAgent, referer) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .crossfade(true)
            .apply {
                val headers = NetworkHeaders.Builder().apply {
                    add("User-Agent", userAgent)
                    if (referer != null) {
                        add("Referer", referer)
                    }
                }.build()
                httpHeaders(headers)
            }
            .build()
    }
}

/**
 * Shared glass-framed source/extension icon with a monogram fallback.
 * Sends the configured `User-Agent` and derived `Referer` so Cloudflare-fronted icons load reliably.
 */
@Composable
fun PanelSourceAvatar(
    name: String,
    iconUrl: String?,
    accentColor: Color,
    modifier: Modifier = Modifier,
    baseUrl: String? = null,
    size: Dp = 42.dp,
    shape: Shape = RoundedCornerShape(12.dp),
    monogramChars: Int = 1,
    uppercaseMonogram: Boolean = false,
    monogramFontSize: TextUnit = if (monogramChars > 1) 15.sp else 18.sp,
    useThemeTopBorderHighlight: Boolean = false
) {
    val tokens = LocalGlassTokens.current
    val monogram = remember(name, monogramChars, uppercaseMonogram) {
        val raw = name.take(monogramChars.coerceAtLeast(1))
        if (uppercaseMonogram) raw.uppercase() else raw
    }
    val topBorderColor = when {
        useThemeTopBorderHighlight -> tokens.borderHighlightTopLeft
        tokens.isDark -> Color.White.copy(alpha = 0.35f)
        else -> GlassBorderStrong
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(
                        accentColor.copy(alpha = 0.22f),
                        accentColor.copy(alpha = 0.08f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        topBorderColor,
                        accentColor.copy(alpha = 0.30f)
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = monogram,
            color = accentColor,
            fontSize = monogramFontSize,
            fontWeight = FontWeight.Bold
        )
        if (!iconUrl.isNullOrBlank()) {
            val iconRequest = rememberPanelImageRequest(
                imageUrl = iconUrl,
                refererBaseUrl = baseUrl
            )
            AsyncImage(
                model = iconRequest,
                contentDescription = "$name icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Shared cover image loader with consistent gradient fallback, crossfade, and `User-Agent`/`Referer` headers.
 */
@Composable
fun PanelCoverImage(
    imageUrl: String?,
    title: String,
    modifier: Modifier = Modifier,
    refererBaseUrl: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    shape: Shape = RoundedCornerShape(12.dp),
    placeholderColors: List<Color>? = null
) {
    val tokens = LocalGlassTokens.current
    val fallbackBrush = remember(placeholderColors, tokens.isDark) {
        val colors = placeholderColors ?: if (tokens.isDark) {
            listOf(Color(0xFF232530), Color(0xFF15161E))
        } else {
            listOf(Color(0xFFE5E7EB), Color(0xFFD1D5DB))
        }
        Brush.verticalGradient(colors)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fallbackBrush),
        contentAlignment = Alignment.Center
    ) {
        if (!imageUrl.isNullOrBlank()) {
            val request = rememberPanelImageRequest(
                imageUrl = imageUrl,
                refererBaseUrl = refererBaseUrl
            )
            AsyncImage(
                model = request,
                contentDescription = title,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
