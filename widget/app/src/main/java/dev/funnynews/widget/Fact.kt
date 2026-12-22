package dev.funnynews.widget

import org.json.JSONObject
import java.time.Duration
import java.time.Instant

data class Fact(val text: String, val attribution: String, val validFrom: Instant, val validTo: Instant) {

    fun isValidAt(time: Instant) = time >= validFrom && time < validTo
}

/** The facts downloaded last. They cover the next 24 hours, so the widget can change them offline. */
class FactBatch(private val facts: List<Fact>) {

    /** Goes through all facts valid at [now], a new one in every rotation period. */
    fun factAt(now: Instant): Fact? {
        val valid = facts.filter { it.isValidAt(now) }
        if (valid.isEmpty()) return null
        val turn = now.epochSecond / ROTATION.seconds
        return valid[(turn % valid.size).toInt()]
    }

    /** The next moment when [factAt] may return something else. */
    fun nextChangeAfter(now: Instant): Instant {
        val nextTurn = Instant.ofEpochSecond((now.epochSecond / ROTATION.seconds + 1) * ROTATION.seconds)
        return facts.flatMap { listOf(it.validFrom, it.validTo) }
            .filter { it > now }
            .plus(nextTurn)
            .min()
    }

    companion object {
        val ROTATION: Duration = Duration.ofMinutes(30)

        /** @throws org.json.JSONException when the response does not match the API */
        fun parse(json: String): FactBatch {
            val facts = JSONObject(json).getJSONArray("facts")
            return FactBatch(List(facts.length()) { index ->
                val fact = facts.getJSONObject(index)
                Fact(
                    text = fact.getString("text"),
                    attribution = fact.getString("attribution"),
                    validFrom = Instant.parse(fact.getString("validFrom")),
                    validTo = Instant.parse(fact.getString("validTo")),
                )
            })
        }
    }
}
