package org.example.ktracer.composites

class Intersections : MutableList<Intersection> by ArrayList() {
    fun hit(): Intersection? {
        var closest: Intersection? = null
        for (i in 0 until size) {
            val candidate = this[i]
            if (candidate.distance >= 0.0 && (closest == null || candidate.distance < closest.distance)) {
                closest = candidate
            }
        }
        return closest
    }

    override fun toString(): String {
        return "Intersections(${joinToString(", ")})"
    }

    companion {
        operator fun invoke(vararg intersections: Intersection): Intersections = Intersections().apply {
            addAll(intersections)
        }
    }
}
