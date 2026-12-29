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
class ClipboardPasteShortcutTest {
    private val pasteKey = KeyEvent.KEYCODE_V

    private fun keyDown(modifiers: Int = KeyEvent.META_CTRL_ON, repeat: Int = 0): KeyEvent =
        KeyEvent(0, 0, KeyEvent.ACTION_DOWN, pasteKey, repeat, modifiers)

    @Test
    fun pastesOnceThroughEachKeyboardRouteInBothInputModes() {
        for (disableAutocorrect in listOf(false, true)) {
            val view = TerminalInputView(RuntimeEnvironment.getApplication())
            view.disableAutocorrect = disableAutocorrect
            val connection = view.onCreateInputConnection(EditorInfo())
            var pasteCount = 0
            view.onClipboardPaste = { pasteCount++ }
            view.onTerminalKey = { _, _, _, _, _ -> error("Paste forwarded as a terminal key") }
            view.onTerminalText = { error("Paste sent as unwrapped text") }
            val up = KeyEvent(KeyEvent.ACTION_UP, pasteKey)

            assertTrue(view.dispatchKeyEventPreIme(keyDown()))
            assertTrue(view.onKeyDown(pasteKey, keyDown(repeat = 1)))
            assertTrue(view.dispatchKeyEventPreIme(up))
            assertEquals(1, pasteCount)

            assertTrue(view.onKeyDown(pasteKey, keyDown(KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON)))
            assertTrue(view.onKeyUp(pasteKey, up))
            assertEquals(2, pasteCount)

            assertTrue(connection.sendKeyEvent(keyDown()))
            assertTrue(connection.sendKeyEvent(keyDown(repeat = 1)))
            assertTrue(connection.sendKeyEvent(up))
            assertEquals(3, pasteCount)
        }
    }

    @Test
    fun imePasteActionUsesTheClipboardCallback() {
        val view = TerminalInputView(RuntimeEnvironment.getApplication())
        val connection = view.onCreateInputConnection(EditorInfo())
        var pasteCount = 0
        view.onClipboardPaste = { pasteCount++ }
        assertTrue(connection.performContextMenuAction(android.R.id.paste))
        assertEquals(1, pasteCount)
    }

    @Test
    fun plainVAndCtrlAltVStillReachTheTerminal() {
        val view = TerminalInputView(RuntimeEnvironment.getApplication())
        val events = mutableListOf<Int>()
        view.onTerminalKey = { _, _, _, action, _ -> events.add(action) }
        view.onClipboardPaste = { error("Unexpected paste") }
        assertTrue(view.onKeyDown(pasteKey, keyDown(0)))
        assertTrue(view.onKeyDown(pasteKey, keyDown(KeyEvent.META_CTRL_ON or KeyEvent.META_ALT_ON)))
        assertEquals(List(2) { GhosttyKeyAction.Press }, events)
    }
}
