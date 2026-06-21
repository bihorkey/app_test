package com.example.basictestapplication

import io.mockk.MockKAnnotations
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.impl.annotations.MockK
import io.mockk.just
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    @MockK
    private lateinit var cache: LocalCacheSampleImpl

    @MockK
    private lateinit var glanceDataProvider: com.example.basictestapplication.glance.GlanceDataProvider

    private lateinit var viewModel: MainViewModel

    @Before
    fun setup() {
        MockKAnnotations.init(this, relaxUnitFun = true)

        // Default stubbing for cache: return empty flow and empty cache
        val emptyFlow = MutableStateFlow<List<TodoList?>>(emptyList())
        every { cache.cache } returns emptyFlow.asStateFlow()
        coEvery { cache.getTodosFlow() } returns emptyFlow.asStateFlow()
        every { cache.getTodos() } returns emptyList()
        coEvery { glanceDataProvider.saveText(any()) } just runs

        viewModel = MainViewModel(cache, glanceDataProvider)
    }

    // ==================== Unit Tests with MockK ====================

    @Test
    fun testViewModelInitializesWithCorrectDependencies() {
        assertNotNull(viewModel)
    }

    @Test
    fun testGetData2DelegatesToCache() {
        // given
        val expectedTodos: List<TodoList?> = listOf(TodoList("test1"), TodoList("test2"))
        every { cache.getTodos() } returns expectedTodos

        // when
        val result = viewModel.getData2()

        // then
        assertEquals(expectedTodos, result)
        verify(exactly = 1) { cache.getTodos() }
    }

    @Test
    fun testSetDataToCacheSavesToBothCacheAndGlance() = runTest {
        // given
        val capturedTodos = slot<List<TodoList>>()
        every { cache.setTodos(capture(capturedTodos)) } just runs

        // when
        viewModel.setDataToCache()

        // then
        coVerify(exactly = 1) { cache.setTodos(any()) }
        coVerify(exactly = 1) { glanceDataProvider.saveText(any()) }

        // Verify the captured value
        assertNotNull(capturedTodos.captured)
        assertEquals(1, capturedTodos.captured.size)
        val data = capturedTodos.captured.first()?.data
        assertNotNull(data)
        assertTrue(data!!.isNotEmpty())
    }

    @Test
    fun testSetDataToCacheUsesRandomInt() = runTest {
        // given
        val savedTexts = mutableListOf<String>()
        coEvery { glanceDataProvider.saveText(capture(savedTexts)) } just runs

        // when - call multiple times
        viewModel.setDataToCache()
        viewModel.setDataToCache()
        viewModel.setDataToCache()

        // then
        assertEquals(3, savedTexts.size)
        for (text in savedTexts) {
            assertTrue("Saved text should not be empty: '$text'", text.isNotEmpty())
            val parsed = text.toIntOrNull()
            assertNotNull("Should be a valid integer string: $text", parsed)
        }
    }

    @Test
    fun testDataPropertyReturnsCacheFlowDirectly() {
        // given
        val testTodos: List<TodoList?> = listOf(TodoList("direct"))
        val testFlow = MutableStateFlow(testTodos)
        every { cache.cache } returns testFlow.asStateFlow()

        // when - recreate viewModel with new cache
        val vm = MainViewModel(cache, glanceDataProvider)

        // then
        assertEquals(testTodos, vm.data.value)
    }

    // ==================== Interaction Verification Tests ====================

    @Test
    fun testSetDataToCacheCallsSetTodosOnCacheOnce() = runTest {
        // when
        viewModel.setDataToCache()

        // then
        coVerify(exactly = 1) { cache.setTodos(any()) }
    }

    @Test
    fun testSetDataToCacheCallsSaveTextOnGlanceProviderOnce() = runTest {
        // when
        viewModel.setDataToCache()

        // then
        coVerify(exactly = 1) { glanceDataProvider.saveText(any()) }
    }

    @Test
    fun testSetDataToCacheCallsCacheBeforeGlanceProvider() = runTest {
        // when
        viewModel.setDataToCache()

        // then - verify ordering
        coVerifyOrder {
            cache.setTodos(any())
            glanceDataProvider.saveText(any())
        }
    }

    // ==================== Edge Cases ====================

    @Test
    fun testGetData2ReturnsEmptyListWhenCacheIsEmpty() {
        // given
        every { cache.getTodos() } returns emptyList()

        // when
        val result = viewModel.getData2()

        // then
        assertEquals(0, result.size)
    }

    @Test
    fun testGetData2ReturnsNullItems() {
        // given - cache may contain null items
        val todosWithNull: List<TodoList?> = listOf(TodoList("valid"), null, TodoList("another"))
        every { cache.getTodos() } returns todosWithNull

        // when
        val result = viewModel.getData2()

        // then
        assertEquals(3, result.size)
        assertEquals("valid", result[0]?.data)
        assertEquals(null, result[1])
        assertEquals("another", result[2]?.data)
    }
}
