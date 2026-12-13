package com.pocketcheck_app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParseNumberTest {
    @Test fun parsesFinite() {
        assertEquals(1.5, "1.5".toFiniteDoubleOrNull()!!, 0.0)
        assertEquals(-2.0, "-2".toFiniteDoubleOrNull()!!, 0.0)
    }
    @Test fun rejectsNonFiniteAndGarbage() {
        assertNull("NaN".toFiniteDoubleOrNull())
        assertNull("Infinity".toFiniteDoubleOrNull())
        assertNull("abc".toFiniteDoubleOrNull())
        assertNull("".toFiniteDoubleOrNull())
        val n: String? = null
        assertNull(n.toFiniteDoubleOrNull())
    }
}
