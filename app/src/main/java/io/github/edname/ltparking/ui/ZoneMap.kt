package io.github.edname.ltparking.ui

import android.annotation.SuppressLint
import android.graphics.Color
import android.location.Location
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import io.github.edname.ltparking.tariff.ZoneColor
import kotlinx.coroutines.delay
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource

/** Free vector tiles without an API key (https://openfreemap.org). */
private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private val VILNIUS = LatLng(54.6872, 25.2797)

private const val SOURCE = "zones"
private const val LAYER_FILL = "zones-fill"
private const val LAYER_LINE = "zones-line"
private const val LAYER_SELECTED = "zones-selected"

/**
 * The zone map. [onTap] gets the tapped point; [locationEnabled] shows the user's position;
 * every change of [recenter] moves the camera to the user and reports the position via [onLocation].
 */
@Composable
fun ZoneMap(
    geojson: String?,
    selectedObjectId: Long?,
    locationEnabled: Boolean,
    recenter: Int,
    onTap: (lat: Double, lon: Double) -> Unit,
    onLocation: (Location?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember { MapView(context).apply { onCreate(Bundle()) } }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    val tap by rememberUpdatedState(onTap)
    val located by rememberUpdatedState(onLocation)

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { m ->
            m.cameraPosition = CameraPosition.Builder().target(VILNIUS).zoom(13.0).build()
            m.uiSettings.isRotateGesturesEnabled = false
            m.uiSettings.isTiltGesturesEnabled = false
            m.addOnMapClickListener { p -> tap(p.latitude, p.longitude); true }
            m.setStyle(Style.Builder().fromUri(STYLE_URL)) { s ->
                addZoneLayers(s)
                map = m
                style = s
            }
        }
    }

    LaunchedEffect(style, geojson) {
        val s = style ?: return@LaunchedEffect
        if (geojson != null) s.getSourceAs<GeoJsonSource>(SOURCE)?.setGeoJson(geojson)
    }

    LaunchedEffect(style, selectedObjectId) {
        val s = style ?: return@LaunchedEffect
        (s.getLayer(LAYER_SELECTED) as? LineLayer)?.setFilter(
            Expression.eq(Expression.get("objectid"), Expression.literal(selectedObjectId ?: -1L))
        )
    }

    LaunchedEffect(style, locationEnabled) {
        val m = map ?: return@LaunchedEffect
        val s = style ?: return@LaunchedEffect
        if (locationEnabled) enableLocation(context, m, s)
    }

    LaunchedEffect(recenter) {
        if (recenter == 0) return@LaunchedEffect
        val m = map ?: return@LaunchedEffect
        val lc = m.locationComponent
        if (!lc.isLocationComponentActivated) return@LaunchedEffect
        // The first fix can take a few seconds after the permission was granted.
        var loc = lc.lastKnownLocation
        var waited = 0
        while (loc == null && waited < 15_000) {
            delay(500); waited += 500
            loc = lc.lastKnownLocation
        }
        if (loc != null) {
            m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(loc.latitude, loc.longitude), 16.0))
        }
        located(loc)
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

@SuppressLint("MissingPermission") // only called after the location permission was granted
private fun enableLocation(context: android.content.Context, map: MapLibreMap, style: Style) {
    val lc = map.locationComponent
    if (!lc.isLocationComponentActivated) {
        lc.activateLocationComponent(LocationComponentActivationOptions.builder(context, style).build())
    }
    lc.isLocationComponentEnabled = true
    lc.cameraMode = CameraMode.NONE
    lc.renderMode = RenderMode.NORMAL
}

private fun addZoneLayers(s: Style) {
    s.addSource(GeoJsonSource(SOURCE))
    val color = Expression.match(
        Expression.get("zona"),
        Expression.color(Color.GRAY),
        *ZoneColor.entries.map { Expression.stop(it.arcgisName, Expression.color(it.argb)) }.toTypedArray(),
    )
    s.addLayer(FillLayer(LAYER_FILL, SOURCE).withProperties(PropertyFactory.fillColor(color), PropertyFactory.fillOpacity(0.35f)))
    s.addLayer(LineLayer(LAYER_LINE, SOURCE).withProperties(PropertyFactory.lineColor(color), PropertyFactory.lineWidth(1.5f)))
    s.addLayer(
        LineLayer(LAYER_SELECTED, SOURCE)
            .withProperties(PropertyFactory.lineColor(Color.BLACK), PropertyFactory.lineWidth(4f))
            .withFilter(Expression.eq(Expression.get("objectid"), Expression.literal(-1L)))
    )
}
