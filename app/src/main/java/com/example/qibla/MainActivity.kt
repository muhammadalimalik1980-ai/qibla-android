package com.example.qibla

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.content.pm.PackageManager
import android.hardware.*
import android.location.*
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import kotlin.math.*

class MainActivity : Activity(), SensorEventListener, LocationListener {
    private lateinit var view: CompassView
    private lateinit var sensors: SensorManager
    private lateinit var locations: LocationManager
    private var fix: Location? = null
    private var geo: GeomagneticField? = null
    private var km = 0.0
    private var poorCompass = false
    private var interference = false
    private var started = false

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        view = CompassView(this)
        val button = Button(this).apply { text = "Prayer times"; setOnClickListener { showTimes() } }
        setContentView(FrameLayout(this).apply {
            addView(view)
            addView(button, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
                .apply { bottomMargin = (48 * resources.displayMetrics.density).toInt() })
        })
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        sensors = getSystemService(SENSOR_SERVICE) as SensorManager
        locations = getSystemService(LOCATION_SERVICE) as LocationManager
        val s = getPreferences(MODE_PRIVATE)
        if (s.contains("lat")) use(Location("saved").apply {
            latitude = s.getFloat("lat", 0f).toDouble(); longitude = s.getFloat("lon", 0f).toDouble()
        })
        if (!allowed()) requestPermissions(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 1)
    }

    private fun showTimes(city: Int = getPreferences(MODE_PRIVATE).getInt("city", 0)) {
        val prefs = getPreferences(MODE_PRIVATE)
        val hanafi = prefs.getBoolean("hanafi", true)
        prefs.edit().putInt("city", city).apply()
        val (name, lat, lon) = cities[city]
        AlertDialog.Builder(this)
            .setTitle("$name, today")
            .setMessage(prayerTimes(lat, lon, hanafi) +
                "\n\nKarachi method, Asr: ${if (hanafi) "Hanafi" else "Shafi"}. Pakistan time.")
            .setPositiveButton(cities[1 - city].first) { _, _ -> showTimes(1 - city) }
            .setNeutralButton(if (hanafi) "Use Shafi Asr" else "Use Hanafi Asr") { _, _ ->
                prefs.edit().putBoolean("hanafi", !hanafi).apply(); showTimes(city)
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun allowed() = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    override fun onResume() {
        super.onResume()
        val rot = sensors.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val mag = sensors.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        started = rot != null && mag != null
        if (started) {
            sensors.registerListener(this, rot, SensorManager.SENSOR_DELAY_GAME)
            sensors.registerListener(this, mag, SensorManager.SENSOR_DELAY_UI)
        }
        startLocation()
    }

    override fun onPause() {
        super.onPause(); sensors.unregisterListener(this); locations.removeUpdates(this)
    }

    override fun onRequestPermissionsResult(code: Int, p: Array<out String>, r: IntArray) = startLocation()

    private fun startLocation() {
        if (!allowed()) {
            if (fix == null) { view.title = "Allow location access"; view.hint = "Enable it in Settings, then reopen" }
            view.invalidate(); return
        }
        for (name in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) runCatching {
            locations.getLastKnownLocation(name)?.let { if (fix == null || fix?.provider == "saved") use(it) }
            locations.requestLocationUpdates(name, 2000L, 5f, this)
        }
        if (fix == null) view.hint = "Turn on Location and step near a window"
        view.invalidate()
    }

    private fun use(l: Location) {
        fix = l
        val (b, d) = qibla(l.latitude, l.longitude)
        view.bearing = b.toFloat(); km = d
        geo = GeomagneticField(l.latitude.toFloat(), l.longitude.toFloat(), l.altitude.toFloat(), System.currentTimeMillis())
        getPreferences(MODE_PRIVATE).edit().putFloat("lat", l.latitude.toFloat()).putFloat("lon", l.longitude.toFloat()).apply()
    }

    override fun onLocationChanged(l: Location) { use(l) }
    override fun onProviderEnabled(p: String) {}
    override fun onProviderDisabled(p: String) {}
    @Deprecated("Needed on old Android") override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}

    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            poorCompass = e.accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
            val measured = sqrt(e.values[0].pow(2) + e.values[1].pow(2) + e.values[2].pow(2))
            interference = geo?.let { abs(measured - it.fieldStrength / 1000) > it.fieldStrength / 1000 * .25f } ?: false
            return
        }
        val m = FloatArray(9); SensorManager.getRotationMatrixFromVector(m, e.values)
        val o = FloatArray(3); SensorManager.getOrientation(m, o)
        // add declination so the heading is from true north, not magnetic north
        val target = Math.toDegrees(o[0].toDouble()).toFloat() + (geo?.declination ?: 0f)
        val step = ((target - view.heading + 540) % 360) - 180
        view.heading = (view.heading + step * .15f + 360) % 360

        val b = view.bearing ?: return view.invalidate()
        val turn = ((b - view.heading + 540) % 360) - 180
        val flat = m[8] > .9f
        val good = flat && !poorCompass && !interference
        val now = good && abs(turn) < if (view.aligned) 4 else 2
        if (now && !view.aligned) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        view.aligned = now
        view.title = when {
            !flat -> "Hold the phone flat"
            interference -> "Move away from metal"
            poorCompass -> "Wave the phone in a figure 8"
            now -> "You are facing the Qibla"
            turn > 0 -> "Turn right ${turn.roundToInt()}°"
            else -> "Turn left ${(-turn).roundToInt()}°"
        }
        view.hint = if (fix?.provider == "saved") "Using your last saved location" else ""
        view.info = "Qibla ${b.roundToInt()}° from true north, ${km.roundToInt()} km to the Kaaba"
        view.invalidate()
    }

    override fun onAccuracyChanged(s: Sensor?, a: Int) {
        if (s?.type == Sensor.TYPE_MAGNETIC_FIELD) poorCompass = a <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
    }

    override fun onStart() {
        super.onStart()
        val s = getSystemService(SENSOR_SERVICE) as SensorManager
        if (s.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) == null || s.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) == null) {
            view.title = "This phone has no compass"; view.hint = "Use the bearing below with another compass"
            view.bearing?.let { view.info = "Qibla ${it.roundToInt()}° from true north" }
        }
    }
}
