package com.shamelessabyss.ferrumforge

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shamelessabyss.ferrumforge.execution.WamrExecutor
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WamrExecutionInstrumentedTest {
    private val wasmHeader = byteArrayOf(0, 0x61, 0x73, 0x6d, 1, 0, 0, 0)

    private fun fixture(name: String): ByteArray =
        InstrumentationRegistry.getInstrumentation().context.assets
            .open("$name.wasm")
            .use { it.readBytes() }

    @Test
    fun executesRustWasiAndCapturesStdoutStderrAndZeroExitStatus() = runBlocking<Unit> {
        val input = fixture("smoke")
        val original = input.copyOf()
        val result = WamrExecutor.execute(input)
        assertArrayEquals("WAMR must not change the caller’s bytes", original, input)

        assertEquals("ferrum-forge-wasi-ok\n", result.stdout)
        assertEquals("wasi-stderr-ok\n", result.stderr)
        assertEquals(0, result.exitCode)
        assertNull(result.error)
        assertFalse(result.outputTruncated)
        if (QuicksilverProbe.enabled) {
            val smoke = fixture("smoke")
            val failed = fixture("nonzero")
            for ((name, wasm, expected) in listOf(Triple("smoke", smoke, 0), Triple("nonzero", failed, 7))) {
                repeat(5) { assertEquals(expected, WamrExecutor.execute(wasm).exitCode) }
                repeat(30) { index ->
                    val start = System.nanoTime()
                    val report = WamrExecutor.execute(wasm)
                    val elapsed = System.nanoTime() - start
                    assertEquals(expected, report.exitCode)
                    assertNull(report.error)
                    if (expected == 0) assertEquals("ferrum-forge-wasi-ok\n", report.stdout)
                    QuicksilverProbe.sample("wasi_execute_$name", index, elapsed, wasm.size)
                }
            }
        }
    }

    @Test
    fun preservesNonzeroWasiExitStatus() = runBlocking<Unit> {
        val result = WamrExecutor.execute(fixture("nonzero"))

        assertEquals(7, result.exitCode)
        assertNull(result.error)
    }

    @Test
    fun guestCannotReadHostFilesystemWithoutPreopens() = runBlocking<Unit> {
        val result = WamrExecutor.execute(fixture("filesystem_denied"))

        assertEquals(0, result.exitCode)
        assertEquals("filesystem-denied\n", result.stdout)
        assertTrue(result.stderr.isEmpty())
    }

    @Test
    fun rejectsMalformedWasmWithAnHonestError() = runBlocking<Unit> {
        val result = WamrExecutor.execute(byteArrayOf(0x01, 0x02, 0x03))

        assertNull(result.exitCode)
        assertNotNull(result.error)
    }

    @Test
    fun rejectsUnboundedWasmStartSectionBeforeInstantiation() = runBlocking<Unit> {
        val startSection = wasmHeader + byteArrayOf(8, 1, 0)
        val result = WamrExecutor.execute(startSection)

        assertNull(result.exitCode)
        assertTrue(result.error.orEmpty().contains("start sections"))
    }

    @Test
    fun rejectsDeclaredInitialMemoryAboveTheRequestedCeiling() = runBlocking<Unit> {
        // One memory with a 65-page minimum; reject it before WAMR allocates.
        val oversizedMemory = wasmHeader + byteArrayOf(5, 3, 1, 0, 65)
        val result = WamrExecutor.execute(oversizedMemory, maxMemoryPages = 64)

        assertNull(result.exitCode)
        assertTrue(result.error.orEmpty().contains("initial memory"))
    }

    @Test
    fun rejectsUnboundedTableWhoseGrowthCouldExceedLimit() = runBlocking<Unit> {
        val unboundedTable = wasmHeader + byteArrayOf(4, 6, 1, 0x70, 0, 0x81.toByte(), 0x80.toByte(), 2)
        val result = WamrExecutor.execute(unboundedTable)

        assertNull(result.exitCode)
        assertTrue(result.error.orEmpty().contains("table declarations"))
    }

    @Test
    fun rejectsImportedTableBeforeInstantiation() = runBlocking<Unit> {
        val importedTable = wasmHeader + byteArrayOf(
            2, 9, 1, 1, 'm'.code.toByte(), 1, 't'.code.toByte(), 1, 0x70, 0, 0
        )
        val result = WamrExecutor.execute(importedTable)

        assertNull(result.exitCode)
        assertTrue(result.error.orEmpty().contains("imports"))
    }

    @Test
    fun rejectsDuplicateAndOutOfOrderSections() = runBlocking<Unit> {
        val duplicate = wasmHeader + byteArrayOf(4, 1, 0, 4, 1, 0)
        val outOfOrder = wasmHeader + byteArrayOf(5, 3, 1, 0, 0, 4, 1, 0)

        for (module in listOf(duplicate, outOfOrder)) {
            val result = WamrExecutor.execute(module)
            assertNull(result.exitCode)
            assertTrue(result.error.orEmpty().contains("duplicated or out of order"))
        }
    }

    @Test
    fun rejectsUnknownWasmSectionIds() = runBlocking<Unit> {
        val unsupported = wasmHeader + byteArrayOf(13, 0)
        val result = WamrExecutor.execute(unsupported)

        assertNull(result.exitCode)
        assertTrue(result.error.orEmpty().contains("section ID is unsupported"))
    }

    @Test
    fun rejectsTinyModuleWithAttackerControlledFunctionCount() = runBlocking<Unit> {
        // A function-section vector count that would otherwise prompt multi-gigabyte loader allocation.
        val oversizedFunctionVector = wasmHeader + byteArrayOf(
            3, 5, 0xff.toByte(), 0xff.toByte(), 0xff.toByte(), 0xff.toByte(), 0x01
        )
        val result = WamrExecutor.execute(oversizedFunctionVector)

        assertNull(result.exitCode)
        assertTrue(result.error.orEmpty().contains("function count"))
    }

    @Test
    fun rejectsBlockingWasiPollImportBeforeExecution() = runBlocking<Unit> {
        val moduleName = "wasi_snapshot_preview1".encodeToByteArray()
        val fieldName = "poll_oneoff".encodeToByteArray()
        val importPayload = byteArrayOf(1, moduleName.size.toByte()) + moduleName +
            byteArrayOf(fieldName.size.toByte()) + fieldName + byteArrayOf(0, 0)
        val blockingPollImport = wasmHeader + byteArrayOf(2, importPayload.size.toByte()) + importPayload
        val result = WamrExecutor.execute(blockingPollImport)

        assertNull(result.exitCode)
        assertTrue(result.error.orEmpty().contains("poll_oneoff"))
    }

    @Test
    fun capsOutputAndReportsTruncation() = runBlocking<Unit> {
        val result = WamrExecutor.execute(fixture("output"), maxOutputBytes = 1024)

        assertTrue(result.outputTruncated)
        assertTrue(result.stdout.length <= 512)
        assertEquals(0, result.exitCode)
    }

    @Test
    fun enforcesTheGuestMemoryCeiling() = runBlocking<Unit> {
        val result = WamrExecutor.execute(fixture("memory"), maxMemoryPages = 64)

        assertTrue(result.error != null || result.exitCode != 0)
    }

    @Test
    fun watchdogStopsAnInfiniteRustProgram() = runBlocking<Unit> {
        val result = WamrExecutor.execute(fixture("busy"), timeoutMs = 1_000)

        assertTrue(result.timedOut)
        assertNull(result.exitCode)
        assertNotNull(result.error)
    }

    @Test
    fun coroutineCancellationStopsAnInfiniteRustProgram() = runBlocking<Unit> {
        val run = launch { WamrExecutor.execute(fixture("busy"), timeoutMs = 120_000) }
        delay(500)
        run.cancelAndJoin()
        assertFalse(run.isActive)

        val recovered = WamrExecutor.execute(fixture("smoke"), timeoutMs = 10_000)
        assertEquals(0, recovered.exitCode)
        assertEquals("ferrum-forge-wasi-ok\n", recovered.stdout)
    }

    @Test
    fun cancellingAQueuedRunDoesNotCancelTheActiveRun() = runBlocking<Unit> {
        val active = async { WamrExecutor.execute(fixture("busy"), timeoutMs = 3_000) }
        delay(300)
        val queued = launch { WamrExecutor.execute(fixture("smoke")) }
        delay(100)
        queued.cancelAndJoin()

        val firstResult = active.await()
        assertTrue(firstResult.timedOut)
        assertFalse(firstResult.cancelled)
    }
}
