package app.brainstorm.ui.board

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

class KeyboardHidesTest {
    private val window = 500.milliseconds

    private suspend fun TestScope.timesOfHides(visibility: Flow<Boolean>): List<Long> {
        val at = mutableListOf<Long>()
        visibility.keyboardHides(window) { Unit }.collect { at += currentTime }
        return at
    }

    @Test
    fun `a hide with no show after it counts once the window has passed`() =
        runTest {
            val hides =
                timesOfHides(
                    flow {
                        emit(true)
                        emit(false)
                    },
                )

            assertEquals(listOf(500L), hides)
        }

    @Test
    fun `a keyboard that was never shown is never hidden`() =
        runTest {
            assertEquals(emptyList<Long>(), timesOfHides(flow { emit(false) }))
        }

    @Test
    fun `a rotation's blink is not a hide`() =
        runTest {
            val hides =
                timesOfHides(
                    flow {
                        emit(true)
                        emit(false)
                        delay(243)
                        emit(true)
                    },
                )

            assertEquals(emptyList<Long>(), hides)
        }

    @Test
    fun `the keyboard a tap brings back inside the window cancels the hide of Back before it`() =
        runTest {
            val hides =
                timesOfHides(
                    flow {
                        emit(true)
                        emit(false)
                        delay(300)
                        emit(true)
                        delay(2_000)
                        emit(false)
                    },
                )

            assertEquals(listOf(2_800L), hides)
        }

    @Test
    fun `a hide carries what was marked when the keyboard went, not when the window passed`() =
        runTest {
            var edited = "before"
            val marks = mutableListOf<String>()

            flow {
                emit(true)
                emit(false)
                delay(450)
                edited = "after"
            }.keyboardHides(window) { edited }.collect { marks += it }

            assertEquals(listOf("before"), marks)
        }
}
