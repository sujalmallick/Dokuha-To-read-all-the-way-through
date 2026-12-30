package core.util

/**
 * Typed screen-state wrapper making mutually exclusive states (`Loading`, `Empty`, `Error`, `Content`)
 * explicit instead of combining loose booleans (`isLoading`, `errorMessage`, `items.isEmpty()`).
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
    data class Content<T>(val data: T) : UiState<T>
}

/**
 * Maps a loading flag, optional error message, and list snapshot into a mutually exclusive [UiState].
 */
fun <T> listToUiState(
    isLoading: Boolean,
    errorMessage: String?,
    items: List<T>
): UiState<List<T>> = when {
    isLoading && items.isEmpty() -> UiState.Loading
    items.isNotEmpty() -> UiState.Content(items)
    errorMessage != null -> UiState.Error(errorMessage)
    else -> UiState.Empty
}
