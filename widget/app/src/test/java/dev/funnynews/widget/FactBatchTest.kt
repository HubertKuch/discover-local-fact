package dev.funnynews.widget

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Duration
import java.time.Instant

class FactBatchTest {

    private val now = Instant.parse("2026-12-22T20:10:00Z")

    @Test
    fun showsOnlyFactsValidRightNow() {
        val batch = FactBatch(listOf(fact("tomorrow", from = 4, to = 28), fact("today", from = -20, to = 4)))

        assertEquals("today", batch.factAt(now)?.text)
        assertEquals("tomorrow", batch.factAt(now + Duration.ofHours(4))?.text)
        assertNull(batch.factAt(now + Duration.ofHours(28)))
    }

    @Test
    fun rotatesThroughAllValidFacts() {
        val batch = FactBatch(List(3) { fact("$it", from = -1, to = 24) })

        val shown = List(3) { batch.factAt(now + FactBatch.ROTATION.multipliedBy(it.toLong()))?.text }

        assertEquals(setOf("0", "1", "2"), shown.toSet())
        assertEquals(batch.factAt(now), batch.factAt(now + Duration.ofMinutes(19)))
    }

    @Test
    fun changesOnRotationOrWhenFactStartsOrEnds() {
        assertEquals(Instant.parse("2026-12-22T20:30:00Z"), FactBatch(emptyList()).nextChangeAfter(now))

        val ending = Fact("a", "b", now.minusSeconds(60), now.plusSeconds(60))
        assertEquals(now.plusSeconds(60), FactBatch(listOf(ending)).nextChangeAfter(now))
    }

    @Test
    fun readsResponseOfTheApi() {
        val json = """{"facts":[{"id":1,"text":"Pełnia","attribution":"Source",
            "validFrom":"2026-12-22T13:00:00Z","validTo":"2026-12-23T13:00:00Z"}]}"""

        assertEquals("Pełnia", FactBatch.parse(json).factAt(now)?.text)
        assertNull(FactBatch.parse("""{"facts":[]}""").factAt(now))
        assertThrows(JSONException::class.java) { FactBatch.parse("<html>") }
    }

    @Test
    fun roundsPlaceToTenthOfDegree() {
        assertEquals("52.2,21.0", Place(52.2297, 21.0122).toString())
        assertEquals("-33.9,151.2", Place.parse(Place(-33.8688, 151.2093).toString()).toString())
    }

    private fun fact(text: String, from: Long, to: Long) =
        Fact(text, "Source", now + Duration.ofHours(from), now + Duration.ofHours(to))
}
