package app.ownloft.widget

import app.ownloft.data.prefs.ResumeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetLogicTest {
    private val resume = ResumeState(listOf(10, 20, 30), 2, 5_000, false, 0, null)

    @Test
    fun liveTrackWinsOverSavedState() {
        assertEquals(99L, WidgetLogic.currentSongId(99, resume))
        assertEquals(30L, WidgetLogic.currentSongId(null, resume))
        assertNull(WidgetLogic.currentSongId(null, ResumeState.EMPTY))
    }

    @Test
    fun steppingWrapsAroundAndRestartsTheTrack() {
        assertEquals(0, WidgetLogic.step(resume, 1).index)
        assertEquals(1, WidgetLogic.step(resume, -1).index)
        assertEquals(0L, WidgetLogic.step(resume, 1).positionMs)
        assertEquals(ResumeState.EMPTY, WidgetLogic.step(ResumeState.EMPTY, 1))
    }
}
