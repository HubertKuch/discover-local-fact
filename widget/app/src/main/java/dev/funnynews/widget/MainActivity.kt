package dev.funnynews.widget

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.security.NetworkSecurityPolicy
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat

/** Sets the place and the API address, and adds the widget. The location is read only while this screen is open. */
class MainActivity : Activity() {

    private val storage by lazy { Storage(this) }
    private val status by lazy { findViewById<TextView>(R.id.status) }
    private val apiUrl by lazy { findViewById<EditText>(R.id.api_url) }
    private var search: CancellationSignal? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.main)
        status.setText(if (storage.place == null) R.string.status_no_place else R.string.status_ready)
        findViewById<Button>(R.id.use_location).setOnClickListener { useLocation() }

        apiUrl.hint = BuildConfig.API_URL
        apiUrl.setText(storage.apiUrl)
        findViewById<Button>(R.id.save_api_url).setOnClickListener { saveApiUrl() }

        val widgets = getSystemService(AppWidgetManager::class.java)
        val addWidget = findViewById<Button>(R.id.add_widget)
        addWidget.visibility = if (widgets.isRequestPinAppWidgetSupported) View.VISIBLE else View.GONE
        addWidget.setOnClickListener {
            widgets.requestPinAppWidget(ComponentName(this, FactWidget::class.java), null, null)
        }
    }

    override fun onStart() {
        super.onStart()
        if (storage.place != null && hasPermission()) useLocation()
    }

    override fun onStop() {
        search?.cancel()
        super.onStop()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (hasPermission()) useLocation() else status.setText(R.string.status_no_permission)
    }

    private fun hasPermission() = checkSelfPermission(ACCESS_COARSE_LOCATION) == PERMISSION_GRANTED

    private fun useLocation() {
        if (checkSelfPermission(ACCESS_COARSE_LOCATION) != PERMISSION_GRANTED) {
            requestPermissions(arrayOf(ACCESS_COARSE_LOCATION), 0)
            return
        }
        val manager = getSystemService(LocationManager::class.java)
        val provider = provider(manager)
        if (provider == null) {
            status.setText(R.string.status_location_off)
            return
        }
        status.setText(R.string.status_searching)
        search?.cancel()
        val current = CancellationSignal().also { search = it }
        LocationManagerCompat.getCurrentLocation(manager, provider, current, ContextCompat.getMainExecutor(this)) { location ->
            if (!current.isCanceled) save(location ?: manager.getLastKnownLocation(provider))
        }
    }

    /** An empty field brings back the address from the build. */
    private fun saveApiUrl() {
        val httpAllowed = NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted
        val url = parseApiUrl(apiUrl.text.toString().ifBlank { BuildConfig.API_URL }, httpAllowed)
        if (url == null) {
            apiUrl.error = getString(if (httpAllowed) R.string.api_url_invalid else R.string.api_url_invalid_https)
            return
        }
        storage.apiUrl = url
        apiUrl.error = null
        apiUrl.setText(url)
        Toast.makeText(this, R.string.api_url_saved, Toast.LENGTH_SHORT).show()
        FactWidget.redraw(this)
        RefreshWorker.runNow(this)
    }

    private fun save(location: Location?) {
        if (location == null) {
            status.setText(R.string.status_not_found)
            return
        }
        storage.place = Place(location.latitude, location.longitude)
        status.setText(R.string.status_ready)
        FactWidget.redraw(this)
        RefreshWorker.runNow(this)
    }

    /** The network provider comes first, because a tablet may have no GPS. */
    private fun provider(manager: LocationManager): String? {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.GPS_PROVIDER)
        }
        return candidates.firstOrNull { it in manager.allProviders && manager.isProviderEnabled(it) }
    }}
