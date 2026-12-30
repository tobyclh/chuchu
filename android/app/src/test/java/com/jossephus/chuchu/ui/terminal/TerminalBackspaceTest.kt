package com.jossephus.chuchu.ui.terminal

import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TerminalBackspaceTest {
    @Test fun softwareBackspaceReachesTheTerminalWithAndWithoutMirroredText() {
        val view = TerminalInputView(RuntimeEnvironment.getApplication())
        val connection = view.onCreateInputConnection(EditorInfo())
        val output = mutableListOf<String>()
        view.onTerminalText = { output.add(it) }
        connection.commitText("ab", 1)
        repeat(3) { assertTrue(connection.deleteSurroundingTextInCodePoints(1, 0)) }
        connection.commitText("c", 1)
        assertEquals(listOf("ab", "\u007f", "\u007f", "\u007f", "c"), output)
    }

    @Test fun deletingOneSupplementaryCodePointAfterDictationSendsOneBackspace() {
        val view = TerminalInputView(RuntimeEnvironment.getApplication())
        val connection = view.onCreateInputConnection(EditorInfo())
        val output = mutableListOf<String>()
        view.onTerminalText = { output.add(it) }
        connection.setComposingText("a😀", 1)
        connection.finishComposingText()
        assertTrue(connection.deleteSurroundingTextInCodePoints(1, 0))
        assertTrue(connection.deleteSurroundingText(1, 0))
        assertEquals(listOf("a😀", "\u007f", "\u007f"), output)
    }
}
