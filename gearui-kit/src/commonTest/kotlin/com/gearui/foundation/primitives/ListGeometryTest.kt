package com.gearui.foundation.primitives

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListGeometryTest {
    @Test
    fun movingOriginDoesNotRepublishStationaryBottom() {
        val geometry = ListGeometry()
        assertTrue(geometry.update(2f, 3f, 300f))
        repeat(500) { assertFalse(geometry.update(2f, 3f, 300f)) }
        assertFalse(geometry.update(-1f, 8f, 300f))
        assertEquals(-1f, geometry.origin.x)
        assertEquals(8f, geometry.origin.y)
        assertTrue(geometry.update(-1f, 8f, 200f))
        assertTrue(geometry.update(0f, 0f, 0f))
    }
}
