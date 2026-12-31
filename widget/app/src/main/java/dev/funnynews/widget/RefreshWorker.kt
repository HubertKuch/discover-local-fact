package dev.funnynews.widget

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import org.json.JSONException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

/** Downloads facts for the saved place. When it fails, the widget keeps using the previous ones. */
class RefreshWorker(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {

    override fun doWork(): Result {
        val storage = Storage(applicationContext)
        val place = storage.place ?: return Result.success()
        return try {
            storage.saveResponse(download(storage.apiUrl, place))
            FactWidget.redraw(applicationContext)
            Result.success()
        } catch (e: IOException) {
            // Only the type: the message may contain the address with the location.
            Log.w(TAG, "Could not download facts: ${e.javaClass.simpleName}")
            Result.retry()
        } catch (e: JSONException) {
            Log.e(TAG, "Unexpected response of the API", e)
            Result.failure()
        }
    }

    private fun download(apiUrl: String, place: Place): String {
        val url = URL("$apiUrl/facts?lat=${place.latitude}&lon=${place.longitude}")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.setRequestProperty(
                "Accept-Language",
                applicationContext.resources.configuration.locales.toLanguageTags(),
            )
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("HTTP ${connection.responseCode}")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        private const val TAG = "RefreshWorker"
        private const val TIMEOUT_MILLIS = 15_000
        private const val HOURS_BETWEEN_RUNS = 6L
        private val ONLINE = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RefreshWorker>(HOURS_BETWEEN_RUNS, TimeUnit.HOURS)
                .setConstraints(ONLINE)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("refresh", ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<RefreshWorker>().setConstraints(ONLINE).build()
            WorkManager.getInstance(context).enqueueUniqueWork("refresh-now", ExistingWorkPolicy.REPLACE, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork("refresh")
        }
    }
}
