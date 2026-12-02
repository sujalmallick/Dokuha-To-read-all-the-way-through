package core.source

import kotlinx.serialization.Serializable

@Serializable
data class SourceManga(
    val url: String,
    val title: String,
    val artist: String? = null,
    val author: String? = null,
    val description: String? = null,
    val genres: List<String> = emptyList(),
    val status: MangaStatus = MangaStatus.UNKNOWN,
    val thumbnailUrl: String? = null,
    val isNovel: Boolean = false,
    val sourceId: Long = 0L
)

@Serializable
data class SourceChapter(
    val url: String,
    val name: String,
    val dateUpload: Long = 0L,
    val chapterNumber: Float = -1f,
    val scanlator: String? = null,
    val isBookmarked: Boolean = false
)

@Serializable
data class SourcePage(
    val index: Int,
    val url: String,
    val imageUrl: String? = null,
    val headers: Map<String, String> = emptyMap()
)

@Serializable
data class NovelContent(
    val chapterUrl: String,
    val title: String,
    val htmlBody: String,
    val plainText: String
)

enum class MangaStatus {
    UNKNOWN,
    ONGOING,
    COMPLETED,
    LICENSED,
    PUBLISHING_FINISHED,
    CANCELLED,
    ON_HIATUS
}

data class MangasPage(
    val mangas: List<SourceManga>,
    val hasNextPage: Boolean
)

sealed interface SourceFilter {
    val name: String
}

sealed interface ContentSource {
    val id: Long
    val name: String
    val baseUrl: String
    val lang: String
    val isNsfw: Boolean

    suspend fun getPopular(page: Int): MangasPage
    suspend fun getLatestUpdates(page: Int): MangasPage
    suspend fun search(query: String, page: Int, filters: List<SourceFilter> = emptyList()): MangasPage
    suspend fun getMangaDetails(manga: SourceManga): SourceManga
    suspend fun getChapterList(manga: SourceManga): List<SourceChapter>
}

interface ComicSource : ContentSource {
    suspend fun getPageList(chapter: SourceChapter): List<SourcePage>
    suspend fun getImageUrl(page: SourcePage): String = page.imageUrl ?: page.url
}

interface NovelSource : ContentSource {
    suspend fun getChapterContent(chapter: SourceChapter): NovelContent
}

data class StorageInfo(
    val totalGb: Float = 0f,
    val usedGb: Float = 0f,
    val mangaMb: Float = 0f,
    val manhwaMb: Float = 0f,
    val novelsMb: Float = 0f,
    val othersMb: Float = 0f
)

enum class BrowseSortOrder(val displayName: String) {
    POPULARITY("Popularity"),
    LATEST("Latest"),
    ALPHABETICAL("A-Z")
}

data class BrowseFilters(
    val genres: Set<String> = emptySet(),
    val status: MangaStatus? = null,
    val isNovel: Boolean? = null,
    val sortBy: BrowseSortOrder = BrowseSortOrder.POPULARITY
)

val AvailableBrowseGenres = listOf(
    "Action",
    "Adventure",
    "Comedy",
    "Crime",
    "Cyberpunk",
    "Dark Fantasy",
    "Demons",
    "Detective",
    "Drama",
    "Fantasy",
    "Historical",
    "Horror",
    "Isekai",
    "Josei",
    "Magic",
    "Martial Arts",
    "Mecha",
    "Medical",
    "Military",
    "Music",
    "Mystery",
    "Post-Apocalyptic",
    "Psychological",
    "Reincarnation",
    "Romance",
    "School Life",
    "Sci-Fi",
    "Seinen",
    "Shoujo",
    "Shounen",
    "Slice of Life",
    "Space",
    "Sports",
    "Superhero",
    "Supernatural",
    "Survival",
    "Thriller",
    "Time Travel",
    "Tragedy",
    "Wuxia",
    "Xianxia"
)

data class SourceInfo(
    val id: String,
    val name: String,
    val type: String, // Manga, Manhwa, Novel
    val languages: List<String>,
    val iconUrl: String? = null,
    val isNsfw: Boolean = false
)

fun matchesSourceContentFilters(
    languages: List<String>,
    isNsfw: Boolean,
    languageFilters: Set<String>,
    showNsfw: Boolean
): Boolean = when {
    !showNsfw && isNsfw -> false
    languageFilters.isEmpty() -> true
    else -> {
        val normalizedSelected = languageFilters.map { it.trim().lowercase() }.toSet()
        languages.any { lang ->
            val normalized = lang.trim().lowercase()
            normalized == "all" || normalized == "multi" || normalized in normalizedSelected
        }
    }
}
