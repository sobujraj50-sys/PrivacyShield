package io.github.sobujraj50sys.privacyshield.data

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Holds the block lists in memory. The tracker list ships inside the app;
 * ads, gambling and scam lists are public lists downloaded once a day.
 * Nothing about the user is ever sent anywhere.
 */
object Blocklist {
    private lateinit var dir: File
    private lateinit var appCtx: Context

    @Volatile private var trackers = DomainSet()
    @Volatile private var ads = DomainSet()
    @Volatile private var gambling = DomainSet()
    @Volatile private var scams = DomainSet()
    @Volatile var allowed: Set<String> = emptySet()
        private set

    private val sources = mapOf(
        "ads" to "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
        "gambling" to "https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/gambling-only/hosts",
        "scam" to "https://malware-filter.gitlab.io/malware-filter/phishing-filter-hosts.txt",
    )

    fun init(ctx: Context) {
        appCtx = ctx.applicationContext
        dir = File(ctx.filesDir, "lists").apply { mkdirs() }
        reloadAllowed()
        Thread { loadAll() }.apply { isDaemon = true; name = "lists-load" }.start()
    }

    fun reloadAllowed() { allowed = Prefs.allowedDomains }

    fun counts(): Map<String, Int> = mapOf(
        "tracker" to trackers.size, "ads" to ads.size, "gambling" to gambling.size, "scam" to scams.size,
    )

    @Synchronized
    fun loadAll() {
        val t = DomainSet()
        try {
            appCtx.assets.open("blocklist.txt").bufferedReader().useLines { DomainSet.parseLines(it, t) }
        } catch (_: Exception) {
        }
        trackers = t
        ads = loadFile("ads")
        gambling = loadFile("gambling")
        scams = loadFile("scam")
    }

    private fun loadFile(name: String): DomainSet {
        val s = DomainSet()
        val f = File(dir, "$name.txt")
        if (f.exists()) try {
            f.bufferedReader().useLines { DomainSet.parseLines(it, s) }
        } catch (_: Exception) {
        }
        return s
    }

    /**
     * Returns why [domain] is blocked ("tracker", "ads", "gambling", "scam"),
     * "user" if the user allowed it, or null if it is fine.
     */
    fun classify(domain: String): String? {
        if (allowed.isNotEmpty()) {
            var d = domain
            while (true) {
                if (d in allowed) return "user"
                val dot = d.indexOf('.')
                if (dot < 0) break
                d = d.substring(dot + 1)
            }
        }
        if (Prefs.blockScams && scams.contains(domain)) return "scam"
        if (Prefs.blockTrackers && trackers.contains(domain)) return "tracker"
        if (Prefs.blockAds && ads.contains(domain)) return "ads"
        if (Prefs.blockGambling && gambling.contains(domain)) return "gambling"
        return null
    }

    fun needsUpdate(): Boolean =
        System.currentTimeMillis() - Prefs.listsUpdatedAt > 24L * 3600 * 1000 ||
            !File(dir, "ads.txt").exists()

    /**
     * Downloads the public lists. Must run off the main thread, and while the
     * shield is on it must run with a socket the VPN service protects — the
     * service calls this with the network already bypassing the filter
     * (its own package is excluded from the tunnel).
     */
    fun updateNow(): Boolean {
        var ok = true
        for ((name, url) in sources) {
            try {
                val c = URL(url).openConnection() as HttpURLConnection
                c.connectTimeout = 15_000
                c.readTimeout = 30_000
                c.setRequestProperty("User-Agent", "PrivacyShield")
                if (c.responseCode != 200) { ok = false; c.disconnect(); continue }
                val tmp = File(dir, "$name.tmp")
                c.inputStream.use { input -> tmp.outputStream().use { input.copyTo(it) } }
                c.disconnect()
                if (tmp.length() > 1000) tmp.renameTo(File(dir, "$name.txt")) else { tmp.delete(); ok = false }
            } catch (_: Exception) {
                ok = false
            }
        }
        if (ok) Prefs.listsUpdatedAt = System.currentTimeMillis()
        loadAll()
        return ok
    }
}
