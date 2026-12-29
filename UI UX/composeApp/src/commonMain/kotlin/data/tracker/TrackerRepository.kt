package data.tracker

import core.platform.BuildEnvironment
import core.storage.KeyValueStorage
import core.storage.SecureStorage
import core.util.runSuspendCatching
import data.profile.TrackerAccount
import data.profile.TrackerService
import io.ktor.client.HttpClient
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.http.parameters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

class TrackerAuthExpiredException(
    val service: TrackerService,
    override val message: String
) : IllegalStateException(message)

enum class TrackReadingStatus(
    val label: String,
    val anilistValue: String,
    val malValue: String,
    val kitsuValue: String
) {
    READING("Reading", "CURRENT", "reading", "current"),
    COMPLETED("Completed", "COMPLETED", "completed", "completed"),
    ON_HOLD("On Hold", "PAUSED", "on_hold", "on_hold"),
    DROPPED("Dropped", "DROPPED", "dropped", "dropped"),
    PLAN_TO_READ("Plan to Read", "PLANNING", "plan_to_read", "planned")
}

@Serializable
data class TrackSearchResult(
    val remoteId: Long,
    val title: String,
    val totalChapters: Int? = null,
    val coverUrl: String? = null,
    val service: TrackerService
)

@Serializable
data class TrackBinding(
    val mangaUrl: String,
    val service: TrackerService,
    val remoteId: Long,
    val remoteTitle: String,
    val status: TrackReadingStatus = TrackReadingStatus.READING,
    val lastChapterRead: Int = 0,
    val totalChapters: Int? = null
)

/**
 * Repository interface for managing manga/novel tracking services (AniList, MyAnimeList, Kitsu).
 */
interface TrackerRepository {
    val trackers: StateFlow<List<TrackerAccount>>
    val isDebugStubEnabled: Boolean

    fun toggleDebugConnection(service: TrackerService)
    fun disconnect(service: TrackerService)

    suspend fun connectWithToken(service: TrackerService, accessToken: String): Result<TrackerAccount> =
        Result.failure(UnsupportedOperationException("Not implemented"))

    suspend fun searchMedia(service: TrackerService, query: String): Result<List<TrackSearchResult>> =
        Result.success(emptyList())

    suspend fun syncProgress(binding: TrackBinding): Result<TrackBinding> =
        Result.success(binding)

    fun getBinding(mangaUrl: String, service: TrackerService): TrackBinding? = null
    fun saveBinding(binding: TrackBinding) {}
}

/**
 * Production implementation of TrackerRepository supporting AniList GraphQL and MyAnimeList v2 REST.
 */
class ProductionTrackerRepository(
    private val secureStorage: SecureStorage? = null,
    private val isDebug: Boolean = BuildEnvironment.isDebug,
    private val httpClient: HttpClient? = null,
    private val keyValueStorage: KeyValueStorage? = null,
    ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = kotlinx.coroutines.Dispatchers.Default
) : TrackerRepository {

    private val json = Json { ignoreUnknownKeys = true }
    override val isDebugStubEnabled: Boolean = isDebug
    private val scope = kotlinx.coroutines.CoroutineScope(ioDispatcher + kotlinx.coroutines.SupervisorJob())
    private val mutatedServices = mutableSetOf<TrackerService>()

    private val _trackers = MutableStateFlow(
        TrackerService.entries.map { service ->
            TrackerAccount(service = service, isConnected = false, username = null)
        }
    )
    override val trackers: StateFlow<List<TrackerAccount>> = _trackers.asStateFlow()

    init {
        if (secureStorage != null || keyValueStorage != null) {
            scope.launch {
                val loaded = TrackerService.entries.associateWith { service ->
                    val connected = !secureStorage?.getSecret(tokenKey(service)).isNullOrBlank()
                    val user = keyValueStorage?.getString(usernameKey(service), "")?.takeIf { it.isNotBlank() }
                    connected to user
                }
                _trackers.value = _trackers.value.map { current ->
                    if (current.service in mutatedServices) {
                        current
                    } else {
                        val (connected, user) = loaded[current.service] ?: (false to null)
                        current.copy(isConnected = connected, username = user)
                    }
                }
            }
        }
    }

    override fun toggleDebugConnection(service: TrackerService) {
        if (!isDebugStubEnabled) return
        mutatedServices.add(service)

        val updated = _trackers.value.map { account ->
            if (account.service == service) {
                val nextConnected = !account.isConnected
                account.copy(
                    isConnected = nextConnected,
                    username = if (nextConnected) "dev_user_${service.name.lowercase()}" else null
                )
            } else {
                account
            }
        }
        _trackers.value = updated
    }

    override fun disconnect(service: TrackerService) {
        mutatedServices.add(service)
        secureStorage?.removeSecret(tokenKey(service))
        keyValueStorage?.putString(usernameKey(service), "")
        keyValueStorage?.putString(userIdKey(service), "")

        _trackers.value = _trackers.value.map { account ->
            if (account.service == service) {
                account.copy(isConnected = false, username = null)
            } else {
                account
            }
        }
    }

    override suspend fun connectWithToken(service: TrackerService, accessToken: String): Result<TrackerAccount> {
        val cleanToken = accessToken.trim()
        if (cleanToken.isBlank()) {
            return Result.failure(IllegalArgumentException("Token cannot be empty"))
        }
        val client = httpClient ?: return Result.failure(IllegalStateException("Network client unavailable"))

        return runSuspendCatching {
            var kitsuUserId: String? = null
            val username = when (service) {
                TrackerService.ANILIST -> {
                    val body = buildJsonObject {
                        put("query", "query { Viewer { id name } }")
                    }.toString()
                    val response = client.post("https://graphql.anilist.co") {
                        header(HttpHeaders.Authorization, "Bearer $cleanToken")
                        contentType(ContentType.Application.Json)
                        setBody(body)
                    }
                    if (!response.status.isSuccess()) {
                        error("AniList authentication failed (${response.status.value})")
                    }
                    val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
                    root["data"]?.jsonObject?.get("Viewer")?.jsonObject?.get("name")?.jsonPrimitive?.content
                        ?: error("Invalid AniList viewer response")
                }
                TrackerService.MY_ANIME_LIST -> {
                    val response = client.get("https://api.myanimelist.net/v2/users/@me") {
                        header(HttpHeaders.Authorization, "Bearer $cleanToken")
                    }
                    if (!response.status.isSuccess()) {
                        error("MyAnimeList authentication failed (${response.status.value})")
                    }
                    val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
                    root["name"]?.jsonPrimitive?.content ?: error("Invalid MyAnimeList user response")
                }
                TrackerService.KITSU -> {
                    val response = client.get("https://kitsu.io/api/edge/users") {
                        header(HttpHeaders.Authorization, "Bearer $cleanToken")
                        header(HttpHeaders.Accept, "application/vnd.api+json")
                        parameter("filter[self]", "true")
                    }
                    if (!response.status.isSuccess()) {
                        failForHttpStatus(service, response.status, "Kitsu authentication failed")
                    }
                    val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
                    val firstUser = root["data"]?.jsonArray?.firstOrNull()?.jsonObject
                        ?: error("Invalid Kitsu user response")
                    kitsuUserId = firstUser["id"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                    val attrs = firstUser["attributes"]?.jsonObject
                    attrs?.get("name")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                        ?: attrs?.get("slug")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                        ?: error("Invalid Kitsu user profile")
                }
            }

            secureStorage?.putSecret(tokenKey(service), cleanToken)
            keyValueStorage?.putString(usernameKey(service), username)
            kitsuUserId?.let { keyValueStorage?.putString(userIdKey(service), it) }
            val connectedAccount = TrackerAccount(service = service, isConnected = true, username = username)
            _trackers.value = _trackers.value.map { if (it.service == service) connectedAccount else it }
            connectedAccount
        }
    }

    override suspend fun searchMedia(service: TrackerService, query: String): Result<List<TrackSearchResult>> {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return Result.success(emptyList())
        val client = httpClient ?: return Result.failure(IllegalStateException("Network client unavailable"))

        return runSuspendCatching {
            when (service) {
                TrackerService.ANILIST -> {
                    val gql = """
                        query (${'$'}search: String) {
                          Page(perPage: 10) {
                            media(search: ${'$'}search, type: MANGA) {
                              id
                              chapters
                              title { romaji english }
                              coverImage { medium }
                            }
                          }
                        }
                    """.trimIndent()
                    val payload = buildJsonObject {
                        put("query", gql)
                        put("variables", buildJsonObject { put("search", cleanQuery) })
                    }.toString()
                    val response = client.post("https://graphql.anilist.co") {
                        secureStorage?.getSecret(tokenKey(service))?.takeIf { it.isNotBlank() }?.let {
                            header(HttpHeaders.Authorization, "Bearer $it")
                        }
                        contentType(ContentType.Application.Json)
                        setBody(payload)
                    }
                    if (!response.status.isSuccess()) {
                        failForHttpStatus(service, response.status, "AniList search failed")
                    }
                    val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
                    val mediaArray = root["data"]?.jsonObject?.get("Page")?.jsonObject?.get("media")?.jsonArray
                        ?: JsonArray(emptyList())
                    mediaArray.mapNotNull { elem ->
                        val obj = elem.jsonObject
                        val id = obj["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                        val titleObj = obj["title"]?.jsonObject
                        val title = titleObj?.get("english")?.jsonPrimitive?.content
                            ?: titleObj?.get("romaji")?.jsonPrimitive?.content
                            ?: return@mapNotNull null
                        TrackSearchResult(
                            remoteId = id,
                            title = title,
                            totalChapters = obj["chapters"]?.jsonPrimitive?.intOrNull,
                            coverUrl = obj["coverImage"]?.jsonObject?.get("medium")?.jsonPrimitive?.content,
                            service = TrackerService.ANILIST
                        )
                    }
                }
                TrackerService.MY_ANIME_LIST -> {
                    val token = secureStorage?.getSecret(tokenKey(service))
                        ?.takeIf { it.isNotBlank() }
                        ?: error("Connect MyAnimeList before searching")
                    val response = client.get("https://api.myanimelist.net/v2/manga") {
                        header(HttpHeaders.Authorization, "Bearer $token")
                        parameter("q", cleanQuery)
                        parameter("limit", 10)
                        parameter("fields", "id,title,num_chapters,main_picture")
                    }
                    if (!response.status.isSuccess()) {
                        failForHttpStatus(service, response.status, "MAL search failed")
                    }
                    val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
                    val data = root["data"]?.jsonArray ?: JsonArray(emptyList())
                    data.mapNotNull { elem ->
                        val node = elem.jsonObject["node"]?.jsonObject ?: return@mapNotNull null
                        val id = node["id"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                        val title = node["title"]?.jsonPrimitive?.content ?: return@mapNotNull null
                        TrackSearchResult(
                            remoteId = id,
                            title = title,
                            totalChapters = node["num_chapters"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 },
                            coverUrl = node["main_picture"]?.jsonObject?.get("medium")?.jsonPrimitive?.content,
                            service = TrackerService.MY_ANIME_LIST
                        )
                    }
                }
                TrackerService.KITSU -> {
                    val response = client.get("https://kitsu.io/api/edge/manga") {
                        header(HttpHeaders.Accept, "application/vnd.api+json")
                        secureStorage?.getSecret(tokenKey(service))?.takeIf { it.isNotBlank() }?.let {
                            header(HttpHeaders.Authorization, "Bearer $it")
                        }
                        parameter("filter[text]", cleanQuery)
                        parameter("page[limit]", 10)
                    }
                    if (!response.status.isSuccess()) {
                        failForHttpStatus(service, response.status, "Kitsu search failed")
                    }
                    val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
                    val data = root["data"]?.jsonArray ?: JsonArray(emptyList())
                    data.mapNotNull { elem ->
                        val obj = elem.jsonObject
                        val id = obj["id"]?.jsonPrimitive?.content?.toLongOrNull() ?: return@mapNotNull null
                        val attrs = obj["attributes"]?.jsonObject ?: return@mapNotNull null
                        val title = attrs["canonicalTitle"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                            ?: return@mapNotNull null
                        val poster = attrs["posterImage"]?.jsonObject
                        val coverUrl = poster?.get("small")?.jsonPrimitive?.content
                            ?: poster?.get("medium")?.jsonPrimitive?.content
                            ?: poster?.get("tiny")?.jsonPrimitive?.content
                        TrackSearchResult(
                            remoteId = id,
                            title = title,
                            totalChapters = attrs["chapterCount"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 },
                            coverUrl = coverUrl,
                            service = TrackerService.KITSU
                        )
                    }
                }
            }
        }
    }

    override suspend fun syncProgress(binding: TrackBinding): Result<TrackBinding> {
        val client = httpClient ?: return Result.failure(IllegalStateException("Network client unavailable"))
        val token = secureStorage?.getSecret(tokenKey(binding.service))
            ?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("${binding.service.name} is not connected"))

        return runSuspendCatching {
            when (binding.service) {
                TrackerService.ANILIST -> {
                    val mutation = """
                        mutation (${'$'}mediaId: Int, ${'$'}status: MediaListStatus, ${'$'}progress: Int) {
                          SaveMediaListEntry(mediaId: ${'$'}mediaId, status: ${'$'}status, progress: ${'$'}progress) {
                            id
                            progress
                          }
                        }
                    """.trimIndent()
                    val payload = buildJsonObject {
                        put("query", mutation)
                        put("variables", buildJsonObject {
                            put("mediaId", binding.remoteId)
                            put("status", binding.status.anilistValue)
                            put("progress", binding.lastChapterRead)
                        })
                    }.toString()
                    val response = client.post("https://graphql.anilist.co") {
                        header(HttpHeaders.Authorization, "Bearer $token")
                        contentType(ContentType.Application.Json)
                        setBody(payload)
                    }
                    if (!response.status.isSuccess()) {
                        failForHttpStatus(binding.service, response.status, "AniList sync failed")
                    }
                }
                TrackerService.MY_ANIME_LIST -> {
                    val response = client.patch("https://api.myanimelist.net/v2/manga/${binding.remoteId}/my_list_status") {
                        header(HttpHeaders.Authorization, "Bearer $token")
                        setBody(
                            io.ktor.client.request.forms.FormDataContent(
                                parameters {
                                    append("status", binding.status.malValue)
                                    append("num_chapters_read", binding.lastChapterRead.toString())
                                }
                            )
                        )
                    }
                    if (!response.status.isSuccess()) {
                        failForHttpStatus(binding.service, response.status, "MAL sync failed")
                    }
                }
                TrackerService.KITSU -> {
                    val userId = keyValueStorage?.getString(userIdKey(binding.service), "")?.takeIf { it.isNotBlank() }
                        ?: run {
                            val meResp = client.get("https://kitsu.io/api/edge/users") {
                                header(HttpHeaders.Authorization, "Bearer $token")
                                header(HttpHeaders.Accept, "application/vnd.api+json")
                                parameter("filter[self]", "true")
                            }
                            if (!meResp.status.isSuccess()) {
                                failForHttpStatus(binding.service, meResp.status, "Kitsu user lookup failed")
                            }
                            val meRoot = json.parseToJsonElement(meResp.bodyAsText()).jsonObject
                            val id = meRoot["data"]?.jsonArray?.firstOrNull()?.jsonObject
                                ?.get("id")?.jsonPrimitive?.content
                                ?: error("Unable to resolve Kitsu user id")
                            keyValueStorage?.putString(userIdKey(binding.service), id)
                            id
                        }

                    val existingResp = client.get("https://kitsu.io/api/edge/library-entries") {
                        header(HttpHeaders.Authorization, "Bearer $token")
                        header(HttpHeaders.Accept, "application/vnd.api+json")
                        parameter("filter[userId]", userId)
                        parameter("filter[mangaId]", binding.remoteId.toString())
                    }
                    if (!existingResp.status.isSuccess()) {
                        failForHttpStatus(binding.service, existingResp.status, "Kitsu entry lookup failed")
                    }
                    val existingId = json.parseToJsonElement(existingResp.bodyAsText()).jsonObject
                        .get("data")?.jsonArray?.firstOrNull()?.jsonObject
                        ?.get("id")?.jsonPrimitive?.content

                    val jsonApiContentType = ContentType("application", "vnd.api+json")
                    val response = if (!existingId.isNullOrBlank()) {
                        val payload = buildJsonObject {
                            put("data", buildJsonObject {
                                put("id", existingId)
                                put("type", "libraryEntries")
                                put("attributes", buildJsonObject {
                                    put("status", binding.status.kitsuValue)
                                    put("progress", binding.lastChapterRead)
                                })
                            })
                        }.toString()
                        client.patch("https://kitsu.io/api/edge/library-entries/$existingId") {
                            header(HttpHeaders.Authorization, "Bearer $token")
                            header(HttpHeaders.Accept, "application/vnd.api+json")
                            contentType(jsonApiContentType)
                            setBody(payload)
                        }
                    } else {
                        val payload = buildJsonObject {
                            put("data", buildJsonObject {
                                put("type", "libraryEntries")
                                put("attributes", buildJsonObject {
                                    put("status", binding.status.kitsuValue)
                                    put("progress", binding.lastChapterRead)
                                })
                                put("relationships", buildJsonObject {
                                    put("user", buildJsonObject {
                                        put("data", buildJsonObject {
                                            put("id", userId)
                                            put("type", "users")
                                        })
                                    })
                                    put("manga", buildJsonObject {
                                        put("data", buildJsonObject {
                                            put("id", binding.remoteId.toString())
                                            put("type", "manga")
                                        })
                                    })
                                })
                            })
                        }.toString()
                        client.post("https://kitsu.io/api/edge/library-entries") {
                            header(HttpHeaders.Authorization, "Bearer $token")
                            header(HttpHeaders.Accept, "application/vnd.api+json")
                            contentType(jsonApiContentType)
                            setBody(payload)
                        }
                    }
                    if (!response.status.isSuccess()) {
                        failForHttpStatus(binding.service, response.status, "Kitsu sync failed")
                    }
                }
            }
            saveBinding(binding)
            binding
        }
    }

    override fun getBinding(mangaUrl: String, service: TrackerService): TrackBinding? {
        val raw = keyValueStorage?.getString(bindingKey(mangaUrl, service), "") ?: return null
        if (raw.isBlank()) return null
        return runCatching { json.decodeFromString<TrackBinding>(raw) }.getOrNull()
    }

    override fun saveBinding(binding: TrackBinding) {
        keyValueStorage?.putString(
            bindingKey(binding.mangaUrl, binding.service),
            json.encodeToString(binding)
        )
    }

    private fun failForHttpStatus(
        service: TrackerService,
        status: HttpStatusCode,
        prefix: String
    ): Nothing {
        if (status == HttpStatusCode.Unauthorized) {
            secureStorage?.removeSecret(tokenKey(service))
            keyValueStorage?.putString(usernameKey(service), "")
            keyValueStorage?.putString(userIdKey(service), "")
            _trackers.value = _trackers.value.map {
                if (it.service == service) TrackerAccount(service = service, isConnected = false, username = null) else it
            }
            throw TrackerAuthExpiredException(
                service = service,
                message = "${service.name} session expired (401). Please reconnect your account."
            )
        }
        if (status == HttpStatusCode.Forbidden) {
            throw TrackerAuthExpiredException(
                service = service,
                message = "${service.name} rejected authorization (403). Please verify or reconnect your account."
            )
        }
        error("$prefix (${status.value})")
    }

    private fun tokenKey(service: TrackerService) = "tracker_token_${service.name.lowercase()}"
    private fun usernameKey(service: TrackerService) = "tracker_username_${service.name.lowercase()}"
    private fun userIdKey(service: TrackerService) = "tracker_userid_${service.name.lowercase()}"
    private fun bindingKey(mangaUrl: String, service: TrackerService): String {
        val hash = (mangaUrl.hashCode() and 0x7FFFFFFF).toString(16)
        return "tracker_binding_${service.name.lowercase()}_$hash"
    }
}
