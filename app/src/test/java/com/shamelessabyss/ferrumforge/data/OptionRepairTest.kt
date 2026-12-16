package com.shamelessabyss.ferrumforge.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class OptionRepairTest {
    @Test
    fun preservesAuthoredBodyAndShipsExecutableCargoTests() {
        val out = ByteArrayOutputStream()
        writeOptionRepairProject(out, "readings.get(index)\n    .copied()")
        val files = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(out.toByteArray())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                files[entry.name] = zip.readBytes().decodeToString()
            }
        }
        assertEquals(setOf("Cargo.toml", "src/lib.rs", "tests/acceptance.rs", "README.md"), files.keys)
        assertTrue(files.getValue("src/lib.rs").contains("    readings.get(index)\n        .copied()"))
        assertEquals(3, Regex(Regex.escape("#[test]")).findAll(files.getValue("tests/acceptance.rs")).count())
    }

    @Test
    fun refusesEmptyAndOversizeBodies() {
        assertThrows(IllegalArgumentException::class.java) {
            writeOptionRepairProject(ByteArrayOutputStream(), "")
        }
        assertThrows(IllegalArgumentException::class.java) {
            writeOptionRepairProject(ByteArrayOutputStream(), "x".repeat(OPTION_REPAIR_MAX_CHARS + 1))
        }
    }
}
