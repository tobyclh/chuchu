package com.jossephus.chuchu.ui.terminal

import org.junit.Assert.*
import org.junit.Test

class ProjectVocabularyTest {
    private val header = "herdr-dictation-v1\n"
    private val index = header + "work/demo\tHerdr\tQwen\tChuchu\nother/demo\tTatagu\tBread Stamp\n"
    private val vocab = ProjectVocabulary.parse(index.toByteArray())

    @Test fun isolatePathsWithTheSameNameAndRespectCurrentThread() {
        fun lookup(path: String, topic: String) = codexDictation(listOf("• The $topic build worked.", "› Draft"),
            null, "demo", true, path, vocab)!!
        val first = lookup("work/demo", "qwen")
        val second = lookup("work/demo", "Chuchu")
        assertEquals("Qwen", first.terms.first())
        assertEquals("Chuchu", second.terms.first())
        assertEquals(first.terms.toSet(), second.terms.toSet())
        assertEquals(listOf("Tatagu", "Bread Stamp"), lookup("other/demo", "latest").terms)
        assertFalse(lookup("unknown/demo", "latest").terms.contains("Herdr"))
        assertFalse("Draft" in first.terms)
        assertNull(codexDictation(listOf("shell $ "), null, "demo", false, "work/demo", vocab))
    }

    @Test fun failClosedOnBrokenIndexAndSkipUnsafeTerms() {
        assertEquals(0, ProjectVocabulary.parse(index.drop(1).toByteArray()).size)
        assertEquals(0, ProjectVocabulary.parse((index + "work/demo\tConflicting").toByteArray()).size)
        assertEquals(0, ProjectVocabulary.parse((header + "../demo\tBad").toByteArray()).size)
        assertEquals(0, ProjectVocabulary.parse(ByteArray(65537)).size)
        assertEquals(listOf("Herdr"), ProjectVocabulary.parse((header +
            "work/demo\tHerdr\therdr\thttps://url\t/path\t<|im_end|>").toByteArray()).terms("work/demo"))
    }
}
