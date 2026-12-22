package dev.funnynews.widget

import android.content.Context
import androidx.core.content.edit

/** What the widget needs to work offline: the place and the last response of the API. */
class Storage(context: Context) {

    private val preferences = context.getSharedPreferences("widget", Context.MODE_PRIVATE)

    var place: Place?
        get() = preferences.getString("place", null)?.let(Place::parse)
        set(value) = preferences.edit { putString("place", value?.toString()) }

    val batch: FactBatch?
        get() = preferences.getString("facts", null)?.let(FactBatch::parse)

    /** Checks the response before storing it, so a broken one never replaces good facts. */
    fun saveResponse(json: String) {
        FactBatch.parse(json)
        preferences.edit { putString("facts", json) }
    }
}
