package com.jossephus.chuchu.ui.terminal

import android.view.KeyEvent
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
class WordEraseTest {
    @Test
    fun eraseOneWordInBothInputModes() {
        for (disabled in listOf(false, true)) {
            val view = TerminalInputView(RuntimeEnvironment.getApplication())
            view.disableAutocorrect = disabled
            val connection = requireNotNull(view.onCreateInputConnection(EditorInfo()))
            val output = mutableListOf<String>()
            view.onTerminalText = { output.add(it) }
            view.onTerminalKey = { _, _, _, _, _ -> error("duplicate terminal key") }
            if (!disabled) {
                connection.commitText("first ", 1)
                connection.setComposingText("second third", 1)
                assertEquals("first second third", output.joinToString(""))
                output.clear()
            }
            val del = KeyEvent.KEYCODE_DEL
            val down = KeyEvent(0, 0, KeyEvent.ACTION_DOWN, del, 0, KeyEvent.META_CTRL_ON)
            val up = KeyEvent(KeyEvent.ACTION_UP, del)
            assertTrue(view.dispatchKeyEventPreIme(down))
            assertTrue(view.dispatchKeyEventPreIme(up))
            connection.finishComposingText()
            assertEquals(listOf("\u001b\u007f"), output)
            assertTrue(view.onKeyDown(del, down))
            assertTrue(view.onKeyUp(del, up))
            assertTrue(connection.sendKeyEvent(down))
            assertTrue(connection.sendKeyEvent(up))
            assertEquals(List(3) { "\u001b\u007f" }, output)
        }
    }
}
