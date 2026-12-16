package com.shamelessabyss.ferrumforge.data

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

internal const val OPTION_REPAIR_STARTER = "Some(readings[index])"
internal const val OPTION_REPAIR_MAX_CHARS = 8192

private val optionAcceptance = """
    use option_repair::reading_at;

    #[test]
    fn returns_in_range_values_including_zero_and_negative() {
        assert_eq!(reading_at(&[0, -7, 20], 0), Some(0));
        assert_eq!(reading_at(&[0, -7, 20], 1), Some(-7));
        assert_eq!(reading_at(&[0, -7, 20], 2), Some(20));
    }

    #[test]
    fn returns_none_at_or_past_the_end() {
        assert_eq!(reading_at(&[10, 20], 2), None);
        assert_eq!(reading_at(&[10, 20], 100), None);
    }

    #[test]
    fn handles_empty_input() {
        assert_eq!(reading_at(&[], 0), None);
    }
""".trimIndent()

internal fun writeOptionRepairProject(output: OutputStream, body: String) {
    require(body.isNotBlank() && body.length <= OPTION_REPAIR_MAX_CHARS)
    val files = linkedMapOf(
        "Cargo.toml" to "[package]\nname = \"option_repair\"\nversion = \"0.1.0\"\nedition = \"2024\"\n",
        "src/lib.rs" to "pub fn reading_at(readings: &[i32], index: usize) -> Option<i32> {\n" +
            body.lineSequence().joinToString("\n") { "    $it" } + "\n}\n",
        "tests/acceptance.rs" to "$optionAcceptance\n",
        "README.md" to "# Option Repair\n\nRun `cargo test --offline` in this directory using a Rust toolchain that supports edition 2024.\n"
    )
    ZipOutputStream(output).use { zip ->
        files.forEach { (path, text) ->
            zip.putNextEntry(ZipEntry(path).apply { time = 946684800000L })
            zip.write(text.encodeToByteArray())
            zip.closeEntry()
        }
    }
}
