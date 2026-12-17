package com.linkvault.ui.detail

import androidx.lifecycle.SavedStateHandle
import com.linkvault.domain.model.LinkCollection
import com.linkvault.domain.model.LinkItem
import com.linkvault.domain.model.LinkMetadata
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType
import com.linkvault.domain.parser.GitHubMetadataParser
import com.linkvault.domain.parser.HtmlMetadataParser
import com.linkvault.domain.usecase.EnrichLinkUseCase
import com.linkvault.ui.home.FakeCollectionRepository
import com.linkvault.ui.home.FakeLinkRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val htmlParser = object : HtmlMetadataParser {
        override suspend fun parse(url: String): LinkMetadata = LinkMetadata(
            title = "Fetched title",
            description = "Fetched description",
            domain = "example.com",
        )
    }

    private val gitHubParser = object : GitHubMetadataParser {
        override suspend fun parse(owner: String, repo: String): LinkMetadata =
            error("GitHub parser must not be called for regular articles")
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun savedLink(id: Long, collectionId: Long? = 10L) = LinkItem(
        id = id,
        url = "https://example.com/article",
        title = "Example article",
        type = ResourceType.ARTICLE,
        status = ReadingStatus.UNREAD,
        collectionId = collectionId,
        domain = "example.com",
    )

    private fun createViewModel(
        links: FakeLinkRepository,
        collections: FakeCollectionRepository,
        linkId: Long,
    ): DetailViewModel {
        val useCase = EnrichLinkUseCase(links, htmlParser, gitHubParser)
        return DetailViewModel(
            linkRepository = links,
            collectionRepository = collections,
            enrichLinkUseCase = useCase,
            savedStateHandle = SavedStateHandle(mapOf("linkId" to linkId)),
        )
    }

    private fun kotlinx.coroutines.CoroutineScope.collectUiState(
        viewModel: DetailViewModel,
        testScheduler: kotlinx.coroutines.test.TestCoroutineScheduler,
    ) {
        launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
    }

    @Test
    fun `emits link with collection name`() = runTest(dispatcher) {
        val links = FakeLinkRepository().apply { this.links.value = listOf(savedLink(1L)) }
        val collections = FakeCollectionRepository().apply {
            this.collections.value = listOf(LinkCollection(id = 10L, name = "Read Later"))
        }
        val viewModel = createViewModel(links, collections, 1L)
        backgroundScope.collectUiState(viewModel, testScheduler)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Example article", state.link?.title)
        assertEquals("Read Later", state.collectionName)
    }

    @Test
    fun `emits not found when link does not exist`() = runTest(dispatcher) {
        val viewModel = createViewModel(FakeLinkRepository(), FakeCollectionRepository(), 99L)
        backgroundScope.collectUiState(viewModel, testScheduler)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.link)
    }

    @Test
    fun `toggles favorite and updates status`() = runTest(dispatcher) {
        val links = FakeLinkRepository().apply { this.links.value = listOf(savedLink(1L)) }
        val viewModel = createViewModel(links, FakeCollectionRepository(), 1L)
        backgroundScope.collectUiState(viewModel, testScheduler)
        advanceUntilIdle()

        viewModel.toggleFavorite()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.link?.isFavorite == true)

        viewModel.setStatus(ReadingStatus.ARCHIVED)
        advanceUntilIdle()
        assertEquals(ReadingStatus.ARCHIVED, viewModel.uiState.value.link?.status)
    }

    @Test
    fun `markUpdatesSeen clears the update badge`() = runTest(dispatcher) {
        val links = FakeLinkRepository().apply {
            this.links.value = listOf(savedLink(1L).copy(hasUpdates = true))
        }
        val viewModel = createViewModel(links, FakeCollectionRepository(), 1L)
        backgroundScope.collectUiState(viewModel, testScheduler)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.link?.hasUpdates == true)

        viewModel.markUpdatesSeen()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.link?.hasUpdates == true)
    }

    @Test
    fun `refresh enriches link and resets refreshing flag`() = runTest(dispatcher) {
        val links = FakeLinkRepository().apply { this.links.value = listOf(savedLink(1L)) }
        val viewModel = createViewModel(links, FakeCollectionRepository(), 1L)
        backgroundScope.collectUiState(viewModel, testScheduler)
        advanceUntilIdle()

        viewModel.refresh()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isRefreshing)
        assertEquals("Fetched title", state.link?.title)
        assertEquals("Fetched description", state.link?.description)
    }
}
