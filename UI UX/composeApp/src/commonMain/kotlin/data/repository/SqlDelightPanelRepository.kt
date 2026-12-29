package data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import core.download.DownloadManager
import core.download.DownloadStorage
import core.extensions.model.InstalledExtensionInfo
import core.logging.AppLogger
import core.platform.currentTimeMillis
import core.source.ComicSource
import core.source.ContentSource
import core.source.MangaStatus
import core.source.NovelContent
import core.source.NovelSource
import core.source.SourceChapter
import core.source.BrowseFilters
import core.source.BrowseSortOrder
import core.source.SourceInfo
import core.source.SourceManga
import core.source.SourcePage
import core.source.StorageInfo
import core.util.runSuspendCatching
import data.mock.HistoryGroup
import data.mock.HistoryItem
import data.mock.LibraryMangaStats
import data.mock.MockDownloadItem
import data.mock.MockSourceInfo
import data.mock.MockUpdateGroup
import data.mock.MockUpdateItem
import data.mock.PanelRepository
import data.updates.ReleaseSchedulePredictor
import data.updates.SmartUpdateCoordinator
import data.updates.UpcomingRelease
import data.updates.UpdateErrorEntry
import data.backup.BackupEngine
import io.panel.reader.db.Chapters
import kotlinx.coroutines.flow.emitAll
import io.panel.reader.db.GetContinueReading
import io.panel.reader.db.Mangas
import io.panel.reader.db.PanelDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Production local persistent repository backed by SQLite via CashApp SQLDelight.
 * Replaces FakePanelRepository with real database queries, reactive Flows, and
 * seamless integration with dynamically registered extensions.
 */
class SqlDelightPanelRepository(
    private val database: PanelDatabase,
    private val downloadManager: DownloadManager? = null,
    private val downloadStorage: DownloadStorage? = null,
    private val settingsRepository: data.settings.SettingsRepository? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : PanelRepository {

    private val _dynamicSources = MutableStateFlow<Map<Long, ContentSource>>(emptyMap())
    val dynamicSources: StateFlow<Map<Long, ContentSource>> = _dynamicSources.asStateFlow()

    private val _extensionInfoFlow = MutableStateFlow<Flow<List<InstalledExtensionInfo>>?>(null)
    private val _updateErrors = MutableStateFlow<List<UpdateErrorEntry>>(emptyList())

    /**
     * Post-construction binder to wire domain [InstalledExtensionInfo] emissions without
     * introducing a circular Koin dependency (`PanelRepository <-> ExtensionManager`) or
     * coupling this repository to `core.extensions.js.*` manifest types.
     */
    fun bindExtensionInfoFlow(extensions: Flow<List<InstalledExtensionInfo>>) {
        _extensionInfoFlow.value = extensions
    }

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val purgeJob: Job = repositoryScope.launch {
        runCatching { purgeFakeStarterDataIfPresent() }
    }

    fun close() {
        repositoryScope.cancel()
    }

    private fun purgeFakeStarterDataIfPresent() {
        val fakeUrls = listOf(
            "manga/solo-leveling",
            "manga/aurora-blade",
            "manga/wind-beneath",
            "manga/shadow-crown",
            "manga/neon-requiem",
            "manga/the-last-horizon"
        )
        database.transaction {
            for (fakeUrl in fakeUrls) {
                val existing = database.mangaQueries.getMangaByUrl(fakeUrl).executeAsOneOrNull()
                if (existing != null) {
                    val chapters = database.chapterQueries.getChaptersByMangaId(existing.id).executeAsList()
                    for (ch in chapters) {
                        database.historyQueries.deleteHistoryByChapterId(ch.id)
                    }
                    database.chapterQueries.deleteChaptersByMangaId(existing.id)
                    database.mangaQueries.deleteByUrl(fakeUrl)
                }
            }
        }
    }

    private fun insertOrUpdateMangaInternal(
        manga: SourceManga,
        sourceId: Long = 0L,
        forceFavorite: Boolean? = null
    ): Long {
        val existing = database.mangaQueries.getMangaBySourceAndUrl(sourceId, manga.url).executeAsOneOrNull()
        val fav = when (forceFavorite) {
            true -> 1L
            false -> 0L
            null -> existing?.favorite ?: 0L
        }
        val dateAdded = if (fav == 1L) {
            if (existing?.date_added != null && existing.date_added > 0L) existing.date_added else currentTimeMillis()
        } else 0L

        database.mangaQueries.insertOrUpdateManga(
            id = existing?.id,
            sourceId = sourceId,
            url = manga.url,
            title = manga.title,
            artist = manga.artist,
            author = manga.author,
            description = manga.description,
            genres = manga.genres.joinToString(","),
            status = manga.status.name,
            thumbnailUrl = manga.thumbnailUrl,
            favorite = fav,
            lastUpdate = currentTimeMillis(),
            nextUpdate = 0L,
            initialized = 1L,
            viewerFlags = 0L,
            chapterFlags = 0L,
            coverLastModified = 0L,
            dateAdded = dateAdded,
            isNovel = if (manga.isNovel) 1L else 0L
        )

        return database.mangaQueries.getMangaBySourceAndUrl(sourceId, manga.url).executeAsOneOrNull()?.id ?: 0L
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getLibrary(category: String): Flow<List<SourceManga>> {
        val isAll = category.isBlank() ||
            category.equals("All", ignoreCase = true) ||
            category == data.library.DefaultCategories.ALL
        if (isAll) {
            return database.mangaQueries.getLibrary()
                .asFlow()
                .onStart { purgeJob.join() }
                .mapToList(Dispatchers.Default)
                .map { list -> list.map { it.toSourceManga() } }
        }
        return database.categoryQueries.getCategoryBySlug(category)
            .asFlow()
            .onStart { purgeJob.join() }
            .mapToOneOrNull(Dispatchers.Default)
            .flatMapLatest { categoryRow ->
                if (categoryRow == null) {
                    flowOf(emptyList())
                } else {
                    database.mangaQueries.getLibraryByCategory(categoryRow.id)
                        .asFlow()
                        .mapToList(Dispatchers.Default)
                        .map { list -> list.map { it.toSourceManga() } }
                }
            }
    }

    override fun getLibraryStats(): Flow<Map<String, LibraryMangaStats>> {
        return database.mangaQueries.getLibraryMangaStats()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.associate { row ->
                    row.manga_url to LibraryMangaStats(
                        mangaUrl = row.manga_url,
                        totalChapters = row.total_chapters.toInt(),
                        readChapters = (row.read_chapters ?: 0L).toInt(),
                        bookmarkedChapters = (row.bookmarked_chapters ?: 0L).toInt(),
                        lastReadAt = row.last_read_at ?: 0L,
                        dateAdded = row.date_added
                    )
                }
            }
    }

    override fun getContinueReading(): Flow<Pair<SourceManga, SourceChapter>?> {
        return database.historyQueries.getContinueReading()
            .asFlow()
            .mapToOneOrNull(Dispatchers.Default)
            .map { row ->
                row?.let {
                    val (manga, currentChapter) = it.toPair()
                    if (it.chapter_read == 0L) {
                        Pair(manga, currentChapter)
                    } else {
                        val nextChapter = database.chapterQueries
                            .getNextUnreadChapterForManga(it.manga_id, it.chapter_number)
                            .executeAsOneOrNull()
                            ?.toSourceChapter()
                        nextChapter?.let { resolved -> Pair(manga, resolved) }
                    }
                }
            }
    }

    private fun matchSourceById(registered: Map<Long, ContentSource>, sourceId: String): ContentSource? {
        return registered[sourceId.toLongOrNull()] ?: registered.values.firstOrNull {
            it.id.toString() == sourceId ||
            it.name.equals(sourceId, ignoreCase = true) ||
            (it as? core.extensions.js.JsExtensionSource)?.manifest?.id.equals(sourceId, ignoreCase = true) ||
            (it as? core.extensions.mangayomi.MangayomiSourceAdapter)?.manifest?.id?.toString() == sourceId ||
            (it as? core.extensions.paperback.PaperbackSourceAdapter)?.manifest?.id.equals(sourceId, ignoreCase = true) ||
            (it as? core.extensions.lnreader.LNReaderSourceAdapter)?.manifest?.id.equals(sourceId, ignoreCase = true)
        }
    }

    override fun resolveSource(
        sourceId: String?,
        mangaUrl: String?,
        chapterUrl: String?
    ): ContentSource? {
        val registered = _dynamicSources.value
        if (registered.isEmpty()) return null

        // Explicit routing takes priority when sourceId is known.
        if (!sourceId.isNullOrBlank() && sourceId != "0") {
            return matchSourceById(registered, sourceId)
        }

        // Fallback resolution only when sourceId is missing/0L.
        return chapterUrl?.takeIf { it.isNotBlank() }?.let { findMatchingDynamicSource(it, null) }
            ?: mangaUrl?.takeIf { it.isNotBlank() }?.let { findMatchingDynamicSource(it, null) }
    }

    private fun findMatchingDynamicSource(url: String, sourceId: String?): ContentSource? {
        val registered = _dynamicSources.value
        if (registered.isEmpty()) return null

        // 1. Strict direct routing via explicit sourceId parameter
        if (!sourceId.isNullOrBlank() && sourceId != "0") {
            return matchSourceById(registered, sourceId)
        }

        // 2. Routing via existing database record
        val mangaRecord = database.mangaQueries.getMangaByUrl(url).executeAsOneOrNull()
        if (mangaRecord != null) {
            val fromDb = registered[mangaRecord.source_id]
            if (fromDb != null) return fromDb
        }

        // 3. Routing via chapter record if url is a chapter URL
        val chapterRecord = database.chapterQueries.getChapterByUrl(url).executeAsOneOrNull()
        if (chapterRecord != null) {
            val manga = database.mangaQueries.getMangaById(chapterRecord.manga_id).executeAsOneOrNull()
            if (manga != null) {
                val fromDb = registered[manga.source_id]
                if (fromDb != null) return fromDb
            }
        }

        // 4. Exact prefix match against source baseUrl
        val fromBaseUrl = registered.values.firstOrNull { src ->
            url.startsWith(src.baseUrl)
        }
        if (fromBaseUrl != null) return fromBaseUrl

        // 5. Host/domain match if url is absolute
        val fromDomain = registered.values.firstOrNull { src ->
            val host = src.baseUrl.removePrefix("https://").removePrefix("http://").split("/").firstOrNull() ?: ""
            host.isNotEmpty() && url.contains(host)
        }
        if (fromDomain != null) return fromDomain

        // 6. Single installed source fallback
        if (registered.size == 1) {
            return registered.values.first()
        }

        return null
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getMangaDetails(url: String, sourceId: String?, fallbackTitle: String): Flow<SourceManga?> {
        return flow {
            val matchingDynamic = findMatchingDynamicSource(url, sourceId)
            val resolvedSourceId = matchingDynamic?.id ?: sourceId?.toLongOrNull()
            val mangaRecord = if (resolvedSourceId != null) {
                database.mangaQueries.getMangaBySourceAndUrl(resolvedSourceId, url).executeAsOneOrNull()
            } else {
                database.mangaQueries.getMangaByUrl(url).executeAsOneOrNull()
            }

            if (matchingDynamic != null) {
                val cached = mangaRecord?.toSourceManga()
                if (cached != null) {
                    emit(cached)
                } else if (fallbackTitle.isNotBlank()) {
                    emit(SourceManga(url = url, title = fallbackTitle, sourceId = matchingDynamic.id))
                }

                try {
                    val fresh = matchingDynamic.getMangaDetails(
                        cached ?: SourceManga(url = url, title = fallbackTitle, sourceId = matchingDynamic.id)
                    )
                    val effectiveFresh = if (fresh.title.isBlank() && fallbackTitle.isNotBlank()) {
                        fresh.copy(title = fallbackTitle, sourceId = matchingDynamic.id)
                    } else {
                        if (fresh.sourceId == 0L) fresh.copy(sourceId = matchingDynamic.id) else fresh
                    }
                    insertOrUpdateMangaInternal(effectiveFresh, sourceId = matchingDynamic.id, forceFavorite = null)
                    emit(effectiveFresh)
                } catch (e: Exception) {
                    AppLogger.w("SqlDelightPanelRepository", "Error getting details from source ${matchingDynamic.name}: ${e::class.simpleName}")
                    if (cached == null && fallbackTitle.isBlank()) emit(null)
                }
            } else {
                val query = if (resolvedSourceId != null) {
                    database.mangaQueries.getMangaBySourceAndUrl(resolvedSourceId, url)
                } else {
                    database.mangaQueries.getMangaByUrl(url)
                }
                emitAll(
                    query.asFlow()
                        .mapToOneOrNull(Dispatchers.Default)
                        .map { it?.toSourceManga() ?: if (fallbackTitle.isNotBlank()) SourceManga(url = url, title = fallbackTitle) else null }
                )
            }
        }.flowOn(Dispatchers.Default)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getChapters(mangaUrl: String, sourceId: String?): Flow<List<SourceChapter>> {
        return flow {
            val matchingDynamic = findMatchingDynamicSource(mangaUrl, sourceId)
            val resolvedSourceId = matchingDynamic?.id ?: sourceId?.toLongOrNull()
            val mangaRecord = if (resolvedSourceId != null) {
                database.mangaQueries.getMangaBySourceAndUrl(resolvedSourceId, mangaUrl).executeAsOneOrNull()
            } else {
                database.mangaQueries.getMangaByUrl(mangaUrl).executeAsOneOrNull()
            }

            if (matchingDynamic != null) {
                val cached = mangaRecord?.let {
                    database.chapterQueries.getChaptersByMangaId(it.id).executeAsList().map { ch -> ch.toSourceChapter() }
                } ?: if (resolvedSourceId != null) {
                    database.chapterQueries.getChaptersBySourceAndMangaUrl(resolvedSourceId, mangaUrl).executeAsList().map { it.toSourceChapter() }
                } else {
                    database.chapterQueries.getChaptersByMangaUrl(mangaUrl).executeAsList().map { it.toSourceChapter() }
                }
                if (cached.isNotEmpty()) emit(cached)

                try {
                    val fresh = matchingDynamic.getChapterList(SourceManga(url = mangaUrl, title = "", sourceId = matchingDynamic.id))
                    val mangaId = mangaRecord?.id ?: run {
                        val fetchedDetails = runSuspendCatching {
                            matchingDynamic.getMangaDetails(SourceManga(url = mangaUrl, title = "", sourceId = matchingDynamic.id))
                        }.getOrNull()
                        val resolvedTitle = fetchedDetails?.title?.takeIf { it.isNotBlank() }
                            ?: mangaUrl.substringAfterLast('/').ifBlank { mangaUrl }
                        val mangaToInsert = (fetchedDetails ?: SourceManga(url = mangaUrl, title = resolvedTitle, sourceId = matchingDynamic.id))
                            .let { if (it.title.isBlank()) it.copy(title = resolvedTitle) else it }
                        insertOrUpdateMangaInternal(mangaToInsert, matchingDynamic.id, forceFavorite = null)
                    }

                    database.transaction {
                        for ((idx, ch) in fresh.withIndex()) {
                            val existingCh = database.chapterQueries.getChapterByMangaIdAndUrl(mangaId, ch.url).executeAsOneOrNull()
                            database.chapterQueries.insertOrUpdateChapter(
                                id = existingCh?.id,
                                mangaId = mangaId,
                                url = ch.url,
                                name = ch.name,
                                scanlator = ch.scanlator,
                                read = existingCh?.read ?: 0L,
                                bookmark = existingCh?.bookmark ?: 0L,
                                lastPageRead = existingCh?.last_page_read ?: 0L,
                                chapterNumber = ch.chapterNumber.toDouble(),
                                sourceOrder = idx.toLong(),
                                dateFetch = currentTimeMillis(),
                                dateUpload = ch.dateUpload,
                                lastModifiedAt = currentTimeMillis(),
                                isUpdate = existingCh?.is_update ?: 0L
                            )
                        }
                    }
                    val updated = database.chapterQueries.getChaptersByMangaId(mangaId).executeAsList().map { it.toSourceChapter() }
                    emit(updated)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w("SqlDelightPanelRepository", "Error getting chapters from source ${matchingDynamic.name}: ${e::class.simpleName}")
                    if (cached.isEmpty()) emit(emptyList())
                }
            } else {
                val query = if (resolvedSourceId != null) {
                    database.chapterQueries.getChaptersBySourceAndMangaUrl(resolvedSourceId, mangaUrl)
                } else {
                    database.chapterQueries.getChaptersByMangaUrl(mangaUrl)
                }
                emitAll(
                    query.asFlow()
                        .mapToList(Dispatchers.Default)
                        .map { list -> list.map { it.toSourceChapter() } }
                )
            }
        }.flowOn(Dispatchers.Default)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun getPages(chapterUrl: String, sourceId: String?): Flow<List<SourcePage>> {
        val downloadedPages = downloadStorage?.getDownloadedPages(chapterUrl)
        if (!downloadedPages.isNullOrEmpty()) {
            return flowOf(downloadedPages)
        }

        return _dynamicSources
            .filter { it.isNotEmpty() }
            .flatMapLatest { _ ->
                flow {
                    val matching = findMatchingDynamicSource(chapterUrl, sourceId) as? ComicSource
                    if (matching != null) {
                        val pages = try {
                            matching.getPageList(SourceChapter(url = chapterUrl, name = ""))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            AppLogger.e("SqlDelightPanelRepository", "Exception in getPageList", e)
                            emptyList()
                        }
                        emit(pages)
                    } else {
                        emit(emptyList())
                    }
                }
            }.flowOn(Dispatchers.Default)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun getNovelContent(chapterUrl: String, sourceId: String?): Flow<NovelContent?> {
        val downloadedNovel = downloadStorage?.getDownloadedNovel(chapterUrl)
        if (downloadedNovel != null) {
            return flowOf(
                NovelContent(
                    chapterUrl = chapterUrl,
                    title = downloadedNovel.first,
                    htmlBody = downloadedNovel.second,
                    plainText = downloadedNovel.second
                )
            )
        }

        return _dynamicSources
            .filter { it.isNotEmpty() }
            .flatMapLatest { _ ->
                flow {
                    val matching = findMatchingDynamicSource(chapterUrl, sourceId) as? NovelSource
                    if (matching != null) {
                        val content = try {
                            matching.getChapterContent(SourceChapter(url = chapterUrl, name = ""))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                        emit(content)
                    } else {
                        emit(null)
                    }
                }
            }.flowOn(Dispatchers.Default)
    }

    override fun getAdaptation(manga: SourceManga): Flow<SourceManga?> {
        return flow {
            val cleanTitle = manga.title
                .replace(Regex("""(?i)\s*(\(Novel\)|\(Manhwa\)|\(Manga\)|\(Webtoon\)|\[Novel\]|\[Comic\])"""), "")
                .trim()
            val escapedTitle = escapeSqlLikeQuery(cleanTitle)
            val targetIsNovel = !manga.isNovel
            val matches = runCatching {
                database.mangaQueries.searchMangaByTitle(escapedTitle).executeAsList()
            }.getOrDefault(emptyList())
            val counterpart = matches.firstOrNull { it.is_novel == (if (targetIsNovel) 1L else 0L) && it.url != manga.url }?.toSourceManga()
            emit(counterpart)
        }.flowOn(Dispatchers.Default)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getTrending(): Flow<List<SourceManga>> {
        return _dynamicSources.flatMapLatest { sourceMap ->
            val sources = sourceMap.values.toList()
            if (sources.isEmpty()) {
                flowOf(emptyList())
            } else {
                flow {
                    val results = coroutineScope {
                        val parentJob = coroutineContext[Job]
                        sources.map { src ->
                            async(ioDispatcher) {
                                try {
                                    withTimeoutOrNull(8000L) {
                                        src.getPopular(1).mangas.take(5).map { manga ->
                                            if (manga.sourceId == 0L) manga.copy(sourceId = src.id) else manga
                                        }
                                    } ?: emptyList()
                                } catch (e: CancellationException) {
                                    if (parentJob?.isActive == false) throw e
                                    emptyList()
                                } catch (_: Exception) {
                                    emptyList()
                                }
                            }
                        }.awaitAll().flatten()
                    }
                    emit(results.distinctBy { it.sourceId to it.url })
                }.flowOn(ioDispatcher)
            }
        }
    }

    override fun getSources(): Flow<List<MockSourceInfo>> {
        return _dynamicSources.map { map ->
            map.values.map { src ->
                val type = if (src is NovelSource && src !is ComicSource) "Novel" else "Manga"
                val iconUrl = when (src) {
                    is core.extensions.js.JsExtensionSource -> src.manifest.iconUrl
                    is core.extensions.mangayomi.MangayomiSourceAdapter -> src.manifest.iconUrl
                    is core.extensions.lnreader.LNReaderSourceAdapter -> src.manifest.iconUrl
                    is core.extensions.paperback.PaperbackSourceAdapter -> src.manifest.iconUrl
                    else -> null
                }
                MockSourceInfo(
                    id = (src as? core.extensions.js.JsExtensionSource)?.manifest?.id ?: src.id.toString(),
                    name = src.name,
                    type = type,
                    languages = listOf(src.lang.uppercase()),
                    iconUrl = iconUrl,
                    isNsfw = src.isNsfw
                )
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getExtensions(): Flow<List<InstalledExtensionInfo>> {
        return _extensionInfoFlow.flatMapLatest { flow ->
            flow ?: flowOf(emptyList())
        }
    }

    override fun getUpdates(): Flow<List<MockUpdateGroup>> {
        return database.chapterQueries.getRecentLibraryUpdates(limit = 100L)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                if (rows.isEmpty()) return@map emptyList()
                val now = currentTimeMillis()
                val oneDay = 24 * 60 * 60 * 1000L
                val twoDays = 48 * 60 * 60 * 1000L

                val todayItems = mutableListOf<MockUpdateItem>()
                val yesterdayItems = mutableListOf<MockUpdateItem>()
                val earlierItems = mutableListOf<MockUpdateItem>()

                for (row in rows) {
                    val manga = SourceManga(
                        url = row.manga_url,
                        title = row.manga_title,
                        thumbnailUrl = row.manga_thumbnail,
                        isNovel = row.manga_is_novel == 1L,
                        sourceId = row.manga_source_id
                    )
                    val chapter = SourceChapter(
                        url = row.chapter_url,
                        name = row.chapter_name,
                        dateUpload = row.date_upload,
                        chapterNumber = row.chapter_number.toFloat()
                    )
                    val item = MockUpdateItem(manga = manga, chapter = chapter)
                    val diff = (now - row.date_fetch).coerceAtLeast(0L)
                    when {
                        diff < oneDay -> todayItems.add(item)
                        diff < twoDays -> yesterdayItems.add(item)
                        else -> earlierItems.add(item)
                    }
                }

                buildList {
                    if (todayItems.isNotEmpty()) add(MockUpdateGroup("Today", todayItems))
                    if (yesterdayItems.isNotEmpty()) add(MockUpdateGroup("Yesterday", yesterdayItems))
                    if (earlierItems.isNotEmpty()) add(MockUpdateGroup("Earlier", earlierItems))
                }
            }
    }

    override fun getUpdateErrors(): Flow<List<UpdateErrorEntry>> = _updateErrors.asStateFlow()

    override fun getUpcomingReleases(): Flow<List<UpcomingRelease>> {
        return database.chapterQueries.getLibraryReleaseTimestamps()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                if (rows.isEmpty()) return@map emptyList()
                val now = currentTimeMillis()
                rows.groupBy { it.manga_url }.values.mapNotNull { group ->
                    val first = group.first()
                    val status = runCatching { MangaStatus.valueOf(first.manga_status) }.getOrDefault(MangaStatus.UNKNOWN)
                    val prediction = ReleaseSchedulePredictor.predictNextRelease(
                        uploadTimestampsMs = group.map { it.date_upload },
                        nowMs = now,
                        status = status
                    ) ?: return@mapNotNull null
                    val manga = SourceManga(
                        url = first.manga_url,
                        title = first.manga_title,
                        thumbnailUrl = first.manga_thumbnail,
                        status = status,
                        isNovel = first.manga_is_novel == 1L,
                        sourceId = first.manga_source_id
                    )
                    UpcomingRelease(manga = manga, prediction = prediction)
                }.sortedWith(
                    compareBy<UpcomingRelease> { it.prediction.estimatedReleaseAtMs }
                        .thenBy { it.manga.title.lowercase() }
                )
            }
    }

    override suspend fun clearUpdateErrors() {
        _updateErrors.value = emptyList()
    }

    override suspend fun clearLibraryUpdates() {
        withContext(Dispatchers.Default) {
            database.chapterQueries.clearAllUpdates()
        }
    }

    override suspend fun refreshLibraryUpdates(): Int = refreshLibraryUpdatesInternal(targetMangaUrls = null)

    override suspend fun refreshFilteredLibraryUpdates(targetMangaUrls: Set<String>): Int =
        refreshLibraryUpdatesInternal(targetMangaUrls = targetMangaUrls)

    private suspend fun refreshLibraryUpdatesInternal(targetMangaUrls: Set<String>?): Int {
        return withContext(Dispatchers.Default) {
            val allLibraryRows = database.mangaQueries.getLibrary().executeAsList()
            val rowByUrl = allLibraryRows.associateBy { it.url }
            val filteredMangas = SmartUpdateCoordinator.filterLibraryForUpdate(
                mangas = allLibraryRows.map { it.toSourceManga() },
                targetMangaUrls = targetMangaUrls
            )
            val orderedMangas = SmartUpdateCoordinator.orderLibraryForSmartUpdates(filteredMangas)
            var newCount = 0
            val now = currentTimeMillis()
            val succeededUrls = mutableSetOf<String>()
            val newErrors = mutableListOf<UpdateErrorEntry>()

            for (manga in orderedMangas) {
                val mangaRow = rowByUrl[manga.url]
                val source = if (mangaRow != null) {
                    findMatchingDynamicSource(mangaRow.url, mangaRow.source_id.toString())
                } else {
                    null
                }
                if (mangaRow == null || source == null) {
                    newErrors.add(
                        UpdateErrorEntry(
                            manga = manga,
                            reason = "Source not installed or unavailable",
                            failedAtMs = now
                        )
                    )
                } else {
                    val fetchResult = runSuspendCatching {
                        source.getChapterList(manga)
                    }
                    val fetched = fetchResult.getOrNull()
                    if (fetched == null) {
                        newErrors.add(
                            UpdateErrorEntry(
                                manga = manga,
                                reason = SmartUpdateCoordinator.sanitizeErrorReason(fetchResult.exceptionOrNull()),
                                failedAtMs = now
                            )
                        )
                    } else {
                        succeededUrls.add(manga.url)
                        val hadExistingChapters = database.chapterQueries
                            .getChaptersByMangaId(mangaRow.id)
                            .executeAsList()
                            .isNotEmpty()

                        database.transaction {
                            for ((idx, ch) in fetched.withIndex()) {
                                val existingCh = database.chapterQueries
                                    .getChapterByMangaIdAndUrl(mangaRow.id, ch.url)
                                    .executeAsOneOrNull()
                                if (existingCh == null) {
                                    newCount++
                                }
                                database.chapterQueries.insertOrUpdateChapter(
                                    id = existingCh?.id,
                                    mangaId = mangaRow.id,
                                    url = ch.url,
                                    name = ch.name,
                                    scanlator = ch.scanlator,
                                    read = existingCh?.read ?: 0L,
                                    bookmark = existingCh?.bookmark ?: 0L,
                                    lastPageRead = existingCh?.last_page_read ?: 0L,
                                    chapterNumber = ch.chapterNumber.toDouble(),
                                    sourceOrder = idx.toLong(),
                                    dateFetch = existingCh?.date_fetch?.takeIf { it > 0L } ?: now,
                                    dateUpload = ch.dateUpload,
                                    lastModifiedAt = now,
                                    isUpdate = existingCh?.is_update ?: if (hadExistingChapters) 1L else 0L
                                )
                            }
                        }
                        kotlinx.coroutines.delay(150L)
                    }
                }
            }

            _updateErrors.value = SmartUpdateCoordinator.mergeUpdateErrors(
                existingErrors = _updateErrors.value,
                succeededUrls = succeededUrls,
                newErrors = newErrors
            )
            newCount
        }
    }

    override fun getHistory(): Flow<List<HistoryGroup>> {
        return database.historyQueries.getRecentHistory(limit = 100L)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                if (list.isEmpty()) return@map emptyList()

                val now = currentTimeMillis()
                val oneDay = 24 * 60 * 60 * 1000L
                val twoDays = 48 * 60 * 60 * 1000L

                val todayItems = mutableListOf<HistoryItem>()
                val yesterdayItems = mutableListOf<HistoryItem>()
                val earlierItems = mutableListOf<HistoryItem>()

                for (row in list) {
                    val manga = SourceManga(
                        url = row.manga_url,
                        title = row.manga_title,
                        thumbnailUrl = row.manga_thumbnail,
                        isNovel = row.manga_is_novel == 1L,
                        sourceId = row.manga_source_id
                    )
                    val chapter = SourceChapter(
                        url = row.chapter_url,
                        name = row.chapter_name,
                        chapterNumber = row.chapter_number.toFloat()
                    )
                    val item = HistoryItem(
                        id = row.history_id,
                        manga = manga,
                        chapter = chapter,
                        readAt = row.read_at,
                        lastPageRead = row.last_page_read.toInt()
                    )
                    val diff = now - row.read_at
                    when {
                        diff < oneDay -> todayItems.add(item)
                        diff < twoDays -> yesterdayItems.add(item)
                        else -> earlierItems.add(item)
                    }
                }

                val groups = mutableListOf<HistoryGroup>()
                if (todayItems.isNotEmpty()) groups.add(HistoryGroup("Today", todayItems))
                if (yesterdayItems.isNotEmpty()) groups.add(HistoryGroup("Yesterday", yesterdayItems))
                if (earlierItems.isNotEmpty()) groups.add(HistoryGroup("Earlier", earlierItems))
                groups
            }
    }

    override fun getRecentlyReadManga(limit: Long): Flow<List<HistoryItem>> {
        return database.historyQueries.getRecentlyReadManga(limit = limit)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.mapNotNull { row ->
                    val manga = SourceManga(
                        url = row.manga_url,
                        title = row.manga_title,
                        thumbnailUrl = row.manga_thumbnail,
                        author = row.manga_author,
                        artist = row.manga_artist,
                        description = row.manga_description,
                        genres = row.manga_genres?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
                        status = try { MangaStatus.valueOf(row.manga_status) } catch (_: Exception) { MangaStatus.UNKNOWN },
                        isNovel = row.manga_is_novel == 1L,
                        sourceId = row.manga_source_id
                    )
                    val resolvedChapter: SourceChapter
                    val resolvedPage: Int
                    if (row.chapter_read == 0L) {
                        resolvedChapter = SourceChapter(
                            url = row.chapter_url,
                            name = row.chapter_name,
                            dateUpload = row.chapter_date_upload,
                            chapterNumber = row.chapter_number.toFloat()
                        )
                        resolvedPage = row.chapter_last_page_read.toInt().coerceAtLeast(0)
                    } else {
                        val nextRow = database.chapterQueries
                            .getNextUnreadChapterForManga(row.manga_id, row.chapter_number)
                            .executeAsOneOrNull()
                        if (nextRow != null) {
                            resolvedChapter = nextRow.toSourceChapter()
                            resolvedPage = nextRow.last_page_read.toInt().coerceAtLeast(0)
                        } else {
                            resolvedChapter = SourceChapter(
                                url = row.chapter_url,
                                name = row.chapter_name,
                                dateUpload = row.chapter_date_upload,
                                chapterNumber = row.chapter_number.toFloat()
                            )
                            resolvedPage = row.chapter_last_page_read.toInt().coerceAtLeast(0)
                        }
                    }
                    HistoryItem(
                        id = 0L,
                        manga = manga,
                        chapter = resolvedChapter,
                        readAt = row.last_read_at ?: 0L,
                        lastPageRead = resolvedPage
                    )
                }
            }
    }

    override suspend fun deleteHistoryItem(historyId: Long) {
        withContext(Dispatchers.Default) {
            database.historyQueries.deleteHistoryById(historyId)
        }
    }

    override suspend fun clearAllHistory() {
        withContext(Dispatchers.Default) {
            database.historyQueries.clearAllHistory()
        }
    }

    override fun getDownloads(): Flow<List<MockDownloadItem>> {
        return (downloadManager?.queue ?: flowOf(emptyList())).map { list ->
            list.map { job ->
                MockDownloadItem(
                    id = job.id,
                    manga = job.manga,
                    chapter = job.chapter,
                    progress = job.progress,
                    downloadedBytes = job.downloadedBytes,
                    totalBytes = job.totalBytes,
                    etaMinutes = if (job.etaSeconds > 0) (job.etaSeconds + 59) / 60 else 0,
                    isPaused = job.isPaused
                )
            }
        }
    }

    override fun getStorageInfo(): Flow<StorageInfo> {
        return downloadManager?.storageInfo ?: flowOf(StorageInfo())
    }

    override fun enqueueDownload(manga: SourceManga, chapter: SourceChapter) {
        val sid = manga.sourceId.takeIf { it != 0L }?.toString()
        val source = resolveSource(sid, manga.url, chapter.url)
        downloadManager?.enqueueDownload(manga, chapter, source)
    }

    override fun toggleDownloadPause(chapterUrl: String) {
        downloadManager?.togglePause(chapterUrl)
    }

    override fun cancelDownload(chapterUrl: String) {
        downloadManager?.cancelDownload(chapterUrl)
    }

    override fun isChapterDownloaded(chapterUrl: String): Boolean {
        return downloadStorage?.isChapterDownloaded(chapterUrl) ?: false
    }

    // ── Backup / Restore ────────────────────────────────────────────────────

    override suspend fun exportLibraryJson(): String =
        BackupEngine.exportJson(this, nowMs = currentTimeMillis(), readerPrefsRepository = data.settings.SqlDelightReaderPrefsRepository(database, settingsRepository))

    override suspend fun importLibraryJson(json: String): Int =
        BackupEngine.importJson(json, this, readerPrefsRepository = data.settings.SqlDelightReaderPrefsRepository(database, settingsRepository))

    override fun searchManga(
        query: String,
        sourceId: String?,
        filters: BrowseFilters
    ): Flow<List<SourceManga>> {
        val matchingDynamic = findMatchingDynamicSource(query, sourceId)
        if (matchingDynamic != null) {
            return flow {
                val results = try {
                    matchingDynamic.search(query, 1, emptyList()).mangas.map { manga ->
                        if (manga.sourceId == 0L) manga.copy(sourceId = matchingDynamic.id) else manga
                    }
                } catch (_: Exception) {
                    emptyList()
                }
                emit(results)
            }.flowOn(Dispatchers.Default)
        }

        // Global search across all registered dynamic sources + local library
        val sources = _dynamicSources.value.values.toList()
        if (sources.isNotEmpty()) {
            return flow {
                val remoteResults = mutableListOf<SourceManga>()
                coroutineScope {
                    val deferreds = sources.map { src ->
                        async(Dispatchers.Default) {
                            try {
                                withTimeoutOrNull(8000L) {
                                    src.search(query, 1, emptyList()).mangas.map { manga ->
                                        if (manga.sourceId == 0L) manga.copy(sourceId = src.id) else manga
                                    }
                                } ?: emptyList()
                            } catch (_: Exception) {
                                emptyList()
                            }
                        }
                    }
                    deferreds.awaitAll().forEach { remoteResults.addAll(it) }
                }

                val localResults = try {
                    database.mangaQueries.getLibrary().executeAsList()
                        .map { it.toSourceManga() }
                        .filter { it.title.contains(query, ignoreCase = true) }
                } catch (_: Exception) {
                    emptyList()
                }
                val combined = (remoteResults + localResults).distinctBy { it.sourceId to it.url }
                emit(combined)
            }.flowOn(Dispatchers.Default)
        }

        return database.mangaQueries.getLibrary()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list ->
                list.map { it.toSourceManga() }
                    .filter { it.title.contains(query, ignoreCase = true) }
            }
    }

    override fun getSourceCatalogue(
        sourceId: String,
        page: Int,
        query: String,
        filters: BrowseFilters
    ): Flow<List<SourceManga>> {
        val matchingDynamic = findMatchingDynamicSource("", sourceId)
        if (matchingDynamic != null) {
            return flow {
                val results: List<SourceManga> = try {
                    val pageResult = if (query.isNotBlank()) {
                        matchingDynamic.search(query, page, emptyList()).mangas
                    } else if (filters.sortBy == BrowseSortOrder.LATEST) {
                        matchingDynamic.getLatestUpdates(page).mangas
                    } else {
                        matchingDynamic.getPopular(page).mangas
                    }
                    AppLogger.d("SqlDelightPanelRepository", "Source $sourceId returned ${pageResult.size} mangas")
                    pageResult.map { manga ->
                        if (manga.sourceId == 0L) manga.copy(sourceId = matchingDynamic.id) else manga
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLogger.w("SqlDelightPanelRepository", "Error fetching catalogue for source $sourceId: ${e::class.simpleName}")
                    emptyList()
                }
                emit(results)
            }.flowOn(Dispatchers.Default)
        }
        return flowOf(emptyList())
    }

    override fun registerSource(source: ContentSource) {
        _dynamicSources.value = _dynamicSources.value + (source.id to source)
    }

    override fun unregisterSource(sourceId: Long) {
        _dynamicSources.value = _dynamicSources.value - sourceId
    }

    override fun getRegisteredSources(): List<ContentSource> = _dynamicSources.value.values.toList()

    override suspend fun toggleFavorite(manga: SourceManga, isFavorite: Boolean) {
        withContext(Dispatchers.Default) {
            val existing = if (manga.sourceId != 0L) {
                database.mangaQueries.getMangaBySourceAndUrl(manga.sourceId, manga.url).executeAsOneOrNull()
            } else {
                database.mangaQueries.getMangaByUrl(manga.url).executeAsOneOrNull()
            }
            val preservedSourceId = existing?.source_id?.takeIf { it != 0L } ?: manga.sourceId
            insertOrUpdateMangaInternal(manga, sourceId = preservedSourceId, forceFavorite = isFavorite)
            if (!isFavorite) {
                downloadManager?.cancelDownloadsForManga(manga.url)
            }
        }
    }

    override suspend fun getSavedChapterPage(chapterUrl: String): Int {
        return withContext(Dispatchers.Default) {
            database.chapterQueries.getChapterByUrl(chapterUrl).executeAsOneOrNull()
                ?.last_page_read?.toInt()?.coerceAtLeast(0) ?: 0
        }
    }

    override suspend fun updateChapterProgress(chapterUrl: String, page: Int, isRead: Boolean) {
        if (settingsRepository?.incognitoMode?.value == true) return
        withContext(Dispatchers.Default) {
            val existing = database.chapterQueries.getChapterByUrl(chapterUrl).executeAsOneOrNull()
            val wasAlreadyRead = existing?.read == 1L
            val finalRead = wasAlreadyRead || isRead
            val now = currentTimeMillis()
            if (existing != null) {
                database.chapterQueries.updateChapterProgressByMangaIdAndUrl(
                    read = if (finalRead) 1L else 0L,
                    lastPageRead = page.toLong().coerceAtLeast(0L),
                    lastModifiedAt = now,
                    mangaId = existing.manga_id,
                    url = chapterUrl
                )
            } else {
                database.chapterQueries.updateChapterProgress(
                    read = if (finalRead) 1L else 0L,
                    lastPageRead = page.toLong().coerceAtLeast(0L),
                    lastModifiedAt = now,
                    url = chapterUrl
                )
            }
            if (existing != null && !wasAlreadyRead) {
                database.historyQueries.upsertHistory(
                    chapterId = existing.id,
                    readAt = now,
                    timeRead = 60L
                )
            }
            if (isRead) {
                deleteDownloadedChapterIfEnabled(chapterUrl)
            }
        }
    }

    private fun deleteDownloadedChapterIfEnabled(chapterUrl: String) {
        if (settingsRepository?.deleteAfterReading?.value != true) return
        val isDownloaded = downloadStorage?.isChapterDownloaded(chapterUrl) == true ||
            downloadManager?.isChapterDownloaded(chapterUrl) == true
        if (!isDownloaded) return

        if (downloadManager != null) {
            downloadManager.deleteDownloadedChapter(chapterUrl)
        } else {
            downloadStorage?.deleteChapter(chapterUrl)
        }
    }

    override suspend fun recordHistory(chapterUrl: String) {
        if (settingsRepository?.incognitoMode?.value == true) return
        withContext(Dispatchers.Default) {
            val chapter = database.chapterQueries.getChapterByUrl(chapterUrl).executeAsOneOrNull()
            if (chapter != null) {
                database.historyQueries.upsertHistory(
                    chapterId = chapter.id,
                    readAt = currentTimeMillis(),
                    timeRead = 30L
                )
            }
        }
    }

    override fun getReadChapterUrls(mangaUrl: String): Flow<Set<String>> {
        return database.chapterQueries.getChaptersByMangaUrl(mangaUrl)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { chapters ->
                chapters.filter { it.read == 1L }.map { it.url }.toSet()
            }
    }

    override suspend fun markChaptersRead(chapterUrls: List<String>, isRead: Boolean) {
        if (chapterUrls.isEmpty()) return
        withContext(Dispatchers.Default) {
            val now = currentTimeMillis()
            val readFlag = if (isRead) 1L else 0L
            database.transaction {
                chapterUrls.forEach { url ->
                    val existing = database.chapterQueries.getChapterByUrl(url).executeAsOneOrNull()
                    if (existing != null) {
                        database.chapterQueries.updateChapterProgressByMangaIdAndUrl(
                            read = readFlag,
                            lastPageRead = 0L,
                            lastModifiedAt = now,
                            mangaId = existing.manga_id,
                            url = url
                        )
                    } else {
                        database.chapterQueries.updateChapterProgress(
                            read = readFlag,
                            lastPageRead = 0L,
                            lastModifiedAt = now,
                            url = url
                        )
                    }
                }
            }
            if (isRead) {
                chapterUrls.forEach(::deleteDownloadedChapterIfEnabled)
            }
        }
    }

    override fun isChapterBookmarked(chapterUrl: String): Flow<Boolean> {
        return database.chapterQueries.getChapterByUrl(chapterUrl)
            .asFlow()
            .mapToOneOrNull(Dispatchers.Default)
            .map { it?.bookmark == 1L }
    }

    override fun getBookmarkedChapterUrls(mangaUrl: String): Flow<Set<String>> {
        return database.chapterQueries.getChaptersByMangaUrl(mangaUrl)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { chapters ->
                chapters.filter { it.bookmark == 1L }.map { it.url }.toSet()
            }
    }

    override suspend fun setChapterBookmark(chapterUrl: String, isBookmarked: Boolean) {
        withContext(Dispatchers.Default) {
            val existing = database.chapterQueries.getChapterByUrl(chapterUrl).executeAsOneOrNull()
            if (existing != null) {
                database.chapterQueries.setChapterBookmarkByMangaIdAndUrl(
                    bookmark = if (isBookmarked) 1L else 0L,
                    mangaId = existing.manga_id,
                    url = chapterUrl
                )
            } else {
                database.chapterQueries.setChapterBookmark(
                    bookmark = if (isBookmarked) 1L else 0L,
                    url = chapterUrl
                )
            }
        }
    }

    override suspend fun getChapterStatesForBackup(mangaUrl: String): List<data.backup.BackupChapterState> {
        return withContext(Dispatchers.Default) {
            database.chapterQueries.getChaptersByMangaUrl(mangaUrl)
                .executeAsList()
                .filter { it.read == 1L || it.bookmark == 1L || it.last_page_read > 0L }
                .map { ch ->
                    data.backup.BackupChapterState(
                        mangaUrl = mangaUrl,
                        chapterUrl = ch.url,
                        name = ch.name,
                        chapterNumber = ch.chapter_number.toFloat(),
                        read = ch.read == 1L,
                        bookmark = ch.bookmark == 1L,
                        lastPageRead = ch.last_page_read.toInt()
                    )
                }
        }
    }

    override suspend fun restoreChapterProgress(
        mangaUrl: String,
        chapterUrl: String,
        chapterName: String,
        chapterNumber: Float,
        lastPageRead: Int,
        isRead: Boolean?,
        isBookmarked: Boolean?,
        readAt: Long?
    ) {
        withContext(Dispatchers.Default) {
            val existingManga = database.mangaQueries.getMangaByUrl(mangaUrl).executeAsOneOrNull()
            val mangaId = existingManga?.id ?: insertOrUpdateMangaInternal(
                SourceManga(url = mangaUrl, title = mangaUrl.substringAfterLast('/'), sourceId = 0L),
                sourceId = 0L,
                forceFavorite = null
            )
            val existingChapter = database.chapterQueries.getChapterByMangaIdAndUrl(mangaId, chapterUrl).executeAsOneOrNull()

            val mergedRead = when (isRead) {
                true -> 1L
                false -> if (existingChapter?.read == 1L) 1L else 0L
                null -> existingChapter?.read ?: 0L
            }
            val mergedBookmark = when (isBookmarked) {
                true -> 1L
                false -> if (existingChapter?.bookmark == 1L) 1L else 0L
                null -> existingChapter?.bookmark ?: 0L
            }
            val mergedPage = maxOf(existingChapter?.last_page_read ?: 0L, lastPageRead.toLong().coerceAtLeast(0L))
            val resolvedName = chapterName.takeIf { it.isNotBlank() } ?: existingChapter?.name ?: chapterUrl
            val resolvedNumber = if (chapterNumber >= 0f) chapterNumber.toDouble() else (existingChapter?.chapter_number ?: -1.0)
            val now = currentTimeMillis()

            database.chapterQueries.insertOrUpdateChapter(
                id = existingChapter?.id,
                mangaId = existingChapter?.manga_id ?: mangaId,
                url = chapterUrl,
                name = resolvedName,
                scanlator = existingChapter?.scanlator,
                read = mergedRead,
                bookmark = mergedBookmark,
                lastPageRead = mergedPage,
                chapterNumber = resolvedNumber,
                sourceOrder = existingChapter?.source_order ?: 0L,
                dateFetch = existingChapter?.date_fetch ?: now,
                dateUpload = existingChapter?.date_upload ?: 0L,
                lastModifiedAt = now,
                isUpdate = existingChapter?.is_update ?: 0L
            )

            if (readAt != null && readAt > 0L) {
                val targetChapter = database.chapterQueries.getChapterByMangaIdAndUrl(
                    existingChapter?.manga_id ?: mangaId,
                    chapterUrl
                ).executeAsOneOrNull()
                if (targetChapter != null) {
                    database.historyQueries.upsertHistory(
                        chapterId = targetChapter.id,
                        readAt = readAt,
                        timeRead = 60L
                    )
                }
            }
        }
    }

    private fun Mangas.toSourceManga(): SourceManga = SourceManga(
        url = url,
        title = title,
        artist = artist,
        author = author,
        description = description,
        genres = genres?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
        status = try { MangaStatus.valueOf(status) } catch (_: Exception) { MangaStatus.UNKNOWN },
        thumbnailUrl = thumbnail_url,
        isNovel = is_novel == 1L,
        sourceId = source_id
    )

    private fun Chapters.toSourceChapter(): SourceChapter = SourceChapter(
        url = url,
        name = name,
        dateUpload = date_upload,
        chapterNumber = chapter_number.toFloat(),
        scanlator = scanlator,
        isBookmarked = bookmark != 0L
    )

    private fun GetContinueReading.toPair(): Pair<SourceManga, SourceChapter> {
        val manga = SourceManga(
            url = manga_url,
            title = manga_title,
            artist = manga_artist,
            author = manga_author,
            description = manga_description,
            genres = manga_genres?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList(),
            status = try { MangaStatus.valueOf(manga_status) } catch (_: Exception) { MangaStatus.UNKNOWN },
            thumbnailUrl = manga_thumbnail,
            isNovel = manga_is_novel == 1L,
            sourceId = manga_source_id
        )
        val chapter = SourceChapter(
            url = chapter_url,
            name = chapter_name,
            chapterNumber = chapter_number.toFloat(),
            dateUpload = chapter_date_upload
        )
        return Pair(manga, chapter)
    }
}

/**
 * Escapes SQL LIKE wildcards (`\`, `%`, `_`) using `\` as the escape character.
 */
internal fun escapeSqlLikeQuery(query: String): String =
    query
        .replace("\\", "\\\\")
        .replace("%", "\\%")
        .replace("_", "\\_")
