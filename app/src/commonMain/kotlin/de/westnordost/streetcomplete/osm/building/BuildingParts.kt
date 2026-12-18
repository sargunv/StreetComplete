package de.westnordost.streetcomplete.osm.building

import de.westnordost.streetcomplete.data.osm.geometry.ElementPolygonsGeometry
import de.westnordost.streetcomplete.data.osm.mapdata.Element
import de.westnordost.streetcomplete.data.osm.mapdata.ElementKey
import de.westnordost.streetcomplete.data.osm.mapdata.ElementType
import de.westnordost.streetcomplete.data.osm.mapdata.LatLon
import de.westnordost.streetcomplete.data.osm.mapdata.MapDataWithGeometry
import de.westnordost.streetcomplete.data.osm.mapdata.filter
import de.westnordost.streetcomplete.data.osm.mapdata.key
import de.westnordost.streetcomplete.util.math.area
import de.westnordost.streetcomplete.util.math.contains
import de.westnordost.streetcomplete.util.math.isInMultipolygon

data class BuildingPart(
    val element: Element,
    val geometry: ElementPolygonsGeometry,
)

/** Associate OSM `building:part` polygons with their parent `building=*` elements following
 *  Simple 3D Buildings: explicit `type=building` relations (`outline`/`part`) first, then spatial
 *  containment for remaining standalone `building:part` elements. */
fun MapDataWithGeometry.findBuildingParts(
    buildings: Collection<Element>,
): Map<ElementKey, List<BuildingPart>> {
    val buildingPolygons = buildings.mapNotNull { building ->
        getPolygonGeometry(building.key)?.let { building.key to it }
    }.toMap()
    if (buildingPolygons.isEmpty()) return emptyMap()

    val partsByBuilding = HashMap<ElementKey, MutableList<BuildingPart>>()
    val claimedPartKeys = HashSet<ElementKey>()

    // 1. Explicit `type=building` relations (`outline` + `part` roles)
    for (relation in relations) {
        if (relation.tags["type"] != "building") continue
        val outlineKeys = relation.members
            .asSequence()
            .filter { it.role == "outline" }
            .map { it.key }
            .filterTo(HashSet()) { it in buildingPolygons }
        if (outlineKeys.isEmpty()) continue

        val parts = relation.members
            .filter { it.role == "part" && it.key !in buildingPolygons }
            .mapNotNull { getBuildingPart(it.key) }
        if (parts.isEmpty()) continue

        for (outlineKey in outlineKeys) {
            partsByBuilding.getOrPut(outlineKey) { ArrayList() }.addAll(parts)
        }
        parts.mapTo(claimedPartKeys) { it.element.key }
    }

    // 2. Standalone `building:part` elements matched by spatial containment
    val standaloneParts = filter("ways, relations with building:part and building:part != no and !building")
    for (part in standaloneParts) {
        if (part.key in claimedPartKeys || part.key in buildingPolygons) continue
        val geometry = getPolygonGeometry(part.key) ?: continue
        val parentKey = findContainingBuilding(geometry, buildingPolygons) ?: continue
        partsByBuilding.getOrPut(parentKey) { ArrayList() }.add(BuildingPart(part, geometry))
    }

    return partsByBuilding.mapValues { (_, parts) -> parts.distinctBy { it.element.key } }
}

private fun MapDataWithGeometry.getPolygonGeometry(key: ElementKey): ElementPolygonsGeometry? =
    getGeometry(key.type, key.id) as? ElementPolygonsGeometry

private fun MapDataWithGeometry.getBuildingPart(key: ElementKey): BuildingPart? {
    val element = when (key.type) {
        ElementType.WAY -> getWay(key.id)
        ElementType.RELATION -> getRelation(key.id)
        ElementType.NODE -> null
    } ?: return null
    if (element.tags["building:part"] == "no") return null
    val geometry = getPolygonGeometry(key) ?: return null
    return BuildingPart(element, geometry)
}

private fun findContainingBuilding(
    part: ElementPolygonsGeometry,
    buildings: Map<ElementKey, ElementPolygonsGeometry>,
): ElementKey? {
    val point = part.interiorPoint()
    return buildings.entries
        .asSequence()
        .filter { (_, geometry) ->
            point in geometry.bounds && point.isInMultipolygon(geometry.polygons)
        }
        .minByOrNull { (_, geometry) -> geometry.bounds.area() }
        ?.key
}

/** Return a point strictly inside this polygon, falling back to a convex ear centroid when the
 *  area centroid falls outside a concave or courtyard ring. */
private fun ElementPolygonsGeometry.interiorPoint(): LatLon {
    if (center.isInMultipolygon(polygons)) return center
    val outer = polygons.firstOrNull() ?: return center
    val ring = if (outer.size > 1 && outer.first() == outer.last()) outer.dropLast(1) else outer
    if (ring.size < 3) return center
    return ring.indices
        .asSequence()
        .map { i ->
            val a = ring[(i + ring.size - 1) % ring.size]
            val b = ring[i]
            val c = ring[(i + 1) % ring.size]
            LatLon(
                (a.latitude + b.latitude + c.latitude) / 3.0,
                (a.longitude + b.longitude + c.longitude) / 3.0,
            )
        }
        .firstOrNull { it.isInMultipolygon(polygons) }
        ?: center
}
