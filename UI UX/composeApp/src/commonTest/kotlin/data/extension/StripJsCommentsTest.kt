package data.extension

import kotlin.test.Test
import kotlin.test.assertEquals

class StripJsCommentsTest {

    @Test
    fun preservesUrlsInsideQuotedStrings() {
        val raw = """
            {
              // line comment
              "baseUrl": "https://asurascans.com",
              "iconUrl": "https://asurascans.com/images/logo.webp", /* inline block */
              "note": 'http://example.com/a//b'
            }
        """.trimIndent()

        val cleaned = stripJsComments(raw)
        assertEquals(
            """
            {
              
              "baseUrl": "https://asurascans.com",
              "iconUrl": "https://asurascans.com/images/logo.webp", 
              "note": 'http://example.com/a//b'
            }
            """.trimIndent(),
            cleaned
        )
    }

    @Test
    fun handlesEscapedQuotesInsideStrings() {
        val raw = """{"a": "https://x.com/\"//keep", /* drop */} // trailing"""
        assertEquals("""{"a": "https://x.com/\"//keep", } """, stripJsComments(raw))
    }
}
