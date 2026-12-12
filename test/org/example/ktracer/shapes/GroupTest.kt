package org.example.ktracer.shapes

import org.example.ktracer.composites.Ray
import org.example.ktracer.primitives.Matrix
import org.example.ktracer.primitives.Point
import org.example.ktracer.primitives.Transformations
import org.example.ktracer.primitives.Vector
import kotlin.math.PI
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import org.example.ktracer.composites.Intersections

class GroupTest {
    private val group = Group()

    @Test
    fun `creating group`() {
        assertEquals(Matrix.identity(), group.transformation)
        assertTrue(group.children.isEmpty())
    }

    @Test
    fun `add child to a group`() {
        val sphere = Sphere()
        group  += sphere
        assertTrue(group.children.isNotEmpty())
        assertTrue(sphere in group.children)
        assertEquals(group, sphere.parent)
    }

    @Test
    fun `intersecting ray with an empty group`() {
        val ray = Ray(Point.ORIGIN, Vector.FORWARD)
        val intersections = Intersections()
        ray.intersect(group, intersections)
        assertTrue(intersections.isEmpty())
    }

    @Test
    fun `intersecting ray with non-empty group`() {
        val sphere1 = Sphere()
        val sphere2 = Sphere()
        sphere2.transformation = Transformations.translation(0, 0, -3)
        val sphere3 = Sphere()
        sphere3.transformation = Transformations.translation(5, 0, 0)
        group += sphere1
        group += sphere2
        group += sphere3
        val ray = Ray(Point(0, 0, -5), Vector.FORWARD)
        val intersections = Intersections()
        ray.intersect(group, intersections)
        assertEquals(4, intersections.size)
        assertEquals(sphere2, intersections[0].shape)
        assertEquals(sphere2, intersections[1].shape)
        assertEquals(sphere1, intersections[2].shape)
        assertEquals(sphere1, intersections[3].shape)
    }

    @Test
    fun `intersecting ray with transformed group`() {
        group.transformation = Transformations.scaling(2, 2, 2)
        val sphere = Sphere()
        sphere.transformation = Transformations.translation(5, 0, 0)
        group += sphere
        val ray = Ray(Point(10, 0, -10), Vector.FORWARD)
        val intersections = Intersections()
        ray.intersect(group, intersections)
        assertEquals(2, intersections.size)
    }

    @Test
    fun `converting point from world to object space`() {
        group.transformation = Transformations.rotationY(PI / 2.0)
        val group2 = Group()
        group2.transformation = Transformations.scaling(2, 2, 2)
        group += group2
        val sphere = Sphere()
        sphere.transformation = Transformations.translation(5, 0, 0)
        group2 += sphere
        val point = sphere.worldToObject(Point(-2, 0, -10))
        assertEquals(Point(0, 0, -1), point)
    }

    @Test
    fun `converting normal from world to object space`() {
        group.transformation = Transformations.rotationY(PI / 2.0)
        val group2 = Group()
        group2.transformation = Transformations.scaling(1, 2, 3)
        group += group2
        val sphere = Sphere()
        sphere.transformation = Transformations.translation(5, 0, 0)
        group2 += sphere
        val normal = sphere.normalToWorld(Vector(sqrt(3.0) / 3.0, sqrt(3.0) / 3.0, sqrt(3.0) / 3.0))
        assertEquals(Vector(0.28571428571428575, 0.42857142857142855, -0.8571428571428571), normal)
    }

    @Test
    fun `finding normal on a child shape`() {
        group.transformation = Transformations.rotationY(PI / 2.0)
        val group2 = Group()
        group2.transformation = Transformations.scaling(1, 2, 3)
        group += group2
        val sphere = Sphere()
        sphere.transformation = Transformations.translation(5, 0, 0)
        group2 += sphere
        val normal = sphere.normalAt(Point(1.7321, 1.1547, -5.5774))
        assertEquals(Vector(0.28570368184140726, 0.42854315178114105, -0.8571605294481017), normal)
    }

    @Test
    fun `partitioning group's children`() {
        val sphere1 = Sphere()
        sphere1.transformation = Transformations.translation(-2, 0, 0)
        val sphere2 = Sphere()
        sphere2.transformation = Transformations.translation(2, 0, 0)
        val sphere3 = Sphere()
        val group = Group()
        group += sphere1
        group += sphere2
        group += sphere3
        val [left, right] = group.partitionChildren()

        assertEquals(1, group.children.size)
        assertEquals(1, left.size)
        assertEquals(1, right.size)
        assertTrue(sphere3 in group)
        assertTrue(sphere1 in left)
        assertTrue(sphere2 in right)
    }

    @Test
    fun `creating subgroup from a list of children`() {
        val sphere1 = Sphere()
        val sphere2 = Sphere()
        group.addSubGroup(listOf(sphere1, sphere2))

        assertEquals(1, group.children.size)
        assertTrue(sphere1 in group.children.first())
        assertTrue(sphere2 in group.children.first())
    }

    @Test
    fun `groups built alike are equal and hash without recursion`() {
        val first = Group().apply { add(Sphere()) }
        val second = Group().apply { add(Sphere()) }
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun `alike shapes in differently placed groups differ`() {
        val first = Group(transformation = Transformations.translation(1, 0, 0)).apply { add(Sphere()) }
        val second = Group(transformation = Transformations.translation(2, 0, 0)).apply { add(Sphere()) }
        assertNotEquals(first.children[0], second.children[0])
    }
}
