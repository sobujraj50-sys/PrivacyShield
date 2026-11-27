package io.github.sobujraj50sys.privacyshield.data

import android.content.Context
import java.io.File

/** Saves the last crash to a local file so it can be included in the Export report. */
object CrashLog {
    private var file: File? = null

    fun install(ctx: Context) {
        file = File(ctx.filesDir, "last_crash.txt")
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                file?.writeText("${java.util.Date()}\nthread=${t.name}\n${e.stackTraceToString()}")
            } catch (_: Exception) {
            }
            previous?.uncaughtException(t, e)
        }
    }

    fun read(): String? = file?.takeIf { it.exists() }?.readText()
}
