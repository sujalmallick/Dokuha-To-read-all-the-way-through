package core.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class UiStateTest {

    @Test
    fun listToUiState_loadingWhenEmpty() {
        assertIs<UiState.Loading>(listToUiState(isLoading = true, errorMessage = null, items = emptyList<String>()))
        assertIs<UiState.Loading>(listToUiState(isLoading = true, errorMessage = "boom", items = emptyList<String>()))
    }

    @Test
    fun listToUiState_contentTakesPrecedenceWhenItemsExist() {
        val state = listToUiState(isLoading = true, errorMessage = "load more failed", items = listOf("a"))
        val content = assertIs<UiState.Content<List<String>>>(state)
        assertEquals(listOf("a"), content.data)
    }

    @Test
    fun listToUiState_errorWhenEmptyAndErrorPresent() {
        val state = listToUiState(isLoading = false, errorMessage = "Network timeout", items = emptyList<String>())
        val error = assertIs<UiState.Error>(state)
        assertEquals("Network timeout", error.message)
    }

    @Test
    fun listToUiState_emptyWhenIdleAndNoError() {
        assertIs<UiState.Empty>(listToUiState(isLoading = false, errorMessage = null, items = emptyList<String>()))
    }
}
