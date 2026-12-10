package core.webview

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.interop.UIKitView
import core.extensions.js.CloudflareChallengeHeuristics
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.readValue
import platform.CoreGraphics.CGRectZero
import platform.Foundation.NSError
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKHTTPCookieStore
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebpagePreferences
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.NSObject

/**
 * Native iOS implementation of [ChallengeWebView] embedding WebKit's [WKWebView] via Compose's [UIKitView].
 *
 * Observes page lifecycle events and cookies via [WKHTTPCookieStore] to detect Cloudflare Turnstile
 * clearance (`cf_clearance`) or successful navigation through challenges, reporting extracted cookies
 * back to the Kotlin Multiplatform networking layer.
 */
@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun ChallengeWebView(
    url: String,
    userAgent: String,
    onChallengeResolved: (cookies: Map<String, String>, userAgent: String) -> Unit,
    onError: (String) -> Unit,
    onCookiesChanged: ((Map<String, String>) -> Unit)?,
    modifier: Modifier
) {
    var hasResolved by remember(url) { mutableStateOf(false) }
    val latestUserAgent by rememberUpdatedState(userAgent)
    val latestOnResolved by rememberUpdatedState(onChallengeResolved)
    val latestOnError by rememberUpdatedState(onError)
    val latestOnCookiesChanged by rememberUpdatedState(onCookiesChanged)
    val lastLoadedUrlRef = remember { arrayOfNulls<String>(1) }
    val targetHost = remember(url) { CloudflareChallengeHeuristics.extractValidatedHttpHost(url) }

    if (targetHost == null) {
        LaunchedEffect(url) {
            latestOnError("Invalid or disallowed challenge URL")
        }
        return
    }

    val cookieStore = remember {
        WKWebsiteDataStore.defaultDataStore().httpCookieStore
    }

    val delegate = remember(url, targetHost) {
        object : NSObject(), WKNavigationDelegateProtocol {

            private fun checkClearance(webView: WKWebView, isPageFinished: Boolean) {
                if (hasResolved) return
                val currentUrl = webView.URL?.absoluteString ?: url
                val currentHost = CloudflareChallengeHeuristics.extractValidatedHttpHost(currentUrl) ?: targetHost

                cookieStore.getAllCookies { cookies ->
                    if (hasResolved) return@getAllCookies
                    val cookieList = cookies?.filterIsInstance<NSHTTPCookie>() ?: emptyList()
                    val cookieMap = cookieList
                        .filter {
                            CloudflareChallengeHeuristics.cookieMatchesTargetHost(it.domain, targetHost) ||
                                CloudflareChallengeHeuristics.cookieMatchesTargetHost(it.domain, currentHost)
                        }
                        .associate { it.name to it.value }

                    if (cookieMap.isNotEmpty()) {
                        latestOnCookiesChanged?.invoke(cookieMap)
                    }

                    val currentTitle = webView.title ?: ""

                    if (CloudflareChallengeHeuristics.isChallengeResolved(
                            title = currentTitle,
                            currentUrl = currentUrl,
                            cookies = cookieMap,
                            isPageFinished = isPageFinished
                        )
                    ) {
                        hasResolved = true
                        webView.evaluateJavaScript("navigator.userAgent") { uaResult, _ ->
                            val resolvedUa = CloudflareChallengeHeuristics.resolveIosUserAgent(
                                requestedUserAgent = latestUserAgent,
                                webViewUserAgent = uaResult?.toString() ?: webView.customUserAgent
                            )
                            latestOnResolved(cookieMap, resolvedUa)
                        }
                    }
                }
            }

            @ObjCSignatureOverride
            @Suppress("CONFLICTING_OVERLOADS")
            override fun webView(
                webView: WKWebView,
                decidePolicyForNavigationAction: WKNavigationAction,
                decisionHandler: (WKNavigationActionPolicy) -> Unit
            ) {
                decisionHandler(evaluateChallengeNavigationPolicy(decidePolicyForNavigationAction))
            }

            @ObjCSignatureOverride
            @Suppress("CONFLICTING_OVERLOADS")
            override fun webView(
                webView: WKWebView,
                decidePolicyForNavigationAction: WKNavigationAction,
                decisionHandler: (WKNavigationActionPolicy) -> Unit
            ) {
                val candidate = decidePolicyForNavigationAction.request.URL?.absoluteString
                val isSubframeBlank = decidePolicyForNavigationAction.targetFrame?.mainFrame == false &&
                    candidate == "about:blank"
                val allowed = isSubframeBlank || (
                    candidate != null &&
                        CloudflareChallengeHeuristics.extractValidatedHttpHost(candidate) != null
                    )
                decisionHandler(
                    if (allowed) {
                        WKNavigationActionPolicy.WKNavigationActionPolicyAllow
                    } else {
                        WKNavigationActionPolicy.WKNavigationActionPolicyCancel
                    }
                )
            }

            @ObjCSignatureOverride
            @Suppress("CONFLICTING_OVERLOADS")
            override fun webView(webView: WKWebView, didStartProvisionalNavigation: WKNavigation?) {
                checkClearance(webView, isPageFinished = false)
            }

            @ObjCSignatureOverride
            @Suppress("CONFLICTING_OVERLOADS")
            override fun webView(webView: WKWebView, didCommitNavigation: WKNavigation?) {
                checkClearance(webView, isPageFinished = false)
            }

            @ObjCSignatureOverride
            @Suppress("CONFLICTING_OVERLOADS")
            override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
                checkClearance(webView, isPageFinished = true)
            }

            @ObjCSignatureOverride
            @Suppress("CONFLICTING_OVERLOADS")
            override fun webView(
                webView: WKWebView,
                didFailNavigation: WKNavigation?,
                withError: NSError
            ) {
                if (withError.code == -999L) return
                latestOnError(withError.localizedDescription ?: "Navigation failed")
            }

            @ObjCSignatureOverride
            @Suppress("CONFLICTING_OVERLOADS")
            override fun webView(
                webView: WKWebView,
                didFailProvisionalNavigation: WKNavigation?,
                withError: NSError
            ) {
                if (withError.code == -999L) return
                latestOnError(withError.localizedDescription ?: "Provisional navigation failed")
            }
        }
    }

    UIKitView(
        factory = {
            val config = WKWebViewConfiguration().apply {
                defaultWebpagePreferences = WKWebpagePreferences().apply {
                    allowsContentJavaScript = true
                }
                websiteDataStore = WKWebsiteDataStore.defaultDataStore()
            }

            WKWebView(frame = CGRectZero.readValue(), configuration = config).apply {
                navigationDelegate = delegate
                lastLoadedUrlRef[0] = url
                loadChallengeRequest(this, url, latestUserAgent, latestOnError)
            }
        },
        modifier = modifier.fillMaxSize(),
        update = { webView ->
            webView.navigationDelegate = delegate
            if (lastLoadedUrlRef[0] != url) {
                lastLoadedUrlRef[0] = url
                webView.stopLoading()
                loadChallengeRequest(webView, url, latestUserAgent, latestOnError)
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.navigationDelegate = null
        }
    )
}

@OptIn(ExperimentalForeignApi::class)
private fun loadChallengeRequest(
    webView: WKWebView,
    targetUrl: String,
    requestedUa: String,
    onParseError: (String) -> Unit
) {
    if (CloudflareChallengeHeuristics.isCompatibleIosUserAgent(requestedUa)) {
        webView.customUserAgent = requestedUa
    }
    val requestUrl = NSURL.URLWithString(targetUrl) ?: NSURL(string = targetUrl)
    if (requestUrl != null) {
        webView.loadRequest(NSURLRequest.requestWithURL(requestUrl))
    } else {
        onParseError("Unable to parse challenge URL")
    }
}
