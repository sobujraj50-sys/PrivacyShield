package io.github.sobujraj50sys.privacyshield.data

/** A set of domains where every subdomain of a listed domain also matches. */
class DomainSet(initial: Collection<String> = emptyList()) {
    private val set = HashSet<String>(initial.size * 2 + 16)

    init { initial.forEach { add(it) } }

    val size: Int get() = set.size

    fun add(domain: String) {
        val d = normalize(domain) ?: return
        set.add(d)
    }

    /** Returns the listed domain that matches [domain] (itself or a parent), or null. */
    fun match(domain: String): String? {
        var d = domain.lowercase().trimEnd('.')
        while (true) {
            if (d in set) return d
            val dot = d.indexOf('.')
            if (dot < 0) return null
            d = d.substring(dot + 1)
        }
    }

    fun contains(domain: String) = match(domain) != null

    companion object {
        private val SKIP = setOf(
            "localhost", "localhost.localdomain", "local", "broadcasthost",
            "ip6-localhost", "ip6-loopback", "0.0.0.0",
        )

        fun normalize(raw: String): String? {
            val d = raw.trim().lowercase().trimEnd('.')
            if (d.isEmpty() || d in SKIP || !d.contains('.')) return null
            if (d.any { !(it.isLetterOrDigit() || it == '-' || it == '.' || it == '_') }) return null
            return d
        }

        /**
         * Parses hosts files ("0.0.0.0 ads.com") and plain lists ("ads.com").
         * Lines starting with # or ! are comments.
         */
        fun parseLines(lines: Sequence<String>, into: DomainSet) {
            for (raw in lines) {
                val line = raw.substringBefore('#').trim()
                if (line.isEmpty() || line.startsWith("!")) continue
                val parts = line.split(' ', '\t').filter { it.isNotEmpty() }
                val domain = when {
                    parts.size >= 2 && (parts[0] == "0.0.0.0" || parts[0] == "127.0.0.1" || parts[0] == "::") -> parts[1]
                    parts.size == 1 -> parts[0]
                    else -> continue
                }
                into.add(domain)
            }
        }
    }
}
