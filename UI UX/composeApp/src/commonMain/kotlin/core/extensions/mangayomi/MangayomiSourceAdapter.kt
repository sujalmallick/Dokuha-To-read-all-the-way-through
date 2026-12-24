package core.extensions.mangayomi

import core.extensions.js.JsBridge
import core.extensions.js.JsEnginePool
import core.platform.currentTimeMillis
import core.source.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*

@Serializable
data class MangayomiManifest(
    val id: Long,
    val name: String,
    val baseUrl: String,
    val lang: String,
    val version: String,
    val isNovel: Boolean = false,
    val isNsfw: Boolean = false,
    val script: String,
    val iconUrl: String? = null
) {
    fun toJson(): String = buildJsonObject {
        put("id", id)
        put("name", name)
        put("baseUrl", baseUrl)
        put("lang", lang)
        put("version", version)
        put("isNovel", isNovel)
        put("isNsfw", isNsfw)
    }.toString()
}

/**
 * Adapter integrating Mangayomi JavaScript scrapers into Dokuha's [ComicSource] and [NovelSource] contracts.
 * Evaluates scripts within [JsEnginePool] without modifying upstream source code, and caches title details for 60s.
 */
class MangayomiSourceAdapter(
    val manifest: MangayomiManifest,
    private val enginePool: JsEnginePool,
    private val bridge: JsBridge
) : ComicSource, NovelSource {

    override val id: Long = manifest.id
    override val name: String = manifest.name
    override val baseUrl: String = manifest.baseUrl
    override val lang: String = manifest.lang
    override val isNsfw: Boolean = manifest.isNsfw

    // 60-second in-memory Detail Cache to eliminate duplicate HTTP requests between details & chapters
    private var cachedDetailUrl: String? = null
    private var cachedDetailJson: JsonObject? = null
    private var cachedDetailTimestamp: Long = 0L
    private val cacheMutex = Mutex()

    private suspend fun fetchOrGetDetail(url: String): JsonObject = cacheMutex.withLock {
        val now = currentTimeMillis()
        val cached = cachedDetailJson
        if (cachedDetailUrl == url && (now - cachedDetailTimestamp) < 60_000L && cached != null) {
            return cached
        }
        val result = enginePool.withEngine(id, { initEngine(it) }) { engine ->
            engine.callFunction("extention.getDetail", url)
        }
        val json = try {
            Json.parseToJsonElement(result) as? JsonObject
        } catch (_: Exception) {
            null
        }
        if (json != null && json.isNotEmpty()) {
            cachedDetailUrl = url
            cachedDetailJson = json
            cachedDetailTimestamp = now
            json
        } else {
            buildJsonObject {}
        }
    }

    private suspend fun initEngine(engine: core.extensions.js.JsEngine) {
        bridge.registerFunctions(engine, id)
        engine.evaluate(bridge.getPreambleScript(id))
        engine.setGlobalVariable("__mangayomi_source_meta", manifest.toJson())
        engine.setGlobalVariable("__mangayomi_source_baseUrl", Json.encodeToString(manifest.baseUrl))
        engine.setGlobalVariable("__dokuha_source_id", id.toString())
        engine.evaluate(manifest.script)
        engine.evaluate("var extention = new DefaultExtension();")
    }

    override suspend fun getPopular(page: Int): MangasPage = enginePool.withEngine(id, { initEngine(it) }) { engine ->
        val result = engine.callFunction("extention.getPopular", page)
        parseCatalogResult(result)
    }

    override suspend fun getLatestUpdates(page: Int): MangasPage = enginePool.withEngine(id, { initEngine(it) }) { engine ->
        val result = engine.callFunction("extention.getLatestUpdates", page)
        parseCatalogResult(result)
    }

    override suspend fun search(query: String, page: Int, filters: List<SourceFilter>): MangasPage = enginePool.withEngine(id, { initEngine(it) }) { engine ->
        val result = engine.callFunction("extention.search", query, page, "[]")
        parseCatalogResult(result)
    }

    override suspend fun getMangaDetails(manga: SourceManga): SourceManga {
        val json = fetchOrGetDetail(manga.url)
        return manga.copy(
            title = json["name"]?.jsonPrimitive?.contentOrNull ?: manga.title,
            thumbnailUrl = json["imageUrl"]?.jsonPrimitive?.contentOrNull ?: manga.thumbnailUrl,
            description = json["description"]?.jsonPrimitive?.contentOrNull,
            author = json["author"]?.jsonPrimitive?.contentOrNull,
            artist = json["artist"]?.jsonPrimitive?.contentOrNull,
            status = mapStatus(json["status"]?.jsonPrimitive?.intOrNull ?: 5),
            sourceId = this.id
        )
    }

    override suspend fun getChapterList(manga: SourceManga): List<SourceChapter> {
        val json = fetchOrGetDetail(manga.url)
        val chapters = json["chapters"] as? JsonArray ?: return emptyList()
        return chapters.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            SourceChapter(
                url = obj["url"]?.jsonPrimitive?.contentOrNull ?: "",
                name = obj["name"]?.jsonPrimitive?.contentOrNull ?: "Chapter",
                dateUpload = obj["dateUpload"]?.jsonPrimitive?.longOrNull ?: 0L,
                chapterNumber = obj["chapterNumber"]?.jsonPrimitive?.floatOrNull ?: -1f,
                scanlator = obj["scanlator"]?.jsonPrimitive?.contentOrNull
            )
        }
    }

    override suspend fun getPageList(chapter: SourceChapter): List<SourcePage> = enginePool.withEngine(id, { initEngine(it) }) { engine ->
        val result = engine.callFunction("extention.getPageList", chapter.url)
        val arr = Json.parseToJsonElement(result).jsonArray
        arr.mapIndexed { idx, el ->
            val pageUrl = if (el is JsonObject) {
                el["url"]?.jsonPrimitive?.content ?: ""
            } else {
                el.jsonPrimitive.content
            }
            SourcePage(index = idx, url = pageUrl, imageUrl = pageUrl)
        }
    }

    override suspend fun getChapterContent(chapter: SourceChapter): NovelContent = enginePool.withEngine(id, { initEngine(it) }) { engine ->
        val result = engine.callFunction("extention.getHtmlContent", chapter.name, chapter.url)
        val html = try {
            Json.parseToJsonElement(result).jsonPrimitive.content
        } catch (_: Exception) {
            result
        }
        NovelContent(
            chapterUrl = chapter.url,
            title = chapter.name,
            htmlBody = html,
            plainText = html.replace(Regex("<[^>]*>"), "").trim()
        )
    }

    private fun mapStatus(statusInt: Int): MangaStatus = when (statusInt) {
        0 -> MangaStatus.ONGOING
        1 -> MangaStatus.COMPLETED
        2 -> MangaStatus.ON_HIATUS
        3 -> MangaStatus.CANCELLED
        4 -> MangaStatus.PUBLISHING_FINISHED
        else -> MangaStatus.UNKNOWN
    }

    private fun parseCatalogResult(result: String?): MangasPage {
        if (result.isNullOrBlank() || result == "null" || result == "undefined") {
            return MangasPage(mangas = emptyList(), hasNextPage = false)
        }
        val element = try {
            Json.parseToJsonElement(result)
        } catch (_: Exception) {
            return MangasPage(mangas = emptyList(), hasNextPage = false)
        }
        val json = element as? JsonObject ?: return MangasPage(mangas = emptyList(), hasNextPage = false)
        val hasNext = json["hasNextPage"]?.jsonPrimitive?.booleanOrNull ?: false
        val list = json["list"]?.jsonArray ?: JsonArray(emptyList())
        val mangas = list.mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val url = obj["link"]?.jsonPrimitive?.contentOrNull
                ?: obj["url"]?.jsonPrimitive?.contentOrNull
                ?: return@mapNotNull null
            val title = obj["name"]?.jsonPrimitive?.contentOrNull ?: "Unknown"
            val thumb = obj["imageUrl"]?.jsonPrimitive?.contentOrNull
            SourceManga(
                url = url,
                title = title,
                thumbnailUrl = thumb,
                isNovel = manifest.isNovel,
                sourceId = this.id
            )
        }
        return MangasPage(mangas = mangas, hasNextPage = hasNext)
    }
}
