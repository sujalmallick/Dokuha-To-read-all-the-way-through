package data.settings

import core.extensions.ExtensionRepoValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import ui.glass.GlassQualitySetting
import ui.theme.ThemeMode

enum class DefaultReadingMode(val label: String) {
    WEBTOON("Webtoon"),
    RIGHT_TO_LEFT("Right to Left"),
    LEFT_TO_RIGHT("Left to Right"),
    VERTICAL("Vertical")
}

enum class NovelFont(val displayName: String) {
    SYSTEM("System Default"),
    SERIF("Serif"),
    SANS_SERIF("Sans-Serif"),
    MONOSPACE("Monospace")
}

enum class NovelReaderTheme(val displayName: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SEPIA("Sepia"),
    OLED("OLED")
}

enum class UpdateInterval(val label: String) {
    MANUAL("Never"),
    EVERY_12_HOURS("Every 12 hours"),
    DAILY("Daily"),
    EVERY_2_DAYS("Every 2 days"),
    WEEKLY("Weekly");

    fun intervalHoursOrNull(): Long? = when (this) {
        MANUAL -> null
        EVERY_12_HOURS -> 12L
        DAILY -> 24L
        EVERY_2_DAYS -> 48L
        WEEKLY -> 168L
    }
}

enum class AppLogoStyle(val displayName: String, val subtitle: String) {
    GLASSMORPHIC("Glassmorphic Edition", "Metallic ivory and silver with soft reflections and depth"),
    CLASSIC("Classic Edition", "Monochrome flat Dokuha symbol with clean contrast")
}

enum class SplashMotionStyle(
    val displayName: String,
    val subtitle: String,
    val isMobileOnly: Boolean = false
) {
    AMBIENT_RIBBON("Ambient Ribbon Flow", "Flowing translucent ribbons with subtle breathing light"),
    MANGA_RAZOR_SLICE("Manga Razor Slice", "Diagonal katana slice with silver edge gleam and reveal"),
    INK_DROP("Ink Drop Expansion", "Expanding sumi-e ink wash ripple settling into logo"),
    DIMENSIONAL_GLASS("Dimensional Glass Warp", "Prism flare with dynamic chromatic edge dispersion"),
    LUNAR_SILVER_GLOW("Lunar Silver Glow", "Luminous silver halo that smoothly dissipates at ending"),
    LIQUID_GLASS("Liquid Glass Logo", "Fluid sphere-to-tile glass entrance with bevel refraction (Mobile)", isMobileOnly = true)
}

enum class ReaderColorFilter(val displayName: String, val subtitle: String) {
    DEFAULT("Normal", "Original untouched page colors"),
    INVERTED_OLED("Inverted OLED", "Inverted black canvas for night reading on OLED screens"),
    SEPIA("Warm Sepia", "Warm golden-paper tone to reduce blue light"),
    HIGH_CONTRAST("High Contrast", "Sharpened contrast for vintage scanlations")
}

@Serializable
data class ExtensionRepo(
    val id: String,
    val name: String,
    val url: String,
    val isOfficial: Boolean = false,
    val fingerprint: String? = null
)

const val REPOSITORY_SECURITY_WARNING = "Extensions can run code on your device. Only add repositories you trust."

interface SettingsRepository {
    // Onboarding
    val isOnboardingCompleted: StateFlow<Boolean>
    fun setOnboardingCompleted(completed: Boolean)

    // Appearance
    val themeMode: StateFlow<ThemeMode>
    val accentColorIndex: StateFlow<Int>
    val reduceGlass: StateFlow<Boolean>
    val glassQuality: StateFlow<GlassQualitySetting>
    val reduceMotion: StateFlow<Boolean>
    val appLogoStyle: StateFlow<AppLogoStyle>
    val splashMotionStyle: StateFlow<SplashMotionStyle>
    val hapticsEnabled: StateFlow<Boolean>

    fun setThemeMode(mode: ThemeMode)
    fun setAccentColorIndex(index: Int)
    fun setReduceGlass(enabled: Boolean)
    fun setGlassQuality(quality: GlassQualitySetting)
    fun setReduceMotion(enabled: Boolean)
    fun setAppLogoStyle(style: AppLogoStyle)
    fun setSplashMotionStyle(style: SplashMotionStyle)
    fun setHapticsEnabled(enabled: Boolean)

    // Reader
    val defaultReadingMode: StateFlow<DefaultReadingMode>
    val sidePadding: StateFlow<Float>
    val brightness: StateFlow<Float>
    val cropBorders: StateFlow<Boolean>
    val keepScreenOn: StateFlow<Boolean>
    val splitDoubleSpread: StateFlow<Boolean>
    val dualPageOffset: StateFlow<Boolean>
    val readerColorFilter: StateFlow<ReaderColorFilter>
    val readerPreloadPages: StateFlow<Int>
    val preloadOnlyOnWifi: StateFlow<Boolean>
    val showChapterTransitionPages: StateFlow<Boolean>
    val readerTapZonesEnabled: StateFlow<Boolean>
    val readerCutoutPadding: StateFlow<Boolean>
    val autoMarkReadOnFinish: StateFlow<Boolean>

    fun setDefaultReadingMode(mode: DefaultReadingMode)
    fun setSidePadding(padding: Float)
    fun setBrightness(brightness: Float)
    fun setCropBorders(enabled: Boolean)
    fun setKeepScreenOn(enabled: Boolean)
    fun setSplitDoubleSpread(enabled: Boolean)
    fun setDualPageOffset(enabled: Boolean)
    fun setReaderColorFilter(filter: ReaderColorFilter)
    fun setReaderPreloadPages(count: Int)
    fun setPreloadOnlyOnWifi(enabled: Boolean)
    fun setShowChapterTransitionPages(enabled: Boolean)
    fun setReaderTapZonesEnabled(enabled: Boolean)
    fun getChapterScrollOffset(chapterUrl: String, expectedPageIndex: Int): Int = 0
    fun saveChapterScrollOffset(chapterUrl: String, pageIndex: Int, offsetPx: Int) {}
    fun setReaderCutoutPadding(enabled: Boolean)
    fun setAutoMarkReadOnFinish(enabled: Boolean)

    // Novel Reader
    val novelFont: StateFlow<NovelFont>
    val novelFontSize: StateFlow<Float>
    val novelLineHeight: StateFlow<Float>
    val novelTheme: StateFlow<NovelReaderTheme>

    fun setNovelFont(font: NovelFont)
    fun setNovelFontSize(size: Float)
    fun setNovelLineHeight(lineHeight: Float)
    fun setNovelTheme(theme: NovelReaderTheme)

    // Library
    val defaultCategory: StateFlow<String>
    val showUnreadCount: StateFlow<Boolean>
    val showChapterThumbnails: StateFlow<Boolean>
    val updateOnAppLaunch: StateFlow<Boolean>
    val updateInterval: StateFlow<UpdateInterval>
    val incognitoMode: StateFlow<Boolean>
    val detailFabOnLeft: StateFlow<Boolean>

    fun setDefaultCategory(category: String)
    fun setShowUnreadCount(enabled: Boolean)
    fun setShowChapterThumbnails(enabled: Boolean)
    fun setUpdateOnAppLaunch(enabled: Boolean)
    fun setUpdateInterval(interval: UpdateInterval)
    fun setIncognitoMode(enabled: Boolean)
    fun setDetailFabOnLeft(enabled: Boolean)

    // Downloads
    val downloadOnlyOnWifi: StateFlow<Boolean>
    val deleteAfterReading: StateFlow<Boolean>
    val concurrentDownloads: StateFlow<Int>
    val downloadLocation: StateFlow<String>
    val autoDownloadNextChapter: StateFlow<Boolean>
    val volumeKeyNavigation: StateFlow<Boolean>

    fun setDownloadOnlyOnWifi(enabled: Boolean)
    fun setDeleteAfterReading(enabled: Boolean)
    fun setConcurrentDownloads(count: Int)
    fun setDownloadLocation(location: String)
    fun setAutoDownloadNextChapter(enabled: Boolean)
    fun setVolumeKeyNavigation(enabled: Boolean)

    // Sources & Extensions
    val extensionRepos: StateFlow<List<ExtensionRepo>>
    val languageFilters: StateFlow<Set<String>>
    val showNsfw: StateFlow<Boolean>
    val customUserAgent: StateFlow<String>

    fun addExtensionRepo(name: String, url: String): Result<Unit>
    fun removeExtensionRepo(id: String)
    fun toggleLanguageFilter(lang: String)
    fun setShowNsfw(enabled: Boolean)
    fun setCustomUserAgent(userAgent: String)

    // Backup & Restore
    val lastBackupTimestamp: StateFlow<String>

    fun createBackup(): String
    fun restoreBackup(uri: String): Result<Unit>

    // Storage
    val cacheSize: StateFlow<String>

    fun clearCache()
    fun clearReadingHistory()
}

class FakeSettingsRepository : SettingsRepository {
    // Onboarding
    private val _isOnboardingCompleted = MutableStateFlow(false)
    override val isOnboardingCompleted: StateFlow<Boolean> = _isOnboardingCompleted.asStateFlow()

    override fun setOnboardingCompleted(completed: Boolean) {
        _isOnboardingCompleted.value = completed
    }

    // Appearance
    private val _themeMode = MutableStateFlow(ThemeMode.DARK)
    override val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _accentColorIndex = MutableStateFlow(0)
    override val accentColorIndex: StateFlow<Int> = _accentColorIndex.asStateFlow()

    private val _reduceGlass = MutableStateFlow(false)
    override val reduceGlass: StateFlow<Boolean> = _reduceGlass.asStateFlow()

    private val _glassQuality = MutableStateFlow(GlassQualitySetting.AUTO)
    override val glassQuality: StateFlow<GlassQualitySetting> = _glassQuality.asStateFlow()

    private val _reduceMotion = MutableStateFlow(false)
    override val reduceMotion: StateFlow<Boolean> = _reduceMotion.asStateFlow()

    private val _appLogoStyle = MutableStateFlow(AppLogoStyle.GLASSMORPHIC)
    override val appLogoStyle: StateFlow<AppLogoStyle> = _appLogoStyle.asStateFlow()

    private val _splashMotionStyle = MutableStateFlow(SplashMotionStyle.LUNAR_SILVER_GLOW)
    override val splashMotionStyle: StateFlow<SplashMotionStyle> = _splashMotionStyle.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    override val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    override fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
    }

    override fun setAccentColorIndex(index: Int) {
        _accentColorIndex.value = index.coerceIn(0, 4)
    }

    override fun setReduceGlass(enabled: Boolean) {
        _reduceGlass.value = enabled
    }

    override fun setGlassQuality(quality: GlassQualitySetting) {
        _glassQuality.value = quality
    }

    override fun setReduceMotion(enabled: Boolean) {
        _reduceMotion.value = enabled
    }

    override fun setAppLogoStyle(style: AppLogoStyle) {
        _appLogoStyle.value = style
    }

    override fun setSplashMotionStyle(style: SplashMotionStyle) {
        _splashMotionStyle.value = style
    }

    override fun setHapticsEnabled(enabled: Boolean) {
        _hapticsEnabled.value = enabled
    }

    // Reader
    private val _defaultReadingMode = MutableStateFlow(DefaultReadingMode.WEBTOON)
    override val defaultReadingMode: StateFlow<DefaultReadingMode> = _defaultReadingMode.asStateFlow()

    private val _sidePadding = MutableStateFlow(0.12f)
    override val sidePadding: StateFlow<Float> = _sidePadding.asStateFlow()

    private val _brightness = MutableStateFlow(0.80f)
    override val brightness: StateFlow<Float> = _brightness.asStateFlow()

    private val _cropBorders = MutableStateFlow(false)
    override val cropBorders: StateFlow<Boolean> = _cropBorders.asStateFlow()

    private val _keepScreenOn = MutableStateFlow(true)
    override val keepScreenOn: StateFlow<Boolean> = _keepScreenOn.asStateFlow()

    private val _splitDoubleSpread = MutableStateFlow(true)
    override val splitDoubleSpread: StateFlow<Boolean> = _splitDoubleSpread.asStateFlow()

    private val _dualPageOffset = MutableStateFlow(false)
    override val dualPageOffset: StateFlow<Boolean> = _dualPageOffset.asStateFlow()

    private val _readerColorFilter = MutableStateFlow(ReaderColorFilter.DEFAULT)
    override val readerColorFilter: StateFlow<ReaderColorFilter> = _readerColorFilter.asStateFlow()

    private val _readerPreloadPages = MutableStateFlow(6)
    override val readerPreloadPages: StateFlow<Int> = _readerPreloadPages.asStateFlow()

    private val _preloadOnlyOnWifi = MutableStateFlow(true)
    override val preloadOnlyOnWifi: StateFlow<Boolean> = _preloadOnlyOnWifi.asStateFlow()

    private val _showChapterTransitionPages = MutableStateFlow(true)
    override val showChapterTransitionPages: StateFlow<Boolean> = _showChapterTransitionPages.asStateFlow()

    private var chapterScrollOffsets: List<core.reader.SavedChapterOffsetEntry> = emptyList()

    private val _readerTapZonesEnabled = MutableStateFlow(true)
    override val readerTapZonesEnabled: StateFlow<Boolean> = _readerTapZonesEnabled.asStateFlow()

    private val _readerCutoutPadding = MutableStateFlow(false)
    override val readerCutoutPadding: StateFlow<Boolean> = _readerCutoutPadding.asStateFlow()

    private val _autoMarkReadOnFinish = MutableStateFlow(true)
    override val autoMarkReadOnFinish: StateFlow<Boolean> = _autoMarkReadOnFinish.asStateFlow()

    override fun setDefaultReadingMode(mode: DefaultReadingMode) {
        _defaultReadingMode.value = mode
    }

    override fun setSidePadding(padding: Float) {
        _sidePadding.value = padding.coerceIn(0f, 0.4f)
    }

    override fun setBrightness(brightness: Float) {
        _brightness.value = brightness.coerceIn(0.1f, 1.0f)
    }

    override fun setCropBorders(enabled: Boolean) {
        _cropBorders.value = enabled
    }

    override fun setKeepScreenOn(enabled: Boolean) {
        _keepScreenOn.value = enabled
    }

    override fun setSplitDoubleSpread(enabled: Boolean) {
        _splitDoubleSpread.value = enabled
    }

    override fun setDualPageOffset(enabled: Boolean) {
        _dualPageOffset.value = enabled
    }

    override fun setReaderColorFilter(filter: ReaderColorFilter) {
        _readerColorFilter.value = filter
    }

    override fun setReaderPreloadPages(count: Int) {
        _readerPreloadPages.value = count.coerceIn(0, 20)
    }

    override fun setPreloadOnlyOnWifi(enabled: Boolean) {
        _preloadOnlyOnWifi.value = enabled
    }

    override fun setShowChapterTransitionPages(enabled: Boolean) {
        _showChapterTransitionPages.value = enabled
    }

    override fun getChapterScrollOffset(chapterUrl: String, expectedPageIndex: Int): Int =
        core.reader.ChapterScrollOffsetCodec.getOffsetPx(chapterScrollOffsets, chapterUrl, expectedPageIndex)

    override fun saveChapterScrollOffset(chapterUrl: String, pageIndex: Int, offsetPx: Int) {
        chapterScrollOffsets = core.reader.ChapterScrollOffsetCodec.put(
            entries = chapterScrollOffsets,
            chapterUrl = chapterUrl,
            pageIndex = pageIndex,
            offsetPx = offsetPx
        )
    }

    override fun setReaderTapZonesEnabled(enabled: Boolean) {
        _readerTapZonesEnabled.value = enabled
    }

    override fun setReaderCutoutPadding(enabled: Boolean) {
        _readerCutoutPadding.value = enabled
    }

    override fun setAutoMarkReadOnFinish(enabled: Boolean) {
        _autoMarkReadOnFinish.value = enabled
    }

    // Novel Reader
    private val _novelFont = MutableStateFlow(NovelFont.SYSTEM)
    override val novelFont: StateFlow<NovelFont> = _novelFont.asStateFlow()

    private val _novelFontSize = MutableStateFlow(16f)
    override val novelFontSize: StateFlow<Float> = _novelFontSize.asStateFlow()

    private val _novelLineHeight = MutableStateFlow(1.6f)
    override val novelLineHeight: StateFlow<Float> = _novelLineHeight.asStateFlow()

    private val _novelTheme = MutableStateFlow(NovelReaderTheme.DARK)
    override val novelTheme: StateFlow<NovelReaderTheme> = _novelTheme.asStateFlow()

    override fun setNovelFont(font: NovelFont) {
        _novelFont.value = font
    }

    override fun setNovelFontSize(size: Float) {
        _novelFontSize.value = size.coerceIn(12f, 28f)
    }

    override fun setNovelLineHeight(lineHeight: Float) {
        _novelLineHeight.value = lineHeight.coerceIn(1.2f, 2.2f)
    }

    override fun setNovelTheme(theme: NovelReaderTheme) {
        _novelTheme.value = theme
    }

    // Library
    private val _defaultCategory = MutableStateFlow("Default")
    override val defaultCategory: StateFlow<String> = _defaultCategory.asStateFlow()

    private val _showUnreadCount = MutableStateFlow(true)
    override val showUnreadCount: StateFlow<Boolean> = _showUnreadCount.asStateFlow()

    private val _showChapterThumbnails = MutableStateFlow(true)
    override val showChapterThumbnails: StateFlow<Boolean> = _showChapterThumbnails.asStateFlow()

    private val _updateOnAppLaunch = MutableStateFlow(true)
    override val updateOnAppLaunch: StateFlow<Boolean> = _updateOnAppLaunch.asStateFlow()

    private val _updateInterval = MutableStateFlow(UpdateInterval.DAILY)
    override val updateInterval: StateFlow<UpdateInterval> = _updateInterval.asStateFlow()

    private val _incognitoMode = MutableStateFlow(false)
    override val incognitoMode: StateFlow<Boolean> = _incognitoMode.asStateFlow()

    private val _detailFabOnLeft = MutableStateFlow(false)
    override val detailFabOnLeft: StateFlow<Boolean> = _detailFabOnLeft.asStateFlow()

    override fun setDefaultCategory(category: String) {
        _defaultCategory.value = category
    }

    override fun setShowUnreadCount(enabled: Boolean) {
        _showUnreadCount.value = enabled
    }

    override fun setShowChapterThumbnails(enabled: Boolean) {
        _showChapterThumbnails.value = enabled
    }

    override fun setUpdateOnAppLaunch(enabled: Boolean) {
        _updateOnAppLaunch.value = enabled
    }

    override fun setUpdateInterval(interval: UpdateInterval) {
        _updateInterval.value = interval
    }

    override fun setIncognitoMode(enabled: Boolean) {
        _incognitoMode.value = enabled
    }

    override fun setDetailFabOnLeft(enabled: Boolean) {
        _detailFabOnLeft.value = enabled
    }

    // Downloads
    private val _downloadOnlyOnWifi = MutableStateFlow(true)
    override val downloadOnlyOnWifi: StateFlow<Boolean> = _downloadOnlyOnWifi.asStateFlow()

    private val _deleteAfterReading = MutableStateFlow(false)
    override val deleteAfterReading: StateFlow<Boolean> = _deleteAfterReading.asStateFlow()

    private val _concurrentDownloads = MutableStateFlow(2)
    override val concurrentDownloads: StateFlow<Int> = _concurrentDownloads.asStateFlow()

    private val _downloadLocation = MutableStateFlow("Internal Storage / Dokuha")
    override val downloadLocation: StateFlow<String> = _downloadLocation.asStateFlow()

    private val _autoDownloadNextChapter = MutableStateFlow(false)
    override val autoDownloadNextChapter: StateFlow<Boolean> = _autoDownloadNextChapter.asStateFlow()

    override fun setDownloadOnlyOnWifi(enabled: Boolean) {
        _downloadOnlyOnWifi.value = enabled
    }

    override fun setDeleteAfterReading(enabled: Boolean) {
        _deleteAfterReading.value = enabled
    }

    override fun setConcurrentDownloads(count: Int) {
        _concurrentDownloads.value = count.coerceIn(1, 5)
    }

    override fun setDownloadLocation(location: String) {
        _downloadLocation.value = location
    }

    override fun setAutoDownloadNextChapter(enabled: Boolean) {
        _autoDownloadNextChapter.value = enabled
    }

    // Volume Key Navigation
    private val _volumeKeyNavigation = MutableStateFlow(false)
    override val volumeKeyNavigation: StateFlow<Boolean> = _volumeKeyNavigation.asStateFlow()

    override fun setVolumeKeyNavigation(enabled: Boolean) {
        _volumeKeyNavigation.value = enabled
    }

    // Sources & Extensions
    private val _extensionRepos = MutableStateFlow<List<ExtensionRepo>>(emptyList())
    override val extensionRepos: StateFlow<List<ExtensionRepo>> = _extensionRepos.asStateFlow()

    private val _languageFilters = MutableStateFlow(setOf("en", "ja", "ko"))
    override val languageFilters: StateFlow<Set<String>> = _languageFilters.asStateFlow()

    private val _showNsfw = MutableStateFlow(false)
    override val showNsfw: StateFlow<Boolean> = _showNsfw.asStateFlow()

    private var repoCounter = 100

    override fun addExtensionRepo(name: String, url: String): Result<Unit> {
        val validation = ExtensionRepoValidator.validateAndNormalize(url)
        if (!validation.isValid) {
            return Result.failure(IllegalArgumentException(validation.errorMessage ?: "Invalid URL"))
        }

        val normalized = validation.normalizedUrl
            ?: return Result.failure(IllegalArgumentException(validation.errorMessage ?: "Invalid URL"))
        if (_extensionRepos.value.any { it.url.equals(normalized, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Repository has already been added"))
        }

        val cleanName = name.trim().ifEmpty { "Custom Repository" }
        repoCounter++
        val newRepo = ExtensionRepo(
            id = "repo-$repoCounter",
            name = cleanName,
            url = normalized,
            isOfficial = false,
            fingerprint = validation.fingerprint
        )
        _extensionRepos.value = _extensionRepos.value + newRepo
        return Result.success(Unit)
    }

    override fun removeExtensionRepo(id: String) {
        _extensionRepos.value = _extensionRepos.value.filterNot { it.id == id }
    }

    override fun toggleLanguageFilter(lang: String) {
        val current = _languageFilters.value
        _languageFilters.value = if (current.contains(lang)) {
            current - lang
        } else {
            current + lang
        }
    }

    override fun setShowNsfw(enabled: Boolean) {
        _showNsfw.value = enabled
    }

    private val _customUserAgent = MutableStateFlow("")
    override val customUserAgent: StateFlow<String> = _customUserAgent.asStateFlow()

    override fun setCustomUserAgent(userAgent: String) {
        val cleaned = userAgent.trim()
        _customUserAgent.value = cleaned
        core.extensions.js.CloudflareChallengeHeuristics.setCustomUserAgent(cleaned)
    }

    // Backup & Restore
    private val _lastBackupTimestamp = MutableStateFlow("Yesterday at 11:42 PM")
    override val lastBackupTimestamp: StateFlow<String> = _lastBackupTimestamp.asStateFlow()

    override fun createBackup(): String {
        _lastBackupTimestamp.value = "Today at 01:25 AM"
        return "Backup created successfully"
    }

    override fun restoreBackup(uri: String): Result<Unit> {
        if (uri.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid backup file"))
        }
        _lastBackupTimestamp.value = "Restored just now"
        return Result.success(Unit)
    }

    // Storage
    private val _cacheSize = MutableStateFlow("324 MB")
    override val cacheSize: StateFlow<String> = _cacheSize.asStateFlow()

    override fun clearCache() {
        _cacheSize.value = "0 MB"
    }

    override fun clearReadingHistory() {
        // In-memory fake clear history stub
    }
}
