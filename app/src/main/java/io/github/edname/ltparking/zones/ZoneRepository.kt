package io.github.edname.ltparking.zones

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Vilnius paid zones from the City of Vilnius public ArcGIS service (docs/zones-and-payment.md).
 * Downloaded at runtime and cached; the data is not shipped in the repository.
 */
class ZoneRepository(context: Context) {
    private val cache = File(context.filesDir, "vilnius-zones.geojson")
    private val client = OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build()

    data class Zones(val geojson: String, val index: ZoneIndex, val fetchedAt: Long)

    /** Cached zones, if any. */
    suspend fun cached(): Zones? = withContext(Dispatchers.IO) {
        if (!cache.exists()) return@withContext null
        runCatching { cache.readText().let { Zones(it, ZoneIndex.parse(it), cache.lastModified()) } }.getOrNull()
    }

    /** Downloads fresh zones and caches them. Throws on network or format errors. */
    suspend fun refresh(): Zones = withContext(Dispatchers.IO) {
        val url = LAYER_URL.toHttpUrl().newBuilder()
            .addQueryParameter("where", "1=1")
            .addQueryParameter("outFields", "objectid,zona")
            .addQueryParameter("outSR", "4326")
            .addQueryParameter("f", "geojson")
            .build()
        val body = client.newCall(Request.Builder().url(url).build()).execute().use { r ->
            check(r.isSuccessful) { "HTTP ${r.code}" }
            r.body.string()
        }
        val index = ZoneIndex.parse(body)
        check(index.polygons.isNotEmpty()) { "no zones in response" }
        val tmp = File(cache.parentFile, cache.name + ".tmp")
        tmp.writeText(body)
        tmp.renameTo(cache)
        Zones(body, index, System.currentTimeMillis())
    }

    /** Cache if it is fresh enough, otherwise download (falling back to an old cache when offline). */
    suspend fun load(): Zones {
        val c = cached()
        if (c != null && System.currentTimeMillis() - c.fetchedAt < MAX_AGE_MS) return c
        return runCatching { refresh() }.getOrElse { e -> c ?: throw e }
    }

    companion object {
        const val LAYER_URL =
            "https://arcgis.sviesoforai.lt/arcgis/rest/services/VIS/Vilnius_sde_dynamic/MapServer/26/query"
        private const val MAX_AGE_MS = 7L * 24 * 60 * 60 * 1000
    }
}
