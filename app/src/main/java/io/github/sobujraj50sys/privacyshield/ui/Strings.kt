package io.github.sobujraj50sys.privacyshield.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import io.github.sobujraj50sys.privacyshield.data.Prefs

/**
 * Bilingual text. Every string is written in place as tr("English", "বাংলা"),
 * so the whole app switches language instantly, without a restart.
 */
val LocalBangla = compositionLocalOf { false }

@Composable
fun tr(en: String, bn: String): String = if (LocalBangla.current) bn else en

/** For code outside Compose (notifications, tile). */
object L {
    fun t(en: String, bn: String): String = if (Prefs.bangla) bn else en

    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    /** Numbers in Bengali digits when the app is in Bangla. */
    fun n(value: Any): String {
        val s = value.toString()
        if (!Prefs.bangla) return s
        return buildString { s.forEach { c -> append(if (c in '0'..'9') bnDigits[c - '0'] else c) } }
    }
}

/** Bumped whenever settings change or a second passes, so screens re-read data. */
object Ui {
    val tick = mutableIntStateOf(0)
    fun bump() { tick.intValue++ }
}
