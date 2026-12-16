package com.loadpredictor.presentation

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.loadpredictor.presentation.navigation.DestinationTransition
import com.loadpredictor.presentation.navigation.NavDestination
import org.junit.Rule
import org.junit.Test

private fun ComposeContentTestRule.switchTabAndStepTwoFrames() {
    var destination by mutableStateOf(NavDestination.HOME)
    setContent { DestinationTransition(destination) { Text(it.label) } }
    waitForIdle()

    mainClock.autoAdvance = false
    runOnUiThread { destination = NavDestination.HISTORY }
    repeat(3) { mainClock.advanceTimeByFrame() }
}

class DestinationTransitionTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun tabChange_fadesFromTheOldScreen() {
        composeRule.switchTabAndStepTwoFrames()

        composeRule.onAllNodesWithText(NavDestination.HOME.label).assertCountEquals(1)

        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onAllNodesWithText(NavDestination.HOME.label).assertCountEquals(0)
        composeRule.onAllNodesWithText(NavDestination.HISTORY.label).assertCountEquals(1)
    }
}

class DestinationTransitionReducedMotionTest {
    /** What the system "remove animations" setting gives Compose. */
    private object NoMotion : MotionDurationScale {
        override val scaleFactor = 0f
    }

    @get:Rule val composeRule = createComposeRule(NoMotion)

    @Test
    fun tabChange_isImmediateWhenAnimationsAreRemoved() {
        composeRule.switchTabAndStepTwoFrames()

        composeRule.onAllNodesWithText(NavDestination.HOME.label).assertCountEquals(0)
        composeRule.onAllNodesWithText(NavDestination.HISTORY.label).assertCountEquals(1)
    }
}
