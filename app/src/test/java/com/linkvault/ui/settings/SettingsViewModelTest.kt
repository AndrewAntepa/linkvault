package com.linkvault.ui.settings

import com.linkvault.domain.backup.BackupExport
import com.linkvault.domain.backup.BackupImportResult
import com.linkvault.testutil.FakeBackupFileStore
import com.linkvault.testutil.FakeBackupRepository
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
import org.junit.Assert.assertNull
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

    private fun createViewModel(
        settings: FakeSettingsRepository = FakeSettingsRepository(),
        backup: FakeBackupRepository = FakeBackupRepository(),
        files: FakeBackupFileStore = FakeBackupFileStore(),
    ) = SettingsViewModel(settings, backup, files)

    @Test
    fun `loads existing github token`() = runTest(dispatcher) {
        val viewModel = createViewModel(FakeSettingsRepository("ghp_existing"))
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("ghp_existing", state.token)
        assertFalse(state.saved)
    }

    @Test
    fun `save persists trimmed token and reports saved`() = runTest(dispatcher) {
        val repository = FakeSettingsRepository()
        val viewModel = createViewModel(repository)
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
        val viewModel = createViewModel()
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
        val viewModel = createViewModel(repository)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.notificationsEnabled)

        viewModel.onNotificationsEnabledChange(true)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.notificationsEnabled)
        assertTrue(repository.notificationsEnabledState.value)
    }

    @Test
    fun `export writes backup json and reports link count`() = runTest(dispatcher) {
        val backup = FakeBackupRepository(
            onExport = { BackupExport(linkCount = 3, json = """{"version":1}""") },
        )
        val files = FakeBackupFileStore()
        val viewModel = createViewModel(backup = backup, files = files)
        advanceUntilIdle()

        viewModel.exportBackup("content://backup/1")
        advanceUntilIdle()

        assertEquals("""{"version":1}""", files.files["content://backup/1"])
        assertEquals(BackupMessage.Exported(3), viewModel.uiState.value.backupMessage)
        assertFalse(viewModel.uiState.value.isBackupBusy)
    }

    @Test
    fun `export failure is reported`() = runTest(dispatcher) {
        val files = FakeBackupFileStore().apply { failWrite = true }
        val viewModel = createViewModel(files = files)
        advanceUntilIdle()

        viewModel.exportBackup("content://backup/1")
        advanceUntilIdle()

        assertEquals(BackupMessage.ExportFailed, viewModel.uiState.value.backupMessage)
        assertFalse(viewModel.uiState.value.isBackupBusy)
    }

    @Test
    fun `import reads json and reports imported counts`() = runTest(dispatcher) {
        val files = FakeBackupFileStore().apply { files["content://backup/2"] = """{"version":1}""" }
        val backup = FakeBackupRepository {
            BackupImportResult(links = 5, collections = 2, tags = 4)
        }
        val viewModel = createViewModel(backup = backup, files = files)
        advanceUntilIdle()

        viewModel.importBackup("content://backup/2")
        advanceUntilIdle()

        assertEquals("""{"version":1}""", backup.lastImportedJson)
        assertEquals(BackupMessage.Imported(links = 5, collections = 2, tags = 4), viewModel.uiState.value.backupMessage)
    }

    @Test
    fun `import failure is reported`() = runTest(dispatcher) {
        val files = FakeBackupFileStore().apply { files["content://backup/3"] = "not json" }
        val backup = FakeBackupRepository { throw IllegalArgumentException("Invalid backup file") }
        val viewModel = createViewModel(backup = backup, files = files)
        advanceUntilIdle()

        viewModel.importBackup("content://backup/3")
        advanceUntilIdle()

        assertEquals(BackupMessage.ImportFailed, viewModel.uiState.value.backupMessage)
        assertNull(viewModel.uiState.value.backupMessage as? BackupMessage.Imported)
    }
}
