package com.jossephus.chuchu.ui.terminal

/** Bound to one live SSH tab. Only complete home-relative paths can select an entry. */
internal class ProjectVocabulary private constructor(private val projects: Map<String, List<String>>) {
    val size get() = projects.size
    fun terms(path: String?): List<String> = projects[path].orEmpty()

    companion object {
        val empty = ProjectVocabulary(emptyMap())
        const val index = ".config/herdr/dictionaries/active.tsv"
        private val term = Regex("""[A-Za-z][A-Za-z0-9 .+#_'-]{1,39}""")

        fun parse(bytes: ByteArray): ProjectVocabulary {
            if (bytes.size > 65536) return empty
            val lines = bytes.decodeToString().lines()
            if (lines.firstOrNull() != "herdr-dictation-v1") return empty
            val projects = mutableMapOf<String, List<String>>()
            for (line in lines.drop(1)) {
                if (line.isEmpty()) continue
                val fields = line.split('\t')
                val path = fields.first()
                if (path in projects || path.length > 512 || path.split('/').any { it in listOf("", ".", "..") }) return empty
                projects[path] = fields.drop(1).filter { term.matches(it) }.distinctBy { it.lowercase() }.take(100)
            }
            return ProjectVocabulary(projects)
        }
    }
}
