package com.escapin.android.data.map

import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

/** Groups pins that touch on screen into clusters */

/** Item shown on the map: a single pin or a cluster of close pins */
sealed interface MapItem {
    data class Single(val pin: MapPin) : MapItem

    data class Cluster(
        val pins: List<MapPin>,
        val latitude: Double,
        val longitude: Double,
    ) : MapItem {
        val count: Int get() = pins.size
        val commonType: PinType? get() = pins.map { it.type }.distinct().singleOrNull()
    }
}

private const val CLUSTER_MERGE_DISTANCE_DP = 56.0 // Screen distance (dp) below which two elements merge
private const val WORLD_DP_AT_ZOOM_0 = 512.0 // World size at zoom level 0 (512-pixel tiles in MapLibre)
private const val MAX_MERCATOR_LAT = 85.05112878
const val CLUSTER_MAX_ZOOM = 17.0 // Maximum zoom for merging

private class Node(var x: Double, var y: Double, val pins: MutableList<MapPin>) {
    fun mergeInto(other: Node) {
        val total = (pins.size + other.pins.size).toDouble()
        x = (x * pins.size + other.x * other.pins.size) / total
        y = (y * pins.size + other.y * other.pins.size) / total
        pins += other.pins
    }
}

/** Merges pins that touch on screen at this [zoom]; [keepSeparate] is never merged */
fun clusterPins(
    pins: List<MapPin>,
    zoom: Double,
    keepSeparate: String? = null,
): List<MapItem> {
    if (zoom >= CLUSTER_MAX_ZOOM) {
        return pins.map { MapItem.Single(it) }
    }

    val worldSize = WORLD_DP_AT_ZOOM_0 * 2.0.pow(zoom)
    val separate = pins.filter { it.id == keepSeparate }
    val nodes = pins
        .filter { it.id != keepSeparate }
        .mapTo(mutableListOf()) { pin ->
            Node(
                x = lngToWorldX(pin.longitude, worldSize),
                y = latToWorldY(pin.latitude, worldSize),
                pins = mutableListOf(pin),
            )
        }

    mergeNearbyNodes(nodes)

    val items = nodes.map { node ->
        if (node.pins.size == 1) {
            MapItem.Single(node.pins.first())

        } else {
            MapItem.Cluster(
                pins = node.pins,
                latitude = node.pins.map { it.latitude }.average(),
                longitude = node.pins.map { it.longitude }.average(),
            )
        }
    }

    return items + separate.map { MapItem.Single(it) }
}

private fun mergeNearbyNodes(nodes: MutableList<Node>) {
    var merged = true

    while (merged) {
        merged = false
        var i = 0

        while (i < nodes.size) {
            val a = nodes[i]
            var j = i + 1

            while (j < nodes.size) {
                val b = nodes[j]
                if (hypot(a.x - b.x, a.y - b.y) < CLUSTER_MERGE_DISTANCE_DP) {
                    a.mergeInto(b)
                    nodes.removeAt(j)
                    merged = true

                } else {
                    j++
                }
            }
            i++
        }
    }
}

private fun lngToWorldX(longitude: Double, worldSize: Double): Double {
    return (longitude + 180.0) / 360.0 * worldSize
}

private fun latToWorldY(latitude: Double, worldSize: Double): Double {
    val clampedLat = latitude.coerceIn(-MAX_MERCATOR_LAT, MAX_MERCATOR_LAT)
    val latRad = clampedLat * PI / 180.0
    return (0.5 - ln(tan(PI / 4.0 + latRad / 2.0)) / (2.0 * PI)) * worldSize
}
