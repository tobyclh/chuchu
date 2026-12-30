package com.jossephus.chuchu.ui.terminal

import com.jossephus.chuchu.service.terminal.TerminalSnapshot
import org.junit.Assert.*
import org.junit.Test

class CodexDictationTest {
    @Test fun selectsProseWithoutOlderRepliesToolsOrInput() {
        val hints = codexDictation(listOf("• Older discussion of FooBar.", "› Unsent question",
            "• Check the Hex keyboard.", "  Try Qwen again.", "    ▸ Ran rm", "• Ran git status",
            "• Matrix now works on X17U. The build passed.", "• Working (2m)", "› DraftWord"),
            "⠼ chuchu | phone-debloat | Context 17% used | weekly 97% left", "repo")!!
        assertEquals("Chuchu", hints.terms.first())
        assertEquals(listOf("Matrix now works on X17U. The build passed.", "Check the Hex keyboard. Try Qwen again."), hints.phrases)
        assertTrue(hints.terms.containsAll(listOf("Qwen", "Hex", "X17U")))
        assertFalse(hints.terms.contains("DraftWord"))
        assertFalse(hints.terms.contains("The"))
    }

    @Test fun queuedInputIsNotAnAgentReply() {
        for (heading in listOf("• Messages to be submitted after next tool call",
            "  Message to be submitted after the next tool call", "• Messages to be submitted")) {
            val hints = codexDictation(listOf("• Try Qwen again.", heading, "  after next tool call",
                "• Unsent ProjectName.", "  with DraftName.", "› Now typing"), null, "repo")!!
            assertEquals(listOf("Try Qwen again."), hints.phrases)
            assertFalse(hints.terms.any { it in listOf("Messages", "ProjectName", "DraftName") })
        }
    }

    @Test fun skipToolAndInterfaceBlocksEvenWithWrappedIdentifiers() {
        val hints = codexDictation(listOf("• Try GPU shaders. Ordinary English.", "• Tool output",
            "  FooBar appears here", "• Interface", "  BazBop update", "› Input"), null, "demo")!!
        assertEquals(listOf("Try GPU shaders. Ordinary English."), hints.phrases)
        assertEquals(listOf("demo", "GPU"), hints.terms)
    }

    @Test fun carryAllOneHundredRankedTerms() {
        val words = (1..100).map { "Module$it" }
        val index = "herdr-dictation-v1\ndemo\t" + words.joinToString("\t")
        val hints = codexDictation(listOf("• Try Module99 now.", "› Input"), null, "demo", true,
            "demo", ProjectVocabulary.parse(index.toByteArray()))!!
        assertEquals("Module99", hints.terms.first())
        assertEquals(words.toSet(), hints.terms.toSet())
    }

    @Test fun shellAndCredentialsAreExcluded() {
        assertNull(codexDictation(listOf("• Some prose.", "user $ "), "shell", "repo"))
        assertNull(codexDictation(listOf("• Password is hidden.", "› "), null, null))
    }

    @Test fun focusedPaneOnly() {
        val rows = listOf("• Check OtherPane.  │• Test Chuchu first.", "›                   │› ")
        val cells = rows.joinToString("") { it.padEnd(48) }.map { it.code }.toIntArray()
        val snap = TerminalSnapshot(48, 2, 23, 1, true, defaultBgArgb = 0, defaultFgArgb = 0,
            codepoints = cells, fgArgb = IntArray(96), bgArgb = IntArray(96), flags = ByteArray(96))
        assertEquals(listOf("Test Chuchu first."), snap.codexDictation(null, null)!!.phrases)
        assertNull(snap.copy(cursorVisible = false).codexDictation(null, null))
    }

    @Test fun footerSuppliesOnlyProjectAndAppWhenReplyIsOffscreen() {
        val rows = listOf("  | results |", "› private draft", "  GPT-6 high · ~/Documents/phone-debloat · 87%")
        val cells = rows.joinToString("") { it.padEnd(52) }.map { it.code }.toIntArray()
        val snap = TerminalSnapshot(52, 3, 15, 1, true, defaultBgArgb = 0, defaultFgArgb = 0,
            codepoints = cells, fgArgb = IntArray(156), bgArgb = IntArray(156), flags = ByteArray(156))
        val hints = snap.codexDictation(null, "/other")!!
        assertEquals(listOf("phone-debloat", "Codex"), hints.terms)
        assertTrue(hints.phrases.isEmpty())
        assertNull(codexDictation(listOf("› private draft"), "shell", "other"))
    }

    @Test fun missingPromptNeverExportsBodyOrDraft() {
        val hints = codexDictation(listOf("• DraftText not safe", "more DraftText"),
            "Chuchu | phone-debloat | Context 58% used", null)!!
        assertEquals(listOf("Chuchu", "phone-debloat", "Codex"), hints.terms)
        assertTrue(hints.phrases.isEmpty())
    }
}
