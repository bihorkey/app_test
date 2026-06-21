package com.example.basictestapplication

import app.cash.turbine.test
import com.example.basictestapplication.glance.GlanceDataProvider
import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.impl.annotations.MockK
import io.mockk.just
import io.mockk.runs
import io.mockk.slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Integration test that verifies MainViewModel works with a REAL LocalCacheSampleImpl.
 * Only GlanceDataProvider is mocked since it requires Android Context.
 *
 * This tests the actual integration between ViewModel → Cache data flow.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CacheViewModelIntegrationTest {

    @MockK
    private lateinit var glanceDataProvider: GlanceDataProvider

    private lateinit var realCache: LocalCacheSampleImpl
    private lateinit var viewModel: MainViewModel

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxUnitFun = true)
        coEvery { glanceDataProvider.saveText(any()) } just runs

        // Use REAL LocalCacheSampleImpl — no mocking!
        realCache = LocalCacheSampleImpl()
        viewModel = MainViewModel(realCache, glanceDataProvider)
    }

    // ==================== Integration Tests ====================

    @Test
    fun testViewModelAndRealCacheWorkTogether() = runTest {
        // given - fresh state

        // when
        val initialData = viewModel.getData2()

        // then
        assertEquals(0, initialData.size)
    }

    @Test
    fun testSetDataToCacheUpdatesRealCacheAndCanBeRetrieved() = runTest {
        // when
        viewModel.setDataToCache()

        // then
        val cachedData = viewModel.getData2()
        assertEquals(1, cachedData.size)
        assertNotNull(cachedData.first())
        assertNotNull(cachedData.first()?.data)
        assertTrue(cachedData.first()!!.data!!.isNotEmpty())
    }

    @Test
    fun testMultipleSetDataToCacheUpdatesRealCache() = runTest {
        // when
        viewModel.setDataToCache()
        viewModel.setDataToCache()
        viewModel.setDataToCache()

        // then - each call overwrites, cache still has 1 item
        val cachedData = viewModel.getData2()
        assertEquals(1, cachedData.size)
    }

    @Test
    fun testCacheAndViewModelDataFlowAreConnected() = runTest {
        // when - directly modify real cache
        realCache.setTodos(listOf(TodoList("direct-cache-update")))

        // then - viewModel reflects the change
        val data = viewModel.getData2()
        assertEquals(1, data.size)
        assertEquals("direct-cache-update", data.first()?.data)
    }

    @Test
    fun testViewModelDataPropertyReflectsRealCacheState() {
        // when
        realCache.setTodos(listOf(TodoList("flow-update")))

        // then
        val vmData: StateFlow<List<TodoList?>> = viewModel.data
        assertEquals(listOf(TodoList("flow-update")), vmData.value)
    }

    @Test
    fun testFlowEmissionsReflectUpdatesDoneByViewModel() = runTest {
        // when
        viewModel.getData().test {
            // Initial emission (empty)
            val initial = awaitItem()
            assertEquals(0, initial.size)

            // Update via ViewModel
            viewModel.setDataToCache()

            // Should receive updated value
            val updated = awaitItem()
            assertEquals(1, updated.size)
            assertNotNull(updated.first()?.data)
        }
    }

    @Test
    fun testEndToEndDataFlow() = runTest {
        // 1. Start empty
        assertEquals(0, viewModel.getData2().size)

        // 2. Set data via ViewModel
        viewModel.setDataToCache()
        assertEquals(1, viewModel.getData2().size)

        // 3. Directly clear cache
        realCache.setTodos(emptyList())
        assertEquals(0, viewModel.getData2().size)

        // 4. Set again
        viewModel.setDataToCache()
        assertEquals(1, viewModel.getData2().size)
    }

    @Test
    fun testGlanceDataProviderIsNotifiedOnSetData() = runTest {
        // given
        val savedTextSlot = slot<String>()
        coEvery { glanceDataProvider.saveText(capture(savedTextSlot)) } just runs

        // when
        viewModel.setDataToCache()

        // then
        coVerify(exactly = 1) { glanceDataProvider.saveText(any()) }
        assertTrue(savedTextSlot.captured.isNotEmpty())
        assertNotNull(savedTextSlot.captured.toIntOrNull())
    }
}
