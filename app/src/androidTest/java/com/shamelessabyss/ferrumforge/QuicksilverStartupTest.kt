package com.shamelessabyss.ferrumforge

import android.os.SystemClock
import android.system.Os
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class QuicksilverStartupTest {
    @Test
    fun observeDraftReplacementDuringUntouchedAcademyStartup() {
        assumeTrue(QuicksilverProbe.enabled)
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val folder = File(context.filesDir, "drafts")
        val existed = folder.exists()
        check(folder.isDirectory || folder.mkdirs())
        val draft = File(folder, "main.rs")
        val previous = if (draft.exists()) draft.readBytes() else null
        val seed = "fn main() { println!(\"Quicksilver draft\"); }\n"
        try {
            repeat(3) { index ->
                // Test-only synthetic draft. Never touch the user's published installation.
                draft.writeText(seed)
                val before = Os.stat(draft.path).st_ino
                ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                    assertEquals(Lifecycle.State.RESUMED, scenario.state)
                    val start = SystemClock.elapsedRealtime()
                    var replacement = false
                    while (SystemClock.elapsedRealtime() - start < 2_000) {
                        if (Os.stat(draft.path).st_ino != before) {
                            replacement = true
                            break
                        }
                        Thread.sleep(25)
                    }
                    val observedNanos = (SystemClock.elapsedRealtime() - start) * 1_000_000L
                    assertEquals(seed, draft.readText())
                    QuicksilverProbe.sample(
                        "startup_draft_inode_changed", index, observedNanos,
                        if (replacement) 1 else 0
                    )
                    check(!replacement) { "Untouched Academy startup rewrote the saved draft" }
                }
            }
        } finally {
            if (previous != null) draft.writeBytes(previous) else check(draft.delete() || !draft.exists())
            if (!existed) folder.delete()
        }
    }
}
