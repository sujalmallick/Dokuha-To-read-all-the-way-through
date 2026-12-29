package ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PanelMediaTest {

    @Test
    fun extractHttpOrigin_validUrls() {
        assertEquals("https://asurascans.com", extractHttpOrigin("https://asurascans.com/images/logo.webp"))
        assertEquals("https://cdn.example.com:8443", extractHttpOrigin("https://cdn.example.com:8443/path?q=1#frag"))
        assertEquals("http://localhost:8080", extractHttpOrigin("  http://localhost:8080/icon.png  "))
    }

    @Test
    fun extractHttpOrigin_rejectsInvalidOrUnsafeSchemes() {
        assertNull(extractHttpOrigin(null))
        assertNull(extractHttpOrigin(""))
        assertNull(extractHttpOrigin("javascript:alert(1)"))
        assertNull(extractHttpOrigin("data:image/png;base64,AAAA"))
        assertNull(extractHttpOrigin("file:///etc/passwd"))
        assertNull(extractHttpOrigin("https://user:pass@example.com/icon.png"))
    }
}
