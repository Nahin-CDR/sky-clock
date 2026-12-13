package com.bynahin.skyclock

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.View
import android.widget.*
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var manager: LocationManager
    private lateinit var card: View
    private lateinit var status: TextView
    private lateinit var gpsButton: Button
    private var listener: LocationListener? = null
    private var generation = 0
    private val timeout = Runnable { stopGps(); status.text = "GPS অবস্থান পাওয়া যায়নি। খোলা আকাশের নিচে আবার চেষ্টা করুন।" }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        manager = getSystemService(LocationManager::class.java)
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(32), dp(20), dp(24)); setBackgroundColor(getColor(R.color.surface)) }
        val scroll = ScrollView(this).apply { addView(body); isFillViewport = true }
        body.addView(TextView(this).apply { text = "Sky Clock"; textSize = 30f; setTextColor(getColor(R.color.text_main)); typeface = android.graphics.Typeface.DEFAULT_BOLD })
        body.addView(TextView(this).apply { text = "সূর্য ও চাঁদের দৈনিক সময় · সম্পূর্ণ অফলাইন"; textSize = 14f; setTextColor(getColor(R.color.muted)); setPadding(0, dp(4), 0, dp(18)) })
        card = layoutInflater.inflate(R.layout.sky_widget, body, false)
        body.addView(card, LinearLayout.LayoutParams(-1, dp(260)))
        card.findViewById<View>(R.id.refresh).setOnClickListener { render(); WidgetWork.refresh(this) }
        status = TextView(this).apply { textSize = 14f; setTextColor(getColor(R.color.muted)); setPadding(0, dp(18), 0, dp(8)) }
        body.addView(status)
        gpsButton = Button(this).apply { text = "GPS দিয়ে অবস্থান নির্ধারণ"; setOnClickListener { requestGps() } }
        body.addView(gpsButton)
        body.addView(Button(this).apply { text = "অক্ষাংশ ও দ্রাঘিমাংশ লিখুন"; setOnClickListener { manualLocation() } })
        body.addView(Button(this).apply { text = "ময়মনসিংহ ডিফল্ট ব্যবহার করুন"; setOnClickListener { stopGps(); SiteStore.reset(this@MainActivity); updateSite() } })
        body.addView(Button(this).apply { text = "হোম স্ক্রিনে উইজেট যোগ করুন"; setOnClickListener {
            val widgets = AppWidgetManager.getInstance(this@MainActivity)
            if (!widgets.isRequestPinAppWidgetSupported || !widgets.requestPinAppWidget(ComponentName(this@MainActivity, SkyWidget::class.java), null, null)) {
                Toast.makeText(this@MainActivity, "হোম স্ক্রিন চেপে ধরে Widgets থেকে আকাশঘড়ি যোগ করুন।", Toast.LENGTH_LONG).show()
            }
        } })
        body.addView(TextView(this).apply { text = "সময় ফোনের টাইম জোন অনুযায়ী। আবহাওয়া ও স্থানীয় দিগন্তের কারণে বাস্তবে কিছু পার্থক্য হতে পারে। অবস্থান ফোনেই সংরক্ষিত থাকে।"; textSize = 13f; setTextColor(getColor(R.color.muted)); setPadding(0, dp(12), 0, 0) })
        setContentView(scroll)
        scroll.setOnApplyWindowInsetsListener { view, insets ->
            @Suppress("DEPRECATION")
            view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop, insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
            insets
        }
    }
    override fun onResume() { super.onResume(); render(); WidgetWork.refresh(this) }
    private fun render() {
        val token = ++generation
        val zone = ZoneId.systemDefault(); val date = LocalDate.now(zone); val site = SiteStore.read(this)
        card.findViewById<TextView>(R.id.date_text).text = Bangla.date(date)
        card.findViewById<TextView>(R.id.location_text).text = "${site.label} · অফলাইন"
        executor.execute {
            val day = runCatching { SkyCalculator.calculate(date, zone, site) }.getOrNull()
            handler.post {
                if (isDestroyed || token != generation) return@post
                listOf(R.id.sunrise to day?.sunrise, R.id.sunset to day?.sunset, R.id.moonrise to day?.moonrise, R.id.moonset to day?.moonset).forEach { (id, value) -> card.findViewById<TextView>(id).text = if (day == null) "—" else Bangla.time(value, zone) }
                if (listener == null) status.text = if (day == null) "সময় গণনা করা যায়নি।" else "নির্বাচিত অবস্থান: ${site.label}"
            }
        }
    }
    private fun updateSite() { render(); WidgetWork.refresh(this) }
    private fun requestGps() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), 10); return
        }
        startGps()
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 10) { if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) startGps() else status.text = "GPS-এর জন্য নির্ভুল অবস্থানের অনুমতি দিন অথবা নিজে অবস্থান লিখুন।" }
    }
    @Suppress("MissingPermission")
    private fun startGps() {
        stopGps()
        if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) { status.text = "ফোনের Location চালু করুন।"; return }
        status.text = "GPS অবস্থান খোঁজা হচ্ছে…"; gpsButton.isEnabled = false
        val callback = object : LocationListener {
            @Deprecated("Required for older Android versions")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) { stopGps(); status.text = "GPS বন্ধ হয়ে গেছে।" }
            override fun onLocationChanged(location: Location) {
            val label = Bangla.digits(String.format(java.util.Locale.ROOT, "GPS %.3f°, %.3f°", location.latitude, location.longitude))
            SiteStore.save(this@MainActivity, Site(location.latitude, location.longitude, label)); stopGps(); updateSite()
        } }
        listener = callback
        try { manager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0L, 0f, callback, Looper.getMainLooper()); handler.postDelayed(timeout, 60_000) }
        catch (_: Exception) { stopGps(); status.text = "GPS চালু করা যায়নি। নিজে অবস্থান লিখুন।" }
    }
    private fun stopGps() { handler.removeCallbacks(timeout); listener?.let { runCatching { manager.removeUpdates(it) } }; listener = null; gpsButton.isEnabled = true }
    private fun manualLocation() {
        stopGps()
        val site = SiteStore.read(this)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), 0, dp(20), 0) }
        fun field(hintText: String, value: Double) = EditText(this).apply { hint = hintText; inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED; setText(value.toString()); box.addView(this) }
        val lat = field("অক্ষাংশ (-90 থেকে 90)", site.latitude); val lon = field("দ্রাঘিমাংশ (-180 থেকে 180)", site.longitude)
        val dialog = AlertDialog.Builder(this).setTitle("অবস্থান লিখুন").setView(box).setNegativeButton("বাতিল", null).setPositiveButton("সংরক্ষণ", null).create()
        dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val a = lat.text.toString().toDoubleOrNull(); val b = lon.text.toString().toDoubleOrNull()
            if (a == null || !a.isFinite() || a !in -90.0..90.0) { lat.error = "সঠিক অক্ষাংশ দিন"; return@setOnClickListener }
            if (b == null || !b.isFinite() || b !in -180.0..180.0) { lon.error = "সঠিক দ্রাঘিমাংশ দিন"; return@setOnClickListener }
            SiteStore.save(this, Site(a, b, Bangla.digits(String.format(java.util.Locale.ROOT, "%.3f°, %.3f°", a, b)))); dialog.dismiss(); updateSite()
        } }; dialog.show()
    }
    override fun onStop() { stopGps(); super.onStop() }
    override fun onDestroy() { generation++; handler.removeCallbacksAndMessages(null); executor.shutdownNow(); super.onDestroy() }
}
