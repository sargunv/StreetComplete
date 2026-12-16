package de.westnordost.streetcomplete.screens.main.map

import de.westnordost.streetcomplete.data.osm.geometry.ElementGeometry
import org.maplibre.compose.camera.CameraAnimation
import org.maplibre.compose.camera.CameraFit
import org.maplibre.compose.camera.CameraUpdate
import org.maplibre.compose.camera.DpPadding
import org.maplibre.compose.map.MapState
import kotlin.math.abs
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds

/** Zoom to the given [geometry], keeping it clear of the [margin] in addition to the map's viewport
 *  insets. */
suspend fun MapState.animateTo(geometry: ElementGeometry, margin: DpPadding = DpPadding.Zero) {
    val camera = cameraPosition
    val fitted = cameraForGeometry(
        geometry.toGeometry(),
        CameraFit(bearing = camera.bearing, pitch = camera.pitch, margin = margin),
    ) ?: return
    // zoom in a bit less than fully to keep a margin around the element, and not too far for points
    val targetZoom = min(fitted.zoom - 0.5, 19.0)
    val zoomDiff = abs(camera.zoom - targetZoom)
    animateCamera(
        update = CameraUpdate(
            center = fitted.center,
            // only zoom if the difference is big enough
            zoom = if (zoomDiff > 0.5) targetZoom else null,
        ),
        // more animation duration for longer zooms
        animation = CameraAnimation.Ease {
            duration = (450.milliseconds * zoomDiff).coerceAtLeast(450.milliseconds)
        },
    )
}
