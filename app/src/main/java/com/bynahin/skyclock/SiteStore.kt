package com.bynahin.skyclock

import android.content.Context

internal object SiteStore {
    private val fallback = Site(24.75636, 90.40646, "ময়মনসিংহ (ডিফল্ট)")
    private fun prefs(context: Context) = context.getSharedPreferences("sky_location", Context.MODE_PRIVATE)
    fun read(context: Context): Site {
        val p = prefs(context)
        return runCatching { Site(p.getString("lat", null)!!.toDouble(), p.getString("lon", null)!!.toDouble(), p.getString("label", null)!!) }.getOrDefault(fallback)
    }
    fun save(context: Context, site: Site) { prefs(context).edit().putString("lat", site.latitude.toString()).putString("lon", site.longitude.toString()).putString("label", site.label).apply() }
    fun reset(context: Context) { prefs(context).edit().clear().apply() }
}
