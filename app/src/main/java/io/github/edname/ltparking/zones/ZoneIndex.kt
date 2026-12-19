package io.github.edname.ltparking.zones

import io.github.edname.ltparking.tariff.ZoneColor
import org.json.JSONArray
import org.json.JSONObject

/** One zone polygon from the ArcGIS layer. Rings are lists of (lon, lat); the first ring is the outer one. */
data class ZonePolygon(val objectId: Long, val zone: ZoneColor, val polygons: List<List<List<DoubleArray>>>)

/** Point-in-polygon lookup over the Vilnius zone layer (same approach m.Parking used for auto-detection). */
class ZoneIndex(val polygons: List<ZonePolygon>) {

    /** The zone at [lat]/[lon]; if zones overlap, the most expensive one wins (paying for it covers cheaper ones). */
    fun find(lat: Double, lon: Double): ZonePolygon? =
        polygons.filter { p -> p.polygons.any { contains(it, lon, lat) } }.minByOrNull { it.zone.ordinal }

    companion object {
        fun parse(geojson: String): ZoneIndex {
            val features = JSONObject(geojson).getJSONArray("features")
            val out = ArrayList<ZonePolygon>(features.length())
            for (i in 0 until features.length()) {
                val f = features.getJSONObject(i)
                val props = f.optJSONObject("properties") ?: continue
                val zone = ZoneColor.fromArcgis(props.optString("zona")) ?: continue
                val geom = f.optJSONObject("geometry") ?: continue
                val coords = geom.getJSONArray("coordinates")
                val polys = when (geom.optString("type")) {
                    "Polygon" -> listOf(rings(coords))
                    "MultiPolygon" -> (0 until coords.length()).map { rings(coords.getJSONArray(it)) }
                    else -> continue
                }
                out += ZonePolygon(props.optLong("objectid", i.toLong()), zone, polys)
            }
            return ZoneIndex(out)
        }

        private fun rings(a: JSONArray): List<List<DoubleArray>> = (0 until a.length()).map { r ->
            val ring = a.getJSONArray(r)
            (0 until ring.length()).map { p ->
                val pt = ring.getJSONArray(p)
                doubleArrayOf(pt.getDouble(0), pt.getDouble(1))
            }
        }

        /** Inside the outer ring and outside every hole. */
        fun contains(rings: List<List<DoubleArray>>, x: Double, y: Double): Boolean =
            rings.isNotEmpty() && inRing(rings[0], x, y) && rings.drop(1).none { inRing(it, x, y) }

        private fun inRing(ring: List<DoubleArray>, x: Double, y: Double): Boolean {
            var inside = false
            var j = ring.size - 1
            for (i in ring.indices) {
                val (xi, yi) = ring[i].let { it[0] to it[1] }
                val (xj, yj) = ring[j].let { it[0] to it[1] }
                if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside
                j = i
            }
            return inside
        }
    }
}
