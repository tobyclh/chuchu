package com.jossephus.chuchu.ui.terminal

import android.view.InputDevice
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HardwareEnterTest {
    private fun enter(
        action: Int = KeyEvent.ACTION_DOWN,
        keyCode: Int = KeyEvent.KEYCODE_ENTER,
        modifiers: Int = 0,
        flags: Int = 0,
    ): KeyEvent = KeyEvent(0, 0, action, keyCode, 0, modifiers, 1, 0, flags, InputDevice.SOURCE_KEYBOARD)

    @Test
    fun sendsOneTerminalEnterAfterImeCommitsOrFinishesText() {
        for (keyCode in listOf(KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER)) {
            val view = TerminalInputView(RuntimeEnvironment.getApplication())
            val connection = view.onCreateInputConnection(EditorInfo())
            val output = mutableListOf<String>()
            view.onTerminalText = { output.add(it) }
            view.onTerminalKey = { key, _, modifiers, action, _ ->
                assertEquals(GhosttyKey.enter, key)
                assertEquals(0, modifiers)
                output.add("enter/$action")
            }

            connection.setComposingText("test phrase", 1)
            if (keyCode == KeyEvent.KEYCODE_ENTER) {
                connection.commitText("test phrase", 1)
            } else {
                connection.finishComposingText()
            }
            assertTrue(view.dispatchKeyEventPreIme(enter(keyCode = keyCode)))
            assertTrue(view.dispatchKeyEventPreIme(enter(KeyEvent.ACTION_UP, keyCode)))
            assertEquals(
                listOf("test phrase", "enter/${GhosttyKeyAction.Press}", "enter/${GhosttyKeyAction.Release}"),
                output,
            )
        }
    }

    @Test
    fun leavesUnfinishedCompositionAndSoftOrModifiedEnterWithTheIme() {
        val view = TerminalInputView(RuntimeEnvironment.getApplication())
        val connection = view.onCreateInputConnection(EditorInfo())
        view.onTerminalKey = { _, _, _, _, _ -> error("Enter should reach the IME") }
        connection.setComposingText("候補", 1)
        assertFalse(view.dispatchKeyEventPreIme(enter()))
        connection.finishComposingText()
        assertFalse(view.dispatchKeyEventPreIme(enter(flags = KeyEvent.FLAG_SOFT_KEYBOARD)))
        assertFalse(view.dispatchKeyEventPreIme(enter(modifiers = KeyEvent.META_SHIFT_ON)))
    }
}
