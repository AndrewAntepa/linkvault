package com.linkvault.ui.settings

import com.linkvault.testutil.FakeSettingsRepository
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
class SettingsViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads existing github token`() = runTest(dispatcher) {
        val repository = FakeSettingsRepository("ghp_existing")
        val viewModel = SettingsViewModel(repository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("ghp_existing", state.token)
        assertFalse(state.saved)
    }

    @Test
    fun `save persists trimmed token and reports saved`() = runTest(dispatcher) {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(repository)
        advanceUntilIdle()

        viewModel.onTokenChange("  ghp_new  ")
        viewModel.save()
        advanceUntilIdle()

        assertEquals("ghp_new", repository.token.value)
        assertTrue(viewModel.uiState.value.saved)
        assertEquals("ghp_new", viewModel.uiState.value.token)
    }

    @Test
    fun `editing token clears saved flag`() = runTest(dispatcher) {
        val viewModel = SettingsViewModel(FakeSettingsRepository())
        advanceUntilIdle()

        viewModel.save()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.saved)

        viewModel.onTokenChange("ghp_changed")
        assertFalse(viewModel.uiState.value.saved)
    }

    @Test
    fun `loads and persists notifications preference`() = runTest(dispatcher) {
        val repository = FakeSettingsRepository(initialNotificationsEnabled = false)
        val viewModel = SettingsViewModel(repository)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.notificationsEnabled)

        viewModel.onNotificationsEnabledChange(true)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notificationsEnabled)
        assertTrue(repository.notificationsEnabledState.value)
    }
}
