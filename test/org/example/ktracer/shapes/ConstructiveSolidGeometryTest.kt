package org.example.ktracer.shapes

import org.example.ktracer.composites.Intersection
import org.example.ktracer.composites.Intersections
import org.example.ktracer.composites.Ray
import org.example.ktracer.primitives.Point
import org.example.ktracer.primitives.Transformations.translation
import org.example.ktracer.primitives.Vector
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource
import java.util.stream.Stream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ConstructiveSolidGeometryTest {
    @Test
    fun `constructing and inspecting csg`() {
        val sphere = Sphere()
        val cube = Cube()
        val csg = ConstructiveSolidGeometry(ConstructiveSolidGeometry.Operand.UNION, sphere, cube)
        assertEquals(ConstructiveSolidGeometry.Operand.UNION, csg.operand)
        assertEquals(sphere, csg.left)
        assertEquals(cube, csg.right)
        assertEquals(csg, sphere.parent)
        assertEquals(csg, cube.parent)
    }

    @ParameterizedTest
    @MethodSource("evaluating csg union operation data")
    fun `evaluating csg union operation`(leftHit: Boolean, inLeft: Boolean, inRight: Boolean, expected: Boolean) {
        val result = ConstructiveSolidGeometry.intersectionAllowed(ConstructiveSolidGeometry.Operand.UNION, leftHit, inLeft, inRight)
        assertEquals(expected, result)
    }

    @ParameterizedTest
    @MethodSource("evaluating csg intersection operation data")
    fun `evaluating csg intersection operation`(leftHit: Boolean, inLeft: Boolean, inRight: Boolean, expected: Boolean) {
        val result = ConstructiveSolidGeometry.intersectionAllowed(ConstructiveSolidGeometry.Operand.INTERSECTION, leftHit, inLeft, inRight)
        assertEquals(expected, result)
    }

    @ParameterizedTest
    @MethodSource("evaluating csg difference operation data")
    fun `evaluating csg difference operation`(leftHit: Boolean, inLeft: Boolean, inRight: Boolean, expected: Boolean) {
        val result = ConstructiveSolidGeometry.intersectionAllowed(ConstructiveSolidGeometry.Operand.DIFFERENCE, leftHit, inLeft, inRight)
        assertEquals(expected, result)
    }

    @ParameterizedTest
    @MethodSource("filtering intersections data")
    fun `filtering intersections`(operation: ConstructiveSolidGeometry.Operand, index0: Int, index1: Int) {
        val sphere = Sphere()
        val cube = Cube()
        val csg = ConstructiveSolidGeometry(operation, sphere, cube)
        val intersections = Intersections(Intersection(0, sphere), Intersection(1, cube), Intersection(2, sphere), Intersection(3, cube))
        val result: Intersections = csg.filterIntersections(intersections)
        assertEquals(2, result.size)
        assertEquals(intersections[index0], result[0])
        assertEquals(intersections[index1], result[1])
    }

    @Test
    fun `ray misses csg`() {
        val csg = ConstructiveSolidGeometry(ConstructiveSolidGeometry.Operand.UNION, Sphere(), Cube())
        val ray = Ray(Point(0, 2, -5), Vector.FORWARD)
        val intersections = Intersections()
        csg.localIntersect(ray, intersections)
        assertTrue(intersections.isEmpty())
    }

    @Test
    fun `ray hits csg`() {
        val sphere1 = Sphere()
        val sphere2 = Sphere()
        sphere2.transformation = translation(0, 0, 0.5)
        val csg = ConstructiveSolidGeometry(ConstructiveSolidGeometry.Operand.UNION, sphere1, sphere2)
        val ray = Ray(Point(0, 0, -5), Vector.FORWARD)
        val intersections = Intersections()
        csg.localIntersect(ray, intersections)
        assertEquals(2, intersections.size)
        assertEquals(4.0, intersections[0].distance)
        assertEquals(sphere1, intersections[0].shape)
        assertEquals(6.5, intersections[1].distance)
        assertEquals(sphere2, intersections[1].shape)
    }

    @Test
    fun `csgs built alike are equal and hash without recursion`() {
        val first = ConstructiveSolidGeometry(ConstructiveSolidGeometry.Operand.UNION, Sphere(), Cube())
        val second = ConstructiveSolidGeometry(ConstructiveSolidGeometry.Operand.UNION, Sphere(), Cube())
        val differentOperand = ConstructiveSolidGeometry(ConstructiveSolidGeometry.Operand.DIFFERENCE, Sphere(), Cube())
        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertNotEquals(first, differentOperand)
    }

    @Test
    fun `filtering intersections distinguishes identical shapes by identity`() {
        val left = Sphere()
        val right = Sphere()
        val csg = ConstructiveSolidGeometry(ConstructiveSolidGeometry.Operand.DIFFERENCE, left, right)
        assertEquals(left, right)
        val intersections = Intersections(
            Intersection(0, left),
            Intersection(1, right),
            Intersection(2, left),
            Intersection(3, right),
        )
        val result = csg.filterIntersections(intersections)
        assertEquals(2, result.size)
        assertEquals(intersections[0], result[0])
        assertEquals(intersections[1], result[1])
    }

    @Test
    fun `normal on child of transformed csg accounts for csg transform`() {
        val sphere = Sphere()
        ConstructiveSolidGeometry(
            ConstructiveSolidGeometry.Operand.UNION,
            sphere,
            Cube(),
            transformation = translation(5, 0, 0),
        )
        assertEquals(Vector.UP, sphere.normalAt(Point(5, 1, 0)))
    }

    @Test
    fun `filtering intersections when csg operand is a group`() {
        val sphere = Sphere()
        val group = Group().apply { add(sphere) }
        val cube = Cube()
        val csg = ConstructiveSolidGeometry(ConstructiveSolidGeometry.Operand.UNION, group, cube)
        val intersections = Intersections(
            Intersection(0, sphere),
            Intersection(1, cube),
            Intersection(2, sphere),
            Intersection(3, cube),
        )
        val result = csg.filterIntersections(intersections)
        assertEquals(2, result.size)
        assertEquals(intersections[0], result[0])
        assertEquals(intersections[3], result[1])
    }

    companion {
        fun `evaluating csg union operation data`(): Stream<Arguments> {
            return Stream.of(
                arguments(true, true, true, false),
                arguments(true, true, false, true),
                arguments(true, false, true, false),
                arguments(true, false, false, true),
                arguments(false, true, true, false),
                arguments(false, true, false, false),
                arguments(false, false, true, true),
                arguments(false, false, false, true),
            )
        }

        fun `evaluating csg intersection operation data`(): Stream<Arguments> {
            return Stream.of(
                arguments(true, true, true, true),
                arguments(true, true, false, false),
                arguments(true, false, true, true),
                arguments(true, false, false, false),
                arguments(false, true, true, true),
                arguments(false, true, false, true),
                arguments(false, false, true, false),
                arguments(false, false, false, false),
            )
        }

        fun `evaluating csg difference operation data`(): Stream<Arguments> {
            return Stream.of(
                arguments(true, true, true, false),
                arguments(true, true, false, true),
                arguments(true, false, true, false),
                arguments(true, false, false, true),
                arguments(false, true, true, true),
                arguments(false, true, false, true),
                arguments(false, false, true, false),
                arguments(false, false, false, false),
            )
        }

        fun `filtering intersections data`(): Stream<Arguments> {
            return Stream.of(
                arguments(ConstructiveSolidGeometry.Operand.UNION, 0, 3),
                arguments(ConstructiveSolidGeometry.Operand.INTERSECTION, 1, 2),
                arguments(ConstructiveSolidGeometry.Operand.DIFFERENCE, 0, 1),
            )
        }
    }
}
