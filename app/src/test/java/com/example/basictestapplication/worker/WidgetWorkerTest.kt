package com.example.basictestapplication.worker

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.basictestapplication.glance.GlanceDataProvider
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.spyk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetWorkerTest {

    @MockK
    private lateinit var context: Context

    @MockK
    private lateinit var workerParams: WorkerParameters

    @MockK
    private lateinit var glanceDataProvider: GlanceDataProvider

    private lateinit var worker: WidgetWorker

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxUnitFun = true)

        // Mock WorkerParameters
        every { workerParams.inputData } returns workDataOf()
        // CoroutineWorker constructor accesses taskExecutor (returns TaskExecutor, not Unit)
        every { workerParams.taskExecutor } returns mockk(relaxed = true)

        // Mock GlanceDataProvider
        coEvery { glanceDataProvider.saveText(any()) } just runs

        // Use spy to stub the Android-dependent updateWidget call
        worker = spyk(WidgetWorker(context, workerParams, glanceDataProvider))
        coEvery { worker.updateWidget(any()) } just runs
    }

    // ==================== Unit Tests ====================

    @Test
    fun testDoWorkReturnsSuccess() = runTest {
        // when
        val result = worker.doWork()

        // then
        assertEquals(androidx.work.ListenableWorker.Result.success(), result)
    }

    @Test
    fun testDoWorkCallsSaveText() = runTest {
        // given
        val savedTextSlot = slot<String>()
        coEvery { glanceDataProvider.saveText(capture(savedTextSlot)) } just runs

        // when
        worker.doWork()

        // then
        coVerify(exactly = 1) { glanceDataProvider.saveText(any()) }
        assertNotNull(savedTextSlot.captured)
        assertTrue(savedTextSlot.captured.isNotEmpty())
    }

    @Test
    fun testDoWorkSavesRandomIntAsString() = runTest {
        // given
        val savedTexts = mutableListOf<String>()
        coEvery { glanceDataProvider.saveText(capture(savedTexts)) } just runs

        // when
        worker.doWork()
        worker.doWork()
        worker.doWork()

        // then
        assertEquals(3, savedTexts.size)
        for (text in savedTexts) {
            assertTrue("Text should not be empty", text.isNotEmpty())
            val parsed = text.toIntOrNull()
            assertNotNull("Expected integer string but got: $text", parsed)
        }
    }

    @Test
    fun testWorkerHasCorrectDependencies() {
        assertNotNull(worker)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetWorkerAdapterTest {

    @MockK
    private lateinit var workManager: androidx.work.WorkManager

    private lateinit var adapter: WidgetWorkerAdapter

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxed = true)
        adapter = WidgetWorkerAdapter(workManager)
    }

    // ==================== Unit Tests ====================

    @Test
    fun testStartWidgetAppWorkerEnqueuesUniquePeriodicWork() {
        // when
        adapter.startWidgetAppWorker()

        // then - verify enqueueUniquePeriodicWork was called with correct name and policy
        verify(exactly = 1) {
            workManager.enqueueUniquePeriodicWork(
                "start-widget-updater-work",
                ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                any()
            )
        }
    }

    @Test
    fun testStartWidgetAppWorkerCanBeCalledMultipleTimes() {
        // when
        adapter.startWidgetAppWorker()
        adapter.startWidgetAppWorker()
        adapter.startWidgetAppWorker()

        // then
        verify(exactly = 3) {
            workManager.enqueueUniquePeriodicWork(
                "start-widget-updater-work",
                any(),
                any()
            )
        }
    }

    @Test
    fun testAdapterIsProperlyConstructed() {
        assertNotNull(adapter)
    }
}
