package io.panel.reader

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.transitions.FadeTransition
import cafe.adriel.voyager.transitions.SlideTransition
import core.di.appModule
import core.extensions.js.AntiBotChallengeManager
import data.settings.SettingsRepository
import org.koin.compose.KoinApplication
import org.koin.compose.KoinContext
import org.koin.compose.koinInject
import org.koin.mp.KoinPlatformTools
import org.koin.dsl.KoinAppDeclaration
import ui.components.AntiBotChallengeSheet
import ui.glass.LocalReduceGlass
import ui.screens.library.LibraryScreen
import ui.screens.maintab.MainTabScreen
import ui.screens.splash.SplashScreenContent
import ui.screens.welcome.WelcomeScreen
import coil3.compose.setSingletonImageLoaderFactory
import core.image.newPanelImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import ui.theme.PanelAccentColors
import ui.theme.PanelTheme

@Composable
fun PanelApp(
    appDeclaration: KoinAppDeclaration? = null
) {
    if (KoinPlatformTools.defaultContext().getOrNull() != null) {
        KoinContext {
            PanelAppRoot()
        }
    } else {
        KoinApplication(application = {
            appDeclaration?.invoke(this)
            modules(appModule)
        }) {
            PanelAppRoot()
        }
    }
}

@Composable
private fun InitSingletonImageLoader(koin: org.koin.core.Koin) {
    setSingletonImageLoaderFactory { context ->
        newPanelImageLoader(context, koin.get())
    }
}

internal fun prewarmStartupSingletons(koin: org.koin.core.Koin) {
    val getters = listOf(
        { koin.getOrNull<data.mock.PanelRepository>() },
        { koin.getOrNull<core.download.DownloadManager>() },
        { koin.getOrNull<data.download.DownloadManager>() },
        { koin.getOrNull<data.profile.ProfileRepository>() },
        { koin.getOrNull<data.tracker.TrackerRepository>() },
        { koin.getOrNull<data.library.CategoryRepository>() },
    )
    for (getter in getters) {
        try {
            getter()
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Failure-tolerant: individual screen/DI callers handle missing or failed singletons.
        }
    }
}

@OptIn(cafe.adriel.voyager.core.annotation.ExperimentalVoyagerApi::class)
@Composable
private fun PanelAppRoot() {
    val settingsRepository: SettingsRepository = koinInject()
    val koin = org.koin.compose.getKoin()
    InitSingletonImageLoader(koin)

    val themeMode by settingsRepository.themeMode.collectAsState()
    val accentIndex by settingsRepository.accentColorIndex.collectAsState()
    val reduceGlass by settingsRepository.reduceGlass.collectAsState()
    val glassQuality by settingsRepository.glassQuality.collectAsState()
    val reduceMotion by settingsRepository.reduceMotion.collectAsState()
    val hapticsEnabled by settingsRepository.hapticsEnabled.collectAsState()
    val isOnboarded by settingsRepository.isOnboardingCompleted.collectAsState()

    var showSplash by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                koin.getOrNull<io.panel.reader.db.PanelDatabase>()
            }.onFailure { if (it is kotlinx.coroutines.CancellationException) throw it }
            prewarmStartupSingletons(koin)
        }
    }

    LaunchedEffect(showSplash) {
        if (showSplash) {
            kotlinx.coroutines.delay(5_000L)
            showSplash = false
        } else {
            withContext(Dispatchers.Default) {
                koin.get<core.extensions.ExtensionManager>().ensureInitialized()
            }
        }
    }

    val accentColor = PanelAccentColors.getOrElse(accentIndex) { PanelAccentColors[0] }

    PanelTheme(
        themeMode = themeMode,
        accentColor = accentColor,
        reduceGlass = reduceGlass,
        glassQualitySetting = glassQuality,
        reduceMotion = reduceMotion,
        hapticsEnabled = hapticsEnabled
    ) {
        CompositionLocalProvider(LocalReduceGlass provides reduceGlass) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (showSplash) {
                        SplashScreenContent(
                            onFinished = { showSplash = false }
                        )
                    } else {
                        val antiBotManager = koinInject<AntiBotChallengeManager>()
                        val activeChallenge by antiBotManager.activeChallenge.collectAsState()

                        val initialScreen = remember(isOnboarded) {
                            if (isOnboarded) MainTabScreen() else WelcomeScreen()
                        }
                        Navigator(initialScreen) { navigator ->
                            SlideTransition(
                                navigator = navigator,
                                disposeScreenAfterTransitionEnd = true
                            )
                        }
                        AntiBotChallengeSheet(activeChallenge)
                    }
                    if (core.platform.BuildEnvironment.isDebug &&
                        ui.debug.LocalDebugUiTuning.current.showFpsOverlay
                    ) {
                        ui.debug.DebugFpsOverlay(
                            modifier = Modifier.align(androidx.compose.ui.Alignment.TopEnd)
                        )
                    }
                }
            }
        }
    }
}
