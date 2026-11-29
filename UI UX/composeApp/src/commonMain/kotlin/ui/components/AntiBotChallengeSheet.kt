package ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import core.extensions.js.AntiBotChallengeRequest
import core.extensions.js.AntiBotResolutionResult
import core.webview.ChallengeWebView
import kotlinx.coroutines.delay
import ui.theme.GlassBorder
import ui.theme.TextPrimary
import ui.theme.TextSecondary

/**
 * Modal sheet presenting an interactive anti-bot / Cloudflare Turnstile challenge.
 * Embeds the platform [ChallengeWebView] to let users verify without leaving Dokuha,
 * automatically capturing clearance cookies and resuming suspended scraper coroutines.
 */
@Composable
fun AntiBotChallengeSheet(
    challenge: AntiBotChallengeRequest?,
    modifier: Modifier = Modifier
) {
    if (challenge == null) return

    AntiBotChallengeSheetContent(
        challenge = challenge,
        modifier = modifier
    )
}

@Composable
internal fun AntiBotChallengeSheetContent(
    challenge: AntiBotChallengeRequest,
    modifier: Modifier = Modifier,
    webViewContent: @Composable (
        url: String,
        userAgent: String,
        onChallengeResolved: (cookies: Map<String, String>, userAgent: String) -> Unit,
        onError: (String) -> Unit,
        onCookiesChanged: (Map<String, String>) -> Unit
    ) -> Unit = { url, userAgent, onChallengeResolved, onError, onCookiesChanged ->
        ChallengeWebView(
            url = url,
            userAgent = userAgent,
            onChallengeResolved = onChallengeResolved,
            onError = onError,
            onCookiesChanged = onCookiesChanged,
            modifier = Modifier.fillMaxSize()
        )
    }
) {
    key(challenge.id) {
        var isSettled by remember(challenge.id) { mutableStateOf(false) }
        var currentCookies by remember(challenge.id) { mutableStateOf<Map<String, String>>(emptyMap()) }
        var currentUa by remember(challenge.id) { mutableStateOf(challenge.userAgent) }
        var errorMessage by remember(challenge.id) { mutableStateOf<String?>(null) }
        var retryNonce by remember(challenge.id) { mutableIntStateOf(0) }
        var isInitialLoading by remember(challenge.id) { mutableStateOf(true) }

        LaunchedEffect(challenge.id, retryNonce) {
            isInitialLoading = true
            delay(1500L)
            isInitialLoading = false
        }

        fun completeOnce(result: AntiBotResolutionResult) {
            if (isSettled) return
            isSettled = true
            challenge.onCompleted(result)
        }

        fun dismissOnce() {
            if (isSettled) return
            isSettled = true
            challenge.onDismiss()
        }

        Dialog(
            onDismissRequest = { dismissOnce() },
            properties = DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            val sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .statusBarsPadding(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .fillMaxHeight(0.88f)
                        .clip(sheetShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, GlassBorder, sheetShape)
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(20.dp)
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val primaryColor = MaterialTheme.colorScheme.primary
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(primaryColor.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = primaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Security Verification",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.semantics { heading() }
                                )
                                Text(
                                    text = challenge.domain,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = { dismissOnce() },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Cancel",
                                tint = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "The source host requires a human verification check to proceed. Please complete the challenge below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Embedded Multiplatform Challenge WebView
                    val webContainerShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(webContainerShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, GlassBorder, webContainerShape)
                    ) {
                        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                            key(challenge.id, retryNonce) {
                                webViewContent(
                                    challenge.url,
                                    challenge.userAgent,
                                    { cookies, userAgent ->
                                        currentCookies = cookies
                                        currentUa = userAgent
                                        isInitialLoading = false
                                        errorMessage = null
                                        completeOnce(
                                            AntiBotResolutionResult(
                                                success = true,
                                                cookies = cookies,
                                                userAgent = userAgent
                                            )
                                        )
                                    },
                                    { msg ->
                                        isInitialLoading = false
                                        errorMessage = msg.ifBlank { "Unable to load verification challenge." }
                                    },
                                    { cookies ->
                                        isInitialLoading = false
                                        currentCookies = cookies
                                    }
                                )
                            }
                        }

                        if (isInitialLoading && errorMessage == null) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.TopCenter),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        val currentError = errorMessage
                        if (currentError != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = currentError,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = {
                                            errorMessage = null
                                            currentCookies = emptyMap()
                                            retryNonce++
                                        },
                                        modifier = Modifier.defaultMinSize(minWidth = 96.dp, minHeight = 48.dp)
                                    ) {
                                        Text(
                                            text = "Retry",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { dismissOnce() },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val canVerify = currentCookies.isNotEmpty() && !isSettled
                        Button(
                            onClick = {
                                if (currentCookies.isNotEmpty()) {
                                    completeOnce(
                                        AntiBotResolutionResult(
                                            success = true,
                                            cookies = currentCookies,
                                            userAgent = currentUa
                                        )
                                    )
                                }
                            },
                            enabled = canVerify,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(
                                text = "I'm Verified",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
