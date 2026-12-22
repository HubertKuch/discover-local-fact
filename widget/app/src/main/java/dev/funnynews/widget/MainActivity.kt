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
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat

/** Sets the place and adds the widget. The location is read only while this screen is open. */
class MainActivity : Activity() {

    private val storage by lazy { Storage(this) }
    private val status by lazy { findViewById<TextView>(R.id.status) }
    private var search: CancellationSignal? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.main)
        status.setText(if (storage.place == null) R.string.status_no_place else R.string.status_ready)
        findViewById<Button>(R.id.use_location).setOnClickListener { useLocation() }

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
