package com.shamelessabyss.ferrumforge.data

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.shamelessabyss.ferrumforge.ui.editor.rustCompletions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RustCompletionTest {
    @Test fun replacesOnlyCurrentPrefix() {
        val input = TextFieldValue("  prin\n}", TextRange(6))
        val after = rustCompletions(input).single().apply(input)
        assertEquals("  println!\n}", after.text)
        assertEquals(TextRange(10), after.selection)
    }

    @Test fun doesNotOfferSuggestionsInCommentsLiteralsRawNamesOrSelections() {
        listOf("// prin", "r#prin", "\"prin", "r#\"prin", "name.prin", "/* prin").forEach {
            assertTrue(it, rustCompletions(TextFieldValue(it, TextRange(it.length))).isEmpty())
        }
        assertTrue(rustCompletions(TextFieldValue("prin", TextRange(1, 4))).isEmpty())
        assertTrue(rustCompletions(TextFieldValue("prin", TextRange(4), TextRange(0, 4))).isEmpty())
    }
}
