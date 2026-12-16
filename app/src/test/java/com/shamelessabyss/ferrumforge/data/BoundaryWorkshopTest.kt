package com.shamelessabyss.ferrumforge.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class BoundaryWorkshopTest {
    @Test
    fun exportsExactAuthoredTestsAndAnIntentionallyBuggyLibrary() {
        val learnerTests = boundaryStarterTest + "\n#[test]\nfn upper() { assert_eq!(display_percent(100), 100); }"
        val out = ByteArrayOutputStream()
        writeBoundaryWorkshopProject(out, learnerTests)
        val entries = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes().decodeToString()
            }
        }
        assertEquals(setOf("Cargo.toml", "src/lib.rs", "tests/boundaries.rs", "README.md"), entries.keys)
        assertEquals(boundaryBuggyExample + "\n", entries["src/lib.rs"])
        assertEquals("use boundary_workshop::display_percent;\n\n$learnerTests\n", entries["tests/boundaries.rs"])
        assertTrue(entries.getValue("README.md").contains("cargo test --offline"))
    }

    @Test
    fun refusesEmptyAndOversizeDrafts() {
        assertThrows(IllegalArgumentException::class.java) {
            writeBoundaryWorkshopProject(ByteArrayOutputStream(), "  ")
        }
        assertThrows(IllegalArgumentException::class.java) {
            writeBoundaryWorkshopProject(ByteArrayOutputStream(), "x".repeat(BOUNDARY_TEST_LIMIT + 1))
        }
    }
}
