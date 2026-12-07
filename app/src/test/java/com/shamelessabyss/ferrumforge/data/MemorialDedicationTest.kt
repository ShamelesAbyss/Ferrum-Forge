package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MemorialDedicationTest {
    @Test
    fun preservesTheExactMemorialDedication() {
        assertEquals("Ashlan Haley Rapponotti", MemorialDedication.NAME)
        assertEquals("June 21, 2003 – November 13, 2026", MemorialDedication.DATES)
        assertEquals(
            "May the things we create carry a little of the light left behind by those we love.",
            MemorialDedication.QUOTE
        )
    }
}
