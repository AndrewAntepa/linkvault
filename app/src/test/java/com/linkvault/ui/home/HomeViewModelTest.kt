package com.linkvault.ui.home

import com.linkvault.domain.model.LinkCollection
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType
import com.linkvault.domain.model.Tag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val kotlinTag = Tag(id = 1L, name = "kotlin")
    private val androidTag = Tag(id = 2L, name = "android")

    private val repoLink = LinkItem(
        id = 1L,
        url = "https://github.com/square/okhttp",
        title = "OkHttp",
        type = ResourceType.GITHUB_REPO,
        status = ReadingStatus.UNREAD,
        collectionId = 10L,
        tags = listOf(kotlinTag),
    )
    private val docsLink = LinkItem(
        id = 2L,
        url = "https://developer.android.com/guide",
        title = "Android Guide",
        type = ResourceType.DOCS,
        status = ReadingStatus.READING,
        isFavorite = true,
        notes = "Check gradle configuration",
        tags = listOf(androidTag),
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestFixture.start(backgroundScope: kotlinx.coroutines.CoroutineScope, testScheduler: kotlinx.coroutines.test.TestCoroutineScheduler) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
    }

    private inner class TestFixture {
        val linkRepository = FakeLinkRepository().apply {
            links.value = listOf(repoLink, docsLink)
        }
        val tagRepository = FakeTagRepository().apply {
            tags.value = listOf(kotlinTag, androidTag)
        }
        val collectionRepository = FakeCollectionRepository().apply {
            collections.value = listOf(LinkCollection(id = 10L, name = "Read Later"))
        }
        val updateChecker = FakeLinkUpdateChecker(
            com.linkvault.domain.tracker.UpdateCheckResult(checked = 1, updatesFound = 1),
        )
        val viewModel = HomeViewModel(linkRepository, tagRepository, collectionRepository, updateChecker)
    }

    @Test
    fun `exposes all links when no filters are active`() = runTest(dispatcher) {
        val fixture = TestFixture()
        fixture.start(backgroundScope, testScheduler)
        advanceUntilIdle()

        val state = fixture.viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf(1L, 2L), state.links.map { it.id })
        assertEquals(2, state.tags.size)
        assertEquals(listOf("Read Later"), state.collections.map { it.name })
    }

    @Test
    fun `query searches title url notes tags and domain`() = runTest(dispatcher) {
        val fixture = TestFixture()
        fixture.start(backgroundScope, testScheduler)
        advanceUntilIdle()

        fixture.viewModel.onQueryChange("gradle")
        advanceUntilIdle()
        assertEquals(listOf(2L), fixture.viewModel.uiState.value.links.map { it.id })

        fixture.viewModel.onQueryChange("square")
        advanceUntilIdle()
        assertEquals(listOf(1L), fixture.viewModel.uiState.value.links.map { it.id })

        fixture.viewModel.onQueryChange("")
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), fixture.viewModel.uiState.value.links.map { it.id })
    }

    @Test
    fun `toggles type status favorite tag and collection filters`() = runTest(dispatcher) {
        val fixture = TestFixture()
        fixture.start(backgroundScope, testScheduler)
        advanceUntilIdle()
        val viewModel = fixture.viewModel

        viewModel.onTypeToggle(ResourceType.GITHUB_REPO)
        advanceUntilIdle()
        assertEquals(listOf(1L), viewModel.uiState.value.links.map { it.id })

        viewModel.onTypeToggle(ResourceType.GITHUB_REPO)
        viewModel.onStatusToggle(ReadingStatus.READING)
        advanceUntilIdle()
        assertEquals(listOf(2L), viewModel.uiState.value.links.map { it.id })

        viewModel.onStatusToggle(ReadingStatus.READING)
        viewModel.onFavoriteFilterToggle()
        advanceUntilIdle()
        assertEquals(listOf(2L), viewModel.uiState.value.links.map { it.id })

        viewModel.onFavoriteFilterToggle()
        viewModel.onTagToggle(kotlinTag.id)
        advanceUntilIdle()
        assertEquals(listOf(1L), viewModel.uiState.value.links.map { it.id })

        viewModel.onTagToggle(kotlinTag.id)
        viewModel.onCollectionSelect(10L)
        advanceUntilIdle()
        assertEquals(listOf(1L), viewModel.uiState.value.links.map { it.id })

        viewModel.clearFilters()
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), viewModel.uiState.value.links.map { it.id })
        assertEquals(0, viewModel.uiState.value.filter.let { if (it.isActive) 1 else 0 })
    }

    @Test
    fun `toggleFavorite updates repository`() = runTest(dispatcher) {
        val fixture = TestFixture()
        fixture.start(backgroundScope, testScheduler)
        advanceUntilIdle()

        fixture.viewModel.toggleFavorite(repoLink)
        advanceUntilIdle()

        assertTrue(fixture.linkRepository.links.value.first { it.id == 1L }.isFavorite)
    }

    @Test
    fun `deleting selected collection resets collection filter`() = runTest(dispatcher) {
        val fixture = TestFixture()
        fixture.start(backgroundScope, testScheduler)
        advanceUntilIdle()
        val viewModel = fixture.viewModel

        viewModel.onCollectionSelect(10L)
        advanceUntilIdle()
        assertEquals(10L, viewModel.uiState.value.filter.collectionId)

        viewModel.deleteCollection(10L)
        advanceUntilIdle()

        assertEquals(null, viewModel.uiState.value.filter.collectionId)
        assertEquals(emptyList<LinkCollection>(), viewModel.uiState.value.collections)
        assertEquals(listOf(1L, 2L), viewModel.uiState.value.links.map { it.id })
    }

    @Test
    fun `manual update check stores result and toggles progress`() = runTest(dispatcher) {
        val fixture = TestFixture()
        fixture.start(backgroundScope, testScheduler)
        advanceUntilIdle()

        fixture.viewModel.checkForUpdates()
        advanceUntilIdle()

        val state = fixture.viewModel.uiState.value
        assertFalse(state.isCheckingUpdates)
        assertEquals(1, state.lastCheckResult?.updatesFound)
        assertEquals(1, state.lastCheckResult?.checked)
    }
}
