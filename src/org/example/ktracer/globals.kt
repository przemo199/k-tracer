package org.example.ktracer

import kotlin.math.absoluteValue
import kotlin.math.sqrt

const val EPSILON = 0.00000008

const val MIN = -Double.MAX_VALUE

const val MAX = Double.MAX_VALUE

infix fun Double.coarseEquals(other: Double): Boolean = this == other || (this - other).absoluteValue < EPSILON

fun Double.squared(): Double = this * this

value class Solutions(val min: Double, val max: Double)

fun solveQuadratic(a: Double, b: Double, c: Double): Solutions? {
    val discriminant = b.squared() - 4.0 * a * c
    if (discriminant < 0.0) {
        return null
    }
    val doubleA = 2.0 * a
    val discriminantRoot = sqrt(discriminant)
    val solution1 = (-b - discriminantRoot) / doubleA
    val solution2 = (-b + discriminantRoot) / doubleA
    return if (solution1 < solution2) Solutions(solution1, solution2) else Solutions(solution2, solution1)
}

value class Distances(val min: Double, val max: Double)

fun checkAxis(origin: Double, direction: Double, min: Double, max: Double): Distances {
    val distanceMinNumerator = min - origin
    val distanceMaxNumerator = max - origin

    var distanceMin: Double
    var distanceMax: Double

    if (direction.absoluteValue >= EPSILON) {
        distanceMin = distanceMinNumerator / direction
        distanceMax = distanceMaxNumerator / direction
    } else {
        distanceMin = distanceMinNumerator * MAX
        distanceMax = distanceMaxNumerator * MAX
    }

    return if (distanceMin > distanceMax) {
        Distances(distanceMax, distanceMin)
    } else {
        Distances(distanceMin, distanceMax)
    }
}
