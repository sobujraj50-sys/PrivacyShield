package io.github.sobujraj50sys.privacyshield.data

import android.content.Context
import android.content.SharedPreferences

/** All user settings. SharedPreferences, never leaves the phone. */
object Prefs {
    private lateinit var sp: SharedPreferences
    private val listeners = mutableListOf<() -> Unit>()

    fun init(ctx: Context) {
        sp = ctx.getSharedPreferences("privacyshield", Context.MODE_PRIVATE)
    }

    fun onChange(l: () -> Unit) { synchronized(listeners) { listeners += l } }
    private fun changed() { synchronized(listeners) { listeners.toList() }.forEach { it() } }

    private fun set(block: SharedPreferences.Editor.() -> Unit) {
        sp.edit().apply(block).apply()
        changed()
    }

    var language: String
        get() = sp.getString("lang", "en") ?: "en"
        set(v) = set { putString("lang", v) }
    val bangla: Boolean get() = language == "bn"

    var onboarded: Boolean
        get() = sp.getBoolean("onboarded", false)
        set(v) = set { putBoolean("onboarded", v) }

    /** The user wants protection on (used to restore after reboot). */
    var wantOn: Boolean
        get() = sp.getBoolean("want_on", false)
        set(v) = set { putBoolean("want_on", v) }

    var blockTrackers: Boolean
        get() = sp.getBoolean("block_trackers", true)
        set(v) = set { putBoolean("block_trackers", v) }
    var blockAds: Boolean
        get() = sp.getBoolean("block_ads", true)
        set(v) = set { putBoolean("block_ads", v) }
    var blockGambling: Boolean
        get() = sp.getBoolean("block_gambling", false)
        set(v) = set { putBoolean("block_gambling", v) }
    var blockScams: Boolean
        get() = sp.getBoolean("block_scams", true)
        set(v) = set { putBoolean("block_scams", v) }
    var scamAlerts: Boolean
        get() = sp.getBoolean("scam_alerts", true)
        set(v) = set { putBoolean("scam_alerts", v) }

    var bankBypass: Boolean
        get() = sp.getBoolean("bank_bypass", true)
        set(v) = set { putBoolean("bank_bypass", v) }

    var appLock: Boolean
        get() = sp.getBoolean("app_lock", false)
        set(v) = set { putBoolean("app_lock", v) }

    /** Epoch millis until which the whole shield is paused (0 = not paused). */
    var pausedUntil: Long
        get() = sp.getLong("paused_until", 0L)
        set(v) = set { putLong("paused_until", v) }

    var listsUpdatedAt: Long
        get() = sp.getLong("lists_updated", 0L)
        set(v) = set { putLong("lists_updated", v) }

    var lastUpdateCheck: Long
        get() = sp.getLong("last_update_check", 0L)
        set(v) = set { putLong("last_update_check", v) }

    /** Domains the user allowed even if a list blocks them. */
    var allowedDomains: Set<String>
        get() = sp.getStringSet("allowed_domains", emptySet())!!.toSet()
        set(v) = set { putStringSet("allowed_domains", v) }

    /** Apps the user took out of the filter ("Exclude this app"). */
    var excludedApps: Set<String>
        get() = sp.getStringSet("excluded_apps", emptySet())!!.toSet()
        set(v) = set { putStringSet("excluded_apps", v) }

    /** Banking apps the user chose to filter anyway (overrides auto-bypass). */
    var bankOverrides: Set<String>
        get() = sp.getStringSet("bank_overrides", emptySet())!!.toSet()
        set(v) = set { putStringSet("bank_overrides", v) }

    fun allowDomain(d: String, allow: Boolean) {
        allowedDomains = if (allow) allowedDomains + d else allowedDomains - d
    }

    fun excludeApp(pkg: String, exclude: Boolean) {
        excludedApps = if (exclude) excludedApps + pkg else excludedApps - pkg
    }

    fun filterBankApp(pkg: String, filter: Boolean) {
        bankOverrides = if (filter) bankOverrides + pkg else bankOverrides - pkg
    }
}
