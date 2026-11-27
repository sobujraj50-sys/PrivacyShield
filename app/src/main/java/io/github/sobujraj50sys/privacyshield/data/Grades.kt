package io.github.sobujraj50sys.privacyshield.data

/** A–F privacy grade for an app, from what it tried to contact. */
object Grades {
    /**
     * @param companies number of distinct tracker companies the app contacted
     * @param blocked total blocked tracker requests
     * @param sensitive true if it used session recording or install tracking
     */
    fun grade(companies: Int, blocked: Int, sensitive: Boolean): String {
        var score = 100
        score -= companies * 12
        score -= when {
            blocked >= 500 -> 25
            blocked >= 100 -> 15
            blocked >= 20 -> 8
            blocked > 0 -> 3
            else -> 0
        }
        if (sensitive) score -= 15
        return when {
            companies == 0 && blocked == 0 -> "A+"
            score >= 85 -> "A"
            score >= 70 -> "B"
            score >= 55 -> "C"
            score >= 40 -> "D"
            else -> "F"
        }
    }
}
