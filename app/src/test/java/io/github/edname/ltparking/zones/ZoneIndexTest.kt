package io.github.edname.ltparking.zones

import io.github.edname.ltparking.tariff.ZoneColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ZoneIndexTest {
    // A yellow square (0..10) with a hole (4..6), and a red square (8..12) overlapping it.
    private val geojson = """
        {"type":"FeatureCollection","features":[
          {"type":"Feature","properties":{"objectid":1,"zona":"Geltona"},
           "geometry":{"type":"Polygon","coordinates":[
             [[0,0],[10,0],[10,10],[0,10],[0,0]],
             [[4,4],[6,4],[6,6],[4,6],[4,4]]]}},
          {"type":"Feature","properties":{"objectid":2,"zona":"Raudona"},
           "geometry":{"type":"MultiPolygon","coordinates":[[
             [[8,8],[12,8],[12,12],[8,12],[8,8]]]]}},
          {"type":"Feature","properties":{"objectid":3,"zona":"Unknown"},
           "geometry":{"type":"Polygon","coordinates":[[[20,20],[21,20],[21,21],[20,20]]]}}
        ]}
    """.trimIndent()

    private val index = ZoneIndex.parse(geojson)

    @Test fun skipsUnknownZones() = assertEquals(2, index.polygons.size)

    @Test fun findsZone() = assertEquals(ZoneColor.YELLOW, index.find(lat = 2.0, lon = 2.0)?.zone)

    @Test fun holeIsOutside() = assertNull(index.find(lat = 5.0, lon = 5.0))

    @Test fun overlapPicksMoreExpensive() = assertEquals(ZoneColor.RED, index.find(lat = 9.0, lon = 9.0)?.zone)

    @Test fun outsideEverything() = assertNull(index.find(lat = 50.0, lon = 50.0))
}
