package io.github.sobujraj50sys.privacyshield.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** One DNS decision, shown in the Activity tab. */
class Event(
    val time: Long,
    val pkg: String,
    val domain: String,
    val blocked: Boolean,
    /** "tracker", "ads", "gambling", "scam", "allowed" or "user" (user-allowed). */
    val reason: String,
)

class AppStats {
    var blocked = 0
    var allowed = 0
    /** blocked domain -> count */
    val domains = HashMap<String, Int>()
    var lastSeen = 0L
}

/**
 * Counters kept on the phone only. Saved to a small JSON file every half minute.
 * Keeps 30 days of daily totals, today's hourly counts, per-app details for the
 * last 7 days and the last 600 events.
 */
object Stats {
    private const val MAX_EVENTS = 600
    private lateinit var file: File
    private val lock = Any()

    private var day = ""                                // yyyy-MM-dd of "today"
    val daily = LinkedHashMap<String, IntArray>()       // day -> [blocked, allowed, scams]
    var hourly = IntArray(24)                           // blocked per hour today
    val apps = HashMap<String, AppStats>()              // package -> stats (rolling, reset weekly)
    var appsSince = 0L
    val events = ArrayDeque<Event>()
    private var dirty = false
    @Volatile var version = 0L                          // bumps on every change, UI polls it

    private val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun today() = dayFmt.format(Date())

    fun init(ctx: Context) {
        file = File(ctx.filesDir, "stats.json")
        load()
        rollDay()
    }

    fun record(pkg: String, domain: String, blocked: Boolean, reason: String) {
        synchronized(lock) {
            rollDay()
            val d = daily.getOrPut(day) { IntArray(3) }
            if (blocked) {
                d[0]++
                if (reason == "scam") d[2]++
                hourly[Calendar.getInstance().get(Calendar.HOUR_OF_DAY)]++
            } else d[1]++
            val a = apps.getOrPut(pkg) { AppStats() }
            if (blocked) {
                a.blocked++
                if (a.domains.size < 300 || domain in a.domains) a.domains[domain] = (a.domains[domain] ?: 0) + 1
            } else a.allowed++
            a.lastSeen = System.currentTimeMillis()
            events.addFirst(Event(System.currentTimeMillis(), pkg, domain, blocked, reason))
            while (events.size > MAX_EVENTS) {
                // Drop the oldest *allowed* lookup first, so blocked ones stay visible longer.
                val i = events.indexOfLast { !it.blocked }
                if (i >= 0) events.removeAt(i) else events.removeLast()
            }
            dirty = true
            version++
        }
    }

    private fun rollDay() {
        val t = today()
        if (t == day) return
        day = t
        hourly = IntArray(24)
        while (daily.size > 30) daily.remove(daily.keys.first())
        if (System.currentTimeMillis() - appsSince > 7L * 24 * 3600 * 1000) {
            apps.clear()
            appsSince = System.currentTimeMillis()
        }
        dirty = true
    }

    fun todayBlocked(): Int = synchronized(lock) { rollDay(); daily[day]?.get(0) ?: 0 }
    fun todayAllowed(): Int = synchronized(lock) { rollDay(); daily[day]?.get(1) ?: 0 }
    fun todayScams(): Int = synchronized(lock) { rollDay(); daily[day]?.get(2) ?: 0 }

    fun lastDays(n: Int): List<Pair<String, IntArray>> = synchronized(lock) {
        rollDay()
        val cal = Calendar.getInstance()
        val out = ArrayList<Pair<String, IntArray>>()
        repeat(n) {
            val k = dayFmt.format(cal.time)
            out.add(0, k to (daily[k]?.copyOf() ?: IntArray(3)))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        out
    }

    fun totalBlocked(days: Int = 30): Int = lastDays(days).sumOf { it.second[0] }

    fun hourlySnapshot(): IntArray = synchronized(lock) { rollDay(); hourly.copyOf() }

    fun appsSnapshot(): Map<String, AppStats> = synchronized(lock) {
        apps.mapValues { (_, v) ->
            AppStats().also { c ->
                c.blocked = v.blocked; c.allowed = v.allowed; c.lastSeen = v.lastSeen
                c.domains.putAll(v.domains)
            }
        }
    }

    fun eventsSnapshot(): List<Event> = synchronized(lock) { events.toList() }

    /** Blocked count per tracker company (last 7 days). */
    fun companies(): List<Pair<String, Int>> {
        val m = HashMap<String, Int>()
        for (a in appsSnapshot().values) for ((d, c) in a.domains) {
            val name = TrackerInfo.companyName(d) ?: continue
            m[name] = (m[name] ?: 0) + c
        }
        return m.entries.sortedByDescending { it.value }.map { it.key to it.value }
    }

    /** Rough data saved: an average blocked ad/tracker call costs ~25 KB. */
    fun estimatedMbSaved(blocked: Int): Double = blocked * 25.0 / 1024.0

    fun clear() {
        synchronized(lock) {
            daily.clear(); hourly = IntArray(24); apps.clear(); events.clear()
            appsSince = System.currentTimeMillis(); dirty = true; version++
            saveLocked()
        }
    }

    fun save() {
        synchronized(lock) { if (dirty) saveLocked() }
    }

    private fun saveLocked() {
        try {
            val o = JSONObject()
            o.put("day", day)
            o.put("appsSince", appsSince)
            o.put("hourly", JSONArray(hourly.toList()))
            o.put("daily", JSONObject().also { j -> daily.forEach { (k, v) -> j.put(k, JSONArray(v.toList())) } })
            o.put("apps", JSONObject().also { j ->
                apps.forEach { (k, v) ->
                    j.put(k, JSONObject().apply {
                        put("b", v.blocked); put("a", v.allowed); put("t", v.lastSeen)
                        put("d", JSONObject(v.domains as Map<*, *>))
                    })
                }
            })
            o.put("events", JSONArray().also { j ->
                events.take(MAX_EVENTS).forEach { e ->
                    j.put(JSONObject().apply {
                        put("t", e.time); put("p", e.pkg); put("d", e.domain); put("b", e.blocked); put("r", e.reason)
                    })
                }
            })
            val tmp = File(file.parentFile, "stats.json.tmp")
            tmp.writeText(o.toString())
            tmp.renameTo(file)
            dirty = false
        } catch (_: Exception) {
        }
    }

    private fun load() {
        synchronized(lock) {
            try {
                if (!file.exists()) { appsSince = System.currentTimeMillis(); return }
                val o = JSONObject(file.readText())
                day = o.optString("day")
                appsSince = o.optLong("appsSince", System.currentTimeMillis())
                o.optJSONArray("hourly")?.let { h -> for (i in 0 until minOf(24, h.length())) hourly[i] = h.optInt(i) }
                o.optJSONObject("daily")?.let { d ->
                    d.keys().asSequence().sorted().forEach { k ->
                        val arr = d.getJSONArray(k)
                        daily[k] = IntArray(3) { i -> arr.optInt(i) }
                    }
                }
                o.optJSONObject("apps")?.let { a ->
                    a.keys().forEach { k ->
                        val j = a.getJSONObject(k)
                        apps[k] = AppStats().apply {
                            blocked = j.optInt("b"); allowed = j.optInt("a"); lastSeen = j.optLong("t")
                            j.optJSONObject("d")?.let { dd -> dd.keys().forEach { dk -> domains[dk] = dd.optInt(dk) } }
                        }
                    }
                }
                o.optJSONArray("events")?.let { e ->
                    for (i in 0 until e.length()) {
                        val j = e.getJSONObject(i)
                        events.addLast(Event(j.optLong("t"), j.optString("p"), j.optString("d"), j.optBoolean("b"), j.optString("r")))
                    }
                }
            } catch (_: Exception) {
                appsSince = System.currentTimeMillis()
            }
        }
    }
}
