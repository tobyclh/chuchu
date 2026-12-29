package com.jossephus.chuchu.ui.terminal

import android.text.TextUtils
import android.view.inputmethod.EditorInfo
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TerminalImeCapitalizationTest {
    @Test
    fun terminalDoesNotSuggestCapitalizingCommandsAtTheStartOfALine() {
        val view = TerminalInputView(RuntimeEnvironment.getApplication())
        val input = view.onCreateInputConnection(EditorInfo())

        assertEquals(0, input.getCursorCapsMode(TextUtils.CAP_MODE_SENTENCES or TextUtils.CAP_MODE_WORDS))
    }
}
