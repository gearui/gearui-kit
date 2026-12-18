package com.gearui.foundation.primitives

import kotlin.test.Test
import kotlin.test.assertNotSame
import kotlin.test.assertSame

class IconPathCacheTest {
    private val commands = "M0 0L1 1Z"

    @Test
    fun sharesOnlyIdenticalGeometryWithinOneHost() {
        val cache = IconPathCache()
        val path = cache.resolve(commands, 16f, 24f)
        assertSame(path, cache.resolve(commands, 16f, 24f))
        assertNotSame(path, cache.resolve(commands, 32f, 24f))
        assertNotSame(path, cache.resolve(commands, 16f, 48f))
        assertNotSame(path, cache.resolve("M0 1L1 1Z", 16f, 24f))
        assertNotSame(path, IconPathCache().resolve(commands, 16f, 24f))
    }

    @Test
    fun boundsRetentionAndBypassesLargeCommands() {
        val cache = IconPathCache()
        val oldest = cache.resolve(commands, 16f, 1f)
        for (size in 2..65) cache.resolve(commands, 16f, size.toFloat())
        assertNotSame(oldest, cache.resolve(commands, 16f, 1f))
        val large = commands.padEnd(4097)
        assertNotSame(cache.resolve(large, 16f, 1f), cache.resolve(large, 16f, 1f))
    }
}
