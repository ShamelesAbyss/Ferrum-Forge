package com.shamelessabyss.ferrumforge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReasoningLabTest {
    @Test fun authoredTracesHaveDistinctChoicesAndStableOutcomes() {
        assertEquals(4, reasoningTraces.map { it.title }.toSet().size)
        reasoningTraces.forEach { trace ->
            assertEquals(3, trace.frames.size)
            trace.frames.forEach { frame ->
                assertEquals(3, frame.choices.distinct().size)
                assertTrue(frame.answer in frame.choices.indices)
                assertTrue(listOf(frame.code, frame.bindings, frame.value, frame.explanation).none(String::isBlank))
            }
        }
        assertEquals("[1, 2, 3]", reasoningTraces[1].frames.last().value)
        assertEquals("Some(2), Some(4), None", reasoningTraces[2].frames.last().value)
        assertEquals("Ok(42)", reasoningTraces[3].frames.last().value)
    }
}
