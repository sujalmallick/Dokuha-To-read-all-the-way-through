package core.webview

import core.extensions.js.CloudflareChallengeHeuristics
import kotlinx.cinterop.ExperimentalForeignApi
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy

/**
 * Evaluates a WebKit navigation action against Dokuha's outbound HTTP(S) host policy.
 * Allows `about:blank` / `about:srcdoc` inside subframes (used by Cloudflare Turnstile widgets)
 * while blocking disallowed schemes (`file:`, `javascript:`, `data:`, custom schemes) and
 * private/loopback hosts.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun evaluateChallengeNavigationPolicy(
    navigationAction: WKNavigationAction
): WKNavigationActionPolicy {
    val navUrl = navigationAction.request.URL?.absoluteString
    val isMainFrame = navigationAction.targetFrame?.isMainFrame() ?: true
    val isSafeSubframeBlank = !isMainFrame &&
        navUrl != null &&
        (navUrl == "about:blank" || navUrl.startsWith("about:srcdoc"))

    val allowed = !navUrl.isNullOrBlank() && (
        isSafeSubframeBlank ||
            CloudflareChallengeHeuristics.extractValidatedHttpHost(navUrl) != null
        )

    return if (allowed) {
        WKNavigationActionPolicy.WKNavigationActionPolicyAllow
    } else {
        WKNavigationActionPolicy.WKNavigationActionPolicyCancel
    }
}
