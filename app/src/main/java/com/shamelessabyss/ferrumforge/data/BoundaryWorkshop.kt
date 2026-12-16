package com.shamelessabyss.ferrumforge.data

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal const val BOUNDARY_TEST_LIMIT = 8192

internal val boundaryBuggyExample = """
    pub fn display_percent(raw: i32) -> u8 {
        raw.clamp(0, 99) as u8
    }
""".trimIndent()

internal val boundaryStarterTest = """
    #[test]
    fn keeps_a_middle_value() {
        assert_eq!(display_percent(42), 42);
    }
""".trimIndent()

internal fun writeBoundaryWorkshopProject(output: OutputStream, tests: String) {
    require(tests.isNotBlank() && tests.length <= BOUNDARY_TEST_LIMIT)
    val entries = linkedMapOf(
        "Cargo.toml" to "[package]\nname = \"boundary_workshop\"\nversion = \"0.1.0\"\nedition = \"2024\"\n",
        "src/lib.rs" to "$boundaryBuggyExample\n",
        "tests/boundaries.rs" to "use boundary_workshop::display_percent;\n\n$tests\n",
        "README.md" to """
            # Testing Boundary Values

            The library contains one intentionally buggy function. Keep it unchanged while
            writing tests. A result below 0 must become 0, a result above 100 must
            become 100, and everything in between (including both endpoints) stays unchanged.

            Run `cargo test --offline` with an edition 2024 Rust toolchain. Confirm your test
            fails on the buggy library before fixing it. Then repair src/lib.rs and rerun the
            same test without changing its expected value.
        """.trimIndent() + "\n"
    )
    ZipOutputStream(output).use { zip ->
        entries.forEach { (path, content) ->
            zip.putNextEntry(ZipEntry(path).apply { time = 946684800000L })
            zip.write(content.encodeToByteArray())
            zip.closeEntry()
        }
    }
}
