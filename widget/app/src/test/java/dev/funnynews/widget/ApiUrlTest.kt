package dev.funnynews.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiUrlTest {

    @Test
    fun removesSpacesAndTrailingSlash() {
        assertEquals("https://example.com", parseApiUrl(" https://example.com/ ", httpAllowed = false))
        assertEquals("https://example.com/test", parseApiUrl("https://example.com/test/", httpAllowed = false))
    }

    @Test
    fun acceptsHttpOnlyWhenAllowed() {
        assertEquals("http://192.168.1.5:8090", parseApiUrl("http://192.168.1.5:8090", httpAllowed = true))
        assertNull(parseApiUrl("http://192.168.1.5:8090", httpAllowed = false))
    }

    @Test
    fun rejectsWhatIsNotAnApiAddress() {
        listOf(
            "", "example.com", "192.168.1.5:8090", "https://", "https://exa mple.com", "ftp://example.com",
            "https://example.com?a=b", "https://example.com#a", "https://user:secret@example.com",
            "https://example.com:99999",
        ).forEach { assertNull(it, parseApiUrl(it, httpAllowed = true)) }
    }
}
