package com.shamelessabyss.ferrumforge

import android.os.Debug
import android.os.Handler
import android.os.HandlerThread
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.FrameMetrics
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger

/** Diagnostic-only tests. No timing thresholds and no shipped runtime instrumentation. */
internal object QuicksilverProbe {
    const val TAG = "FerrumPerf"
    val enabled: Boolean
        get() = InstrumentationRegistry.getArguments().getString("ferrumPerfProbe") == "true"

    fun sample(operation: String, index: Int, nanos: Long, workload: Int) {
        Log.i(TAG, "sample,$operation,$index,$workload,$nanos")
    }

    fun artGcCount(): Long? = Debug.getRuntimeStat("art.gc.gc-count")?.toLongOrNull()

    fun observeIdleWindow(stage: String, index: Int) {
        // The instrumentation thread sleeps; do not emit any frames or wake a worker just to sample.
        val memBefore = Debug.MemoryInfo().also(Debug::getMemoryInfo)
        val gcBefore = artGcCount()
        val startWall = SystemClock.elapsedRealtime()
        val startCpu = Process.getElapsedCpuTime()
        Thread.sleep(10_000)
        val cpu = Process.getElapsedCpuTime() - startCpu
        val wall = SystemClock.elapsedRealtime() - startWall
        val gcAfter = artGcCount()
        val memAfter = Debug.MemoryInfo().also(Debug::getMemoryInfo)
        val gc = if (gcBefore != null && gcAfter != null) gcAfter - gcBefore else -1
        Log.i(TAG, "idle,$stage,$index,$wall,$cpu,${memBefore.totalPss},${memAfter.totalPss}," +
            "${memAfter.dalvikPss},${memAfter.nativePss},$gc")
    }

    fun forgeFrameExperiment(
        activity: MainActivity,
        pauseUntilIdle: () -> Unit,
        action: () -> Unit
    ) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val frames = ConcurrentLinkedQueue<Long>()
        val drops = AtomicInteger(0)
        val metricsThread = HandlerThread("quicksilver-frame-metrics")
        metricsThread.start()
        val listener = android.view.Window.OnFrameMetricsAvailableListener { _, metrics, dropped ->
            val total = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
            if (total >= 0) frames.add(total)
            drops.addAndGet(dropped)
        }
        val gcBefore = artGcCount()
        try {
            instrumentation.runOnMainSync {
                val refresh = activity.window.decorView.display?.refreshRate
                Log.i(TAG, "environment,forge_refresh_hz,$refresh")
                activity.window.addOnFrameMetricsAvailableListener(listener, Handler(metricsThread.looper))
            }
            try {
                action()
                pauseUntilIdle()
            } finally {
                instrumentation.runOnMainSync { activity.window.removeOnFrameMetricsAvailableListener(listener) }
            }
        } finally {
            metricsThread.quitSafely()
            metricsThread.join(5_000)
            check(!metricsThread.isAlive) { "Frame metric collector did not shut down" }
        }
        frames.forEachIndexed { i, nanos -> sample("forge_frame_total", i, nanos, 0) }
        Log.i(TAG, "environment,frame_listener_callbacks_dropped,${drops.get()}")
        val gcAfter = artGcCount()
        if (gcBefore != null && gcAfter != null) {
            Log.i(TAG, "environment,forge_gc_count_delta,${gcAfter - gcBefore}")
        }
        check(frames.isNotEmpty()) { "No frames collected for the Forge input experiment" }
    }
}
