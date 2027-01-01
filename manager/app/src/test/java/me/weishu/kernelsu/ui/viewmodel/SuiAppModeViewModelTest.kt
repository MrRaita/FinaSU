package me.weishu.kernelsu.ui.viewmodel

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import me.weishu.kernelsu.data.model.SuiApp
import me.weishu.kernelsu.data.model.SuiMode
import me.weishu.kernelsu.data.repository.SettingsRepository
import me.weishu.kernelsu.data.repository.SettingsRepositoryImpl
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SuiAppModeViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repo = FakeRepository()
    private val model by lazy { SuiAppModeViewModel(UID, repo) }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun modeStaysUnknownWhileSuiDoesNotAnswer() = runTest(dispatcher) {
        repo.mode = Result.failure(IllegalStateException("sui_bridge_unavailable"))
        model.load()
        advanceUntilIdle()
        assertNull(model.uiState.value.mode)

        model.setMode(SuiMode.ROOT)
        advanceUntilIdle()
        assertTrue(repo.writes.isEmpty())
    }

    @Test fun modeIsForgottenWhenSuiStopsAnswering() = runTest(dispatcher) {
        model.load()
        advanceUntilIdle()
        assertEquals(SuiMode.SHELL, model.uiState.value.mode)

        repo.mode = Result.failure(IllegalStateException("sui_bridge_unavailable"))
        model.load()
        advanceUntilIdle()
        assertNull(model.uiState.value.mode)
    }

    @Test fun acceptedChangeIsShownAndRepeatedChoiceIsNotWritten() = runTest(dispatcher) {
        model.load()
        advanceUntilIdle()
        model.setMode(SuiMode.DENY)
        advanceUntilIdle()
        model.setMode(SuiMode.DENY)
        advanceUntilIdle()

        assertEquals(SuiMode.DENY, model.uiState.value.mode)
        assertFalse(model.uiState.value.busy)
        assertEquals(listOf(UID to SuiApp.MODE_DENY), repo.writes)
    }

    @Test fun rejectedChangeKeepsTheStoredMode() = runTest(dispatcher) {
        model.load()
        advanceUntilIdle()
        repo.writeResult = Result.failure(IllegalStateException("rejected"))
        model.setMode(SuiMode.ROOT)
        advanceUntilIdle()

        assertEquals(SuiMode.SHELL, model.uiState.value.mode)
        assertTrue(model.uiState.value.writeFailed)
        model.consumeWriteFailure()
        assertFalse(model.uiState.value.writeFailed)
    }

    @Test fun earlierReadDoesNotReplaceANewChoice() = runTest(dispatcher) {
        model.load()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        repo.readGate = gate
        model.load()
        dispatcher.scheduler.runCurrent()
        model.setMode(SuiMode.ROOT)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(SuiMode.ROOT, model.uiState.value.mode)
    }

    private class FakeRepository : SettingsRepository by SettingsRepositoryImpl() {
        var mode: Result<Int> = Result.success(SuiApp.MODE_SHELL)
        var writeResult: Result<Unit> = Result.success(Unit)
        var readGate: CompletableDeferred<Unit>? = null
        val writes = mutableListOf<Pair<Int, Int>>()

        override suspend fun suiAppMode(uid: Int): Result<Int> {
            val read = mode
            readGate?.await()
            return read
        }

        override suspend fun setSuiAppMode(uid: Int, mode: Int): Result<Unit> {
            writes += uid to mode
            return writeResult
        }
    }

    private companion object {
        const val UID = 10001
    }
}
