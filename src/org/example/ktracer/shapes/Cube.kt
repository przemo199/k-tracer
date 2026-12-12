package org.example.ktracer.shapes

import kotlin.math.max
import kotlin.math.min
import org.example.ktracer.checkAxis
import org.example.ktracer.coarseEquals
import org.example.ktracer.composites.Intersection
import org.example.ktracer.composites.Intersections
import org.example.ktracer.composites.Material
import org.example.ktracer.composites.Ray
import org.example.ktracer.primitives.Point
import org.example.ktracer.primitives.Transformation
import org.example.ktracer.primitives.Vector

class Cube(
    material: Material = Material(),
    transformation: Transformation = Transformation.identity()
) : Shape(material, transformation) {
    override fun localNormalAt(point: Point): Vector {
        val absPoint = point.abs()
        val maxValue = absPoint.max()
        return when {
            absPoint.x coarseEquals maxValue -> Vector(x = point.x)
            absPoint.y coarseEquals maxValue -> Vector(y = point.y)
            else -> Vector(z = point.z)
        }
    }

    override fun localIntersect(ray: Ray, intersections: Intersections) {
        val distancesX = checkAxis(ray.origin.x, ray.direction.x, AXIS_MIN, AXIS_MAX)
        val distancesY = checkAxis(ray.origin.y, ray.direction.y, AXIS_MIN, AXIS_MAX)
        val distancesZ = checkAxis(ray.origin.z, ray.direction.z, AXIS_MIN, AXIS_MAX)

        val distanceMin = max(max(distancesX.min, distancesY.min), distancesZ.min)
        val distanceMax = min(min(distancesX.max, distancesY.max), distancesZ.max)

        if (distanceMin < distanceMax && distanceMax >= 0) {
            intersections += Intersection(distanceMin, this)
            intersections += Intersection(distanceMax, this)
        }
    }

    override fun boundingBox(): BoundingBox = BoundingBox(Point(-1, -1, -1), Point(1, 1, 1))

    override fun equals(other: Any?): Boolean = this === other || other is Cube && super.equals(other)

    override fun toString(): String = "Cube(material=$material, transformation=$transformation)"

    companion {
        private const val AXIS_MIN = -1.0

        private const val AXIS_MAX = 1.0
    }
}
