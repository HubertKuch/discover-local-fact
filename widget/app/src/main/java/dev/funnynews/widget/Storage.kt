package dev.funnynews.widget

import android.content.Context
import androidx.core.content.edit

/** What the widget needs to work offline: the place, the API address and the last response of the API. */
class Storage(context: Context) {

    private val preferences = context.getSharedPreferences("widget", Context.MODE_PRIVATE)

    var place: Place?
        get() = preferences.getString("place", null)?.let(Place::parse)
        set(value) = preferences.edit { putString("place", value?.toString()) }

    /** The address from the build, unless the user set another one. A change drops the facts of the previous API. */
    var apiUrl: String
        get() = preferences.getString("apiUrl", null) ?: BuildConfig.API_URL
        set(value) {
            if (value == apiUrl) return
            preferences.edit {
                if (value == BuildConfig.API_URL) remove("apiUrl") else putString("apiUrl", value)
                remove("facts")
            }
        }

    val batch: FactBatch?
        get() = preferences.getString("facts", null)?.let(FactBatch::parse)

    /** Checks the response before storing it, so a broken one never replaces good facts. */
    fun saveResponse(json: String) {
        FactBatch.parse(json)
        preferences.edit { putString("facts", json) }
    }
}
