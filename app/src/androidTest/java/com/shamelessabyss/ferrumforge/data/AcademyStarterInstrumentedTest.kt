package com.shamelessabyss.ferrumforge.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AcademyStarterInstrumentedTest {
    @Test fun eachBundledStarterIsAnIndependentEditableProject() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val first = AcademyStarter.createStockroomCopy(context)
        val original = LocalProjectStore.readProjectText(context, first.folder, "src/inventory.rs")
        assertTrue(original.contains("checked_sub"))
        val edit = "$original\n// first copy only"
        LocalProjectStore.saveProjectText(context, first.folder, "src/inventory.rs", edit)

        val second = AcademyStarter.createStockroomCopy(context)
        assertNotEquals(first.folder, second.folder)
        assertTrue(LocalProjectStore.readMain(context, second).contains("mod inventory;"))
        assertEquals(edit, LocalProjectStore.readProjectText(context, first.folder, "src/inventory.rs"))
        assertEquals(original, LocalProjectStore.readProjectText(context, second.folder, "src/inventory.rs"))
    }

    @Test fun capstonesCarryTestsAndCanOpenAsIndependentCopies() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for ((id, crate) in listOf("rail-dispatch" to "rail_dispatch", "tide-alert" to "tide_alert", "forge-queue" to "forge_queue")) {
            val first = AcademyStarter.createCopy(context, id)
            val second = AcademyStarter.createCopy(context, id)
            assertNotEquals(first.folder, second.folder)
            assertTrue(LocalProjectStore.readMain(context, first).contains("use $crate::"))
            val scaffold = LocalProjectStore.readProjectText(context, first.folder, "src/lib.rs")
            assertTrue(scaffold.contains("todo!"))
            assertTrue(LocalProjectStore.readProjectText(context, first.folder, "tests/contract.rs")
                .contains("#[test]"))
            val reference = LocalProjectStore.readProjectText(context, first.folder, "reference/lib.rs")
            assertTrue(!reference.contains("todo!"))
            LocalProjectStore.saveProjectText(context, first.folder, "src/lib.rs", reference)
            assertEquals(reference, LocalProjectStore.readProjectText(context, first.folder, "src/lib.rs"))
            assertEquals(scaffold, LocalProjectStore.readProjectText(context, second.folder, "src/lib.rs"))
        }
    }
}
