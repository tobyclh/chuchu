package com.jossephus.chuchu.ui.terminal

import com.jossephus.chuchu.service.terminal.TerminalSnapshot

internal class CodexDictation(val terms: List<String>, val phrases: List<String>, val projectPath: String? = null)

// Read only the visible pane intersecting the input cursor. Use cell coordinates before
// converting wide glyphs to strings. Never request scrollback or run a remote command.
internal fun TerminalSnapshot.codexDictation(title: String?, pwd: String?,
        vocabulary: ProjectVocabulary = ProjectVocabulary.empty): CodexDictation? {
    if (cursorY !in 0 until rows || cursorX !in 0 until cols || cols > 1024 || !cursorVisible) return null
    fun cell(x: Int, y: Int) = codepoints.getOrNull(y * cols + x)?.toChar()
    fun vertical(x: Int) = cell(x, cursorY) in listOf('│', '┃', '║', '┆', '┊')
    val left = ((cursorX downTo 0).firstOrNull(::vertical) ?: -1) + 1
    val right = ((cursorX until cols).firstOrNull(::vertical) ?: cols) - 1
    if (left > right) return null
    val lines = mutableListOf<String>()
    for (row in cursorY downTo maxOf(cursorY - 60, 0)) {
        if (cell(cursorX, row) in listOf('─', '━', '═') && cell(left, row) in listOf('─', '━', '═', '┌', '╭')) break
        lines.add(extractSelectionText(this, row * cols + left..row * cols + right).orEmpty())
    }
    val status = (cursorY + 1..minOf(rows - 1, cursorY + 5)).map {
        extractSelectionText(this, it * cols + left..it * cols + right).orEmpty()
    }.firstOrNull { "GPT-" in it || "gpt-" in it }
    val path = status?.substringAfter("~/", "")?.substringBefore(" ·")?.trim()
        ?.ifBlank { null }
    val project = path?.substringAfterLast('/')
    return codexDictation(lines.asReversed(), title, project ?: pwd?.trimEnd('/')?.substringAfterLast('/'),
        hasCodexFooter = project != null, projectPath = path, vocabulary = vocabulary)
}

private val identifier = Regex("""[A-Za-z][A-Za-z0-9_+#.-]{1,31}""")
// Codex draws its queued messages as bullets between the transcript and the
// editor. Stop at the heading, before collecting either terms or excerpts.
private val queued = Regex("""(?i)^messages? to be submitted(?:\s|$)""")
private val tools = Regex("""(?i)^(Tool output|Interface|Tool call|Command output|Background terminal|Plan updated|Worked for|Explored|Edited|Ran|Working|Running|Context compacted|Updated Plan|Called|Searching|Reconnecting|Waiting)\b""")
private val unsafe = Regex("""(?i)https?://|www\.|[/@<>=`{}|\\]|\d{4}|\b(?:password|passcode|secret|token|otp|bearer)\b|\S{33}""")
private val spellings = listOf("Chuchu", "Herdr", "Spinny", "Hex", "Qwen", "Matrix", "SchildiChat", "S10U", "X17U",
    "Codex", "Gboard", "Termux", "Parakeet", "ASR", "GGUF", "Vulkan", "Android", "Kotlin").associateBy { it.lowercase() }

internal fun codexDictation(lines: List<String>, title: String?, project: String?,
                            hasCodexFooter: Boolean = false, projectPath: String? = null,
                            vocabulary: ProjectVocabulary = ProjectVocabulary.empty): CodexDictation? {
    val prompt = lines.indexOfLast { it.trimStart().startsWith('›') }
    val hasPrompt = prompt >= 0 && lines.size - prompt <= 10
    val parts = title.orEmpty().split(" | ")
    val codexTitle = parts.size >= 3 && parts[2].startsWith("Context ")
    if (!hasPrompt && !hasCodexFooter && !codexTitle) return null
    val replies = mutableListOf<String>()
    var continuing = false
    // A wrapped draft or long table can push the prompt marker or the whole
    // reply out of view. Only use metadata in that case, never draft text.
    for (line in if (hasPrompt) lines.take(prompt) else emptyList()) {
        val text = line.trim()
        val start = text.startsWith("• ")
        val body = text.removePrefix("• ").trim()
        if (queued.containsMatchIn(body)) break
        if ((!start && (!continuing || !line.startsWith("  "))) || text.isBlank() || text.startsWith("▸") ||
            tools.containsMatchIn(body) || unsafe.containsMatchIn(body)) {
            continuing = false
            continue
        }
        val prose = body.filter { it.isLetterOrDigit() || it in " .,+#_’'!?-()" }.trim()
        if (start) replies.add(prose) else if (replies.last().length < 240) replies[replies.lastIndex] += " $prose"
        continuing = true
    }
    val recent = replies.asReversed().filter { it.count(Char::isLetter) >= 8 && ' ' in it }.take(2)
    if (recent.isEmpty() && !codexTitle && !hasCodexFooter) return null
    val names = buildList {
        if (codexTitle) {
            add(parts[0].trimStart { !it.isLetterOrDigit() })
            add(parts[1])
        }
        project?.let { add(it) }
        if (recent.isEmpty()) add("Codex")
    }.filter { identifier.matches(it) && !unsafe.containsMatchIn(it) && it !in listOf("home", "Documents", "root") }
    // Capitalized English prose and status labels are poor vocabulary.
    // Keep known project spellings, acronyms and mixed-case identifiers.
    val words = recent.flatMap { line -> identifier.findAll(line).map { it.value.trimEnd('.') }
        .filter { it.length >= 2 && (it.lowercase() in spellings || it.drop(1).any(Char::isUpperCase)) }
        .take(12) }
    val dictionary = vocabulary.terms(projectPath)
    val terms = if (dictionary.isEmpty()) {
        (names.take(1) + words + names.drop(1)).map { spellings[it.lowercase()] ?: it }
            .distinctBy { it.lowercase() }.take(24)
    } else {
        // Favor this thread's mentions, retaining the project's canonical spelling.
        // The newest excerpt still reaches Hex independently of the term ranking.
        val known = dictionary.associateBy { it.lowercase() }
        val mentioned = (names + recent.flatMap { identifier.findAll(it).map { m -> m.value.trimEnd('.') } })
            .mapNotNull { known[it.lowercase()] }.distinct().take(3)
        val technical = words.map { known[it.lowercase()] ?: spellings[it.lowercase()] ?: it }
        (mentioned + dictionary.take(3) + technical + dictionary).distinctBy { it.lowercase() }.take(100)
    }
    return CodexDictation(terms, recent.map { if (it.length <= 160) it else it.take(160).substringBeforeLast(' ') }, projectPath)
}
