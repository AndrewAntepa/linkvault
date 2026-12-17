package com.linkvault.ui.edit

import androidx.lifecycle.SavedStateHandle
import com.linkvault.domain.model.ReadingStatus
import com.linkvault.domain.model.ResourceType
import com.linkvault.ui.home.FakeCollectionRepository
import com.linkvault.ui.home.FakeLinkEnrichmentScheduler
import com.linkvault.ui.home.FakeLinkRepository
import com.linkvault.ui.home.FakeTagRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class AddEditLinkViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(
        links: FakeLinkRepository = FakeLinkRepository(),
        collections: FakeCollectionRepository = FakeCollectionRepository(),
        tags: FakeTagRepository = FakeTagRepository(),
        linkId: Long? = null,
        scheduler: FakeLinkEnrichmentScheduler = FakeLinkEnrichmentScheduler(),
    ): AddEditLinkViewModel {
        val handle = if (linkId == null) SavedStateHandle() else SavedStateHandle(mapOf("linkId" to linkId))
        return AddEditLinkViewModel(links, collections, tags, scheduler, handle)
    }

    @Test
    fun `url change auto-detects type and title`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.onUrlChange("github.com/square/okhttp")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(ResourceType.GITHUB_REPO, state.type)
        assertEquals("square/okhttp", state.title)
    }

    @Test
    fun `manual type choice is not overridden by url detection`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.onTypeSelect(ResourceType.TOOL)
        viewModel.onUrlChange("https://youtu.be/abc123")
        advanceUntilIdle()

        assertEquals(ResourceType.TOOL, viewModel.uiState.value.type)
    }

    @Test
    fun `save creates normalized link with tags and collection`() = runTest(dispatcher) {
        val links = FakeLinkRepository()
        val collections = FakeCollectionRepository()
        val tags = FakeTagRepository()
        val scheduler = FakeLinkEnrichmentScheduler()
        val viewModel = createViewModel(links, collections, tags, scheduler = scheduler)

        viewModel.onUrlChange("github.com/square/okhttp")
        viewModel.onTagInputChange("kotlin")
        viewModel.addTagFromInput()
        viewModel.onTagInputChange("http")
        viewModel.addTagFromInput()
        viewModel.onStatusSelect(ReadingStatus.READING)
        viewModel.onFavoriteChange(true)
        viewModel.onNotesChange("  Great HTTP client  ")

        val collectionId = collections.createCollection("Networking")
        advanceUntilIdle()
        viewModel.onCollectionSelect(collectionId)
        viewModel.save()
        advanceUntilIdle()

        val saved = links.links.value.single()
        assertEquals("https://github.com/square/okhttp", saved.url)
        assertEquals("square/okhttp", saved.title)
        assertEquals("github.com", saved.domain)
        assertEquals(ResourceType.GITHUB_REPO, saved.type)
        assertEquals(ReadingStatus.READING, saved.status)
        assertTrue(saved.isFavorite)
        assertEquals("Great HTTP client", saved.notes)
        assertEquals(collectionId, saved.collectionId)
        assertEquals(listOf("kotlin", "http"), saved.tags.map { it.name })
        assertTrue(viewModel.uiState.value.saved)
        assertEquals(listOf(saved.id), scheduler.scheduled)
    }

    @Test
    fun `save rejects invalid url`() = runTest(dispatcher) {
        val links = FakeLinkRepository()
        val viewModel = createViewModel(links)

        viewModel.onUrlChange("not a url")
        viewModel.save()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.urlError)
        assertFalse(viewModel.uiState.value.saved)
        assertTrue(links.links.value.isEmpty())
    }

    @Test
    fun `adding duplicate tag is ignored case-insensitively`() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.addTag("Kotlin")
        viewModel.addTag("kotlin")
        viewModel.addTag("  ")

        assertEquals(listOf("Kotlin"), viewModel.uiState.value.selectedTags)
    }

    @Test
    fun `shared text prefills a new link with extracted url`() = runTest(dispatcher) {
        val links = FakeLinkRepository()
        val handle = SavedStateHandle(
            mapOf(AddEditLinkViewModel.ARG_SHARED_TEXT to "Worth reading: https://youtu.be/abc123."),
        )
        val viewModel = AddEditLinkViewModel(links, FakeCollectionRepository(), FakeTagRepository(), FakeLinkEnrichmentScheduler(), handle)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("https://youtu.be/abc123", state.url)
        assertEquals("youtu.be/abc123", state.title)
        assertEquals(com.linkvault.domain.model.ResourceType.VIDEO, state.type)
    }

    @Test
    fun `existing link is loaded for editing and delete removes it`() = runTest(dispatcher) {
        val links = FakeLinkRepository()
        val id = links.saveLink(
            com.linkvault.domain.model.LinkItem(
                url = "https://example.com/article",
                title = "Example",
                type = ResourceType.ARTICLE,
                status = ReadingStatus.UNREAD,
                notes = "note",
                domain = "example.com",
            ),
        )
        val viewModel = createViewModel(links, linkId = id)
        advanceUntilIdle()

        val loaded = viewModel.uiState.value
        assertTrue(loaded.isEditing)
        assertEquals("https://example.com/article", loaded.url)
        assertEquals("Example", loaded.title)

        viewModel.delete()
        advanceUntilIdle()

        assertTrue(links.links.value.isEmpty())
        assertTrue(viewModel.uiState.value.saved)
    }
}
