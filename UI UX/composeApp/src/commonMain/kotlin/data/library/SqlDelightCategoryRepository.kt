package data.library

import io.panel.reader.db.PanelDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

/**
 * Persistent [CategoryRepository] backed by SQLDelight (`categories` and `mangas_categories`).
 */
class SqlDelightCategoryRepository(
    private val database: PanelDatabase
) : CategoryRepository {

    private val defaultSeed = listOf(
        LibraryCategory(DefaultCategories.ALL, "All", 0, isDefault = true),
        LibraryCategory(DefaultCategories.READING, "Reading", 1, isDefault = true),
        LibraryCategory(DefaultCategories.PLAN_TO_READ, "Plan to Read", 2, isDefault = true),
        LibraryCategory(DefaultCategories.COMPLETED, "Completed", 3, isDefault = true),
        LibraryCategory(DefaultCategories.ON_HOLD, "On Hold", 4, isDefault = true),
        LibraryCategory("cat-favorites", "Favorites", 5, isDefault = true)
    )

    private val _categories = MutableStateFlow<List<LibraryCategory>>(emptyList())
    override val categories: StateFlow<List<LibraryCategory>> = _categories.asStateFlow()

    private val _selectedCategory = MutableStateFlow(DefaultCategories.ALL)
    override val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _mangaCategoryMappings = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    override val mangaCategoryMappings: StateFlow<Map<String, Set<String>>> = _mangaCategoryMappings.asStateFlow()

    init {
        ensureDefaultCategoriesSeeded()
        reloadFromDatabase()
    }

    private fun ensureDefaultCategoriesSeeded() {
        val existing = database.categoryQueries.getCategories().executeAsList()
        if (existing.isEmpty()) {
            database.transaction {
                defaultSeed.forEach { cat ->
                    database.categoryQueries.insertCategory(
                        id = null,
                        slug = cat.id,
                        name = cat.name,
                        sort = cat.order.toLong(),
                        flags = if (cat.isDefault) 1L else 0L
                    )
                }
            }
        } else {
            val missingDefaults = defaultSeed.filter { seed ->
                existing.none { it.slug == seed.id }
            }
            if (missingDefaults.isNotEmpty()) {
                database.transaction {
                    missingDefaults.forEach { cat ->
                        database.categoryQueries.insertCategory(
                            id = null,
                            slug = cat.id,
                            name = cat.name,
                            sort = cat.order.toLong(),
                            flags = 1L
                        )
                    }
                }
            }
        }
    }

    private fun reloadFromDatabase() {
        val dbCategories = database.categoryQueries.getCategories().executeAsList().map { row ->
            val resolvedSlug = row.slug.ifBlank { "cat-${row.id}" }
            LibraryCategory(
                id = resolvedSlug,
                name = row.name,
                order = row.sort.toInt(),
                isDefault = row.flags == 1L
            )
        }
        _categories.value = dbCategories

        val mappingRows = database.categoryQueries.getAllMangaCategoryMappings().executeAsList()
        val grouped = mutableMapOf<String, MutableSet<String>>()
        for (row in mappingRows) {
            val set = grouped.getOrPut(row.manga_url) { mutableSetOf(DefaultCategories.ALL) }
            if (row.category_slug.isNotBlank()) {
                set.add(row.category_slug)
            }
        }
        _mangaCategoryMappings.value = grouped.mapValues { (_, set) -> set.toSet() }
    }

    override fun selectCategory(categoryId: String) {
        _selectedCategory.value = categoryId
    }

    override fun addCategory(name: String): Result<LibraryCategory> {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Category name cannot be empty"))
        }
        val current = _categories.value
        if (current.any { it.name.equals(trimmed, ignoreCase = true) }) {
            return Result.failure(IllegalStateException("Category \"$trimmed\" already exists"))
        }

        val maxOrder = current.maxOfOrNull { it.order } ?: 0
        var candidateSlug = "cat-${abs(trimmed.hashCode())}-${current.size + 1}"
        while (current.any { it.id == candidateSlug }) {
            candidateSlug = "${candidateSlug}x"
        }

        val newCategory = LibraryCategory(
            id = candidateSlug,
            name = trimmed,
            order = maxOrder + 1,
            isDefault = false
        )

        database.categoryQueries.insertCategory(
            id = null,
            slug = newCategory.id,
            name = newCategory.name,
            sort = newCategory.order.toLong(),
            flags = 0L
        )
        reloadFromDatabase()
        return Result.success(newCategory)
    }

    override fun renameCategory(categoryId: String, newName: String): Result<Unit> {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Category name cannot be empty"))
        }
        val current = _categories.value
        val target = current.find { it.id == categoryId }
            ?: return Result.failure(NoSuchElementException("Category not found"))

        if (target.id == DefaultCategories.ALL) {
            return Result.failure(IllegalStateException("Cannot rename default \"All\" category"))
        }
        if (current.any { it.id != categoryId && it.name.equals(trimmed, ignoreCase = true) }) {
            return Result.failure(IllegalStateException("Another category with name \"$trimmed\" already exists"))
        }

        database.categoryQueries.updateCategoryName(name = trimmed, slug = categoryId)
        reloadFromDatabase()
        return Result.success(Unit)
    }

    override fun deleteCategory(categoryId: String): Result<Unit> {
        val target = _categories.value.find { it.id == categoryId }
            ?: return Result.failure(NoSuchElementException("Category not found"))

        if (target.id == DefaultCategories.ALL) {
            return Result.failure(IllegalStateException("Cannot delete default \"All\" category"))
        }

        if (_selectedCategory.value == categoryId) {
            _selectedCategory.value = DefaultCategories.ALL
        }

        database.categoryQueries.deleteCategoryBySlug(slug = categoryId)
        reloadFromDatabase()
        return Result.success(Unit)
    }

    override fun reorderCategories(orderedCategoryIds: List<String>) {
        val currentList = _categories.value
        val listById = currentList.associateBy { it.id }
        val ordered = mutableListOf<String>()
        orderedCategoryIds.forEach { id ->
            if (listById.containsKey(id)) ordered.add(id)
        }
        currentList.forEach { cat ->
            if (cat.id !in ordered) ordered.add(cat.id)
        }

        database.transaction {
            ordered.forEachIndexed { index, slug ->
                database.categoryQueries.updateCategorySort(sort = index.toLong(), slug = slug)
            }
        }
        reloadFromDatabase()
    }

    override fun setMangaCategories(mangaId: String, categoryIds: Set<String>) {
        val mangaRow = database.mangaQueries.getMangaByUrl(mangaId).executeAsOneOrNull() ?: return
        val finalSlugs = categoryIds + DefaultCategories.ALL
        val categoriesBySlug = database.categoryQueries.getCategories().executeAsList().associateBy { it.slug }

        database.transaction {
            database.categoryQueries.deleteMangaCategories(mangaRow.id)
            finalSlugs.forEach { slug ->
                val catRow = categoriesBySlug[slug] ?: return@forEach
                database.categoryQueries.insertMangaCategory(
                    mangaId = mangaRow.id,
                    categoryId = catRow.id
                )
            }
        }
        reloadFromDatabase()
    }

    override fun batchAssignCategory(mangaIds: Set<String>, categoryId: String) {
        if (mangaIds.isEmpty()) return
        val categoriesBySlug = database.categoryQueries.getCategories().executeAsList().associateBy { it.slug }
        val targetCat = categoriesBySlug[categoryId] ?: return
        val allCat = categoriesBySlug[DefaultCategories.ALL]

        database.transaction {
            for (mangaUrl in mangaIds) {
                val mangaRow = database.mangaQueries.getMangaByUrl(mangaUrl).executeAsOneOrNull() ?: continue
                if (allCat != null) {
                    database.categoryQueries.insertMangaCategory(mangaRow.id, allCat.id)
                }
                database.categoryQueries.insertMangaCategory(mangaRow.id, targetCat.id)
            }
        }
        reloadFromDatabase()
    }

    override fun batchRemoveFromCategory(mangaIds: Set<String>, categoryId: String) {
        if (categoryId == DefaultCategories.ALL || mangaIds.isEmpty()) return
        val targetCat = database.categoryQueries.getCategoryBySlug(categoryId).executeAsOneOrNull() ?: return

        database.transaction {
            for (mangaUrl in mangaIds) {
                val mangaRow = database.mangaQueries.getMangaByUrl(mangaUrl).executeAsOneOrNull() ?: continue
                database.categoryQueries.deleteMangaCategoryPair(mangaRow.id, targetCat.id)
            }
        }
        reloadFromDatabase()
    }
}
