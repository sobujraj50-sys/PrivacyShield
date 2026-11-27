package io.github.sobujraj50sys.privacyshield.data

import android.content.Context
import android.os.Build
import io.github.sobujraj50sys.privacyshield.BuildConfig
import io.github.sobujraj50sys.privacyshield.vpn.Notifications
import io.github.sobujraj50sys.privacyshield.vpn.PrivacyShieldVpnService
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Builds the "Export report" file. Everything stays on the phone until the user shares it. */
object Report {
    fun fileName(): String =
        "PrivacyShield-report-" + SimpleDateFormat("yyyy-MM-dd-HHmm", Locale.US).format(Date()) + ".json"

    fun build(ctx: Context): String {
        val o = JSONObject()
        o.put("app", "PrivacyShield ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        o.put("created", SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date()))
        o.put("device", JSONObject().apply {
            put("maker", Build.MANUFACTURER); put("model", Build.MODEL)
            put("android", Build.VERSION.RELEASE); put("sdk", Build.VERSION.SDK_INT)
        })
        o.put("state", JSONObject().apply {
            put("running", PrivacyShieldVpnService.running)
            put("paused", PrivacyShieldVpnService.paused)
            put("alwaysOn", PrivacyShieldVpnService.alwaysOn)
            put("batteryUnrestricted", SystemHealth.batteryUnrestricted(ctx))
            put("privateDns", SystemHealth.privateDnsHost(ctx) ?: "off/automatic")
        })
        o.put("settings", JSONObject().apply {
            put("language", Prefs.language)
            put("blockTrackers", Prefs.blockTrackers); put("blockAds", Prefs.blockAds)
            put("blockGambling", Prefs.blockGambling); put("blockScams", Prefs.blockScams)
            put("bankBypass", Prefs.bankBypass); put("appLock", Prefs.appLock)
        })
        o.put("lists", JSONObject(Blocklist.counts() as Map<*, *>))
        o.put("bankingBypassed", JSONArray(BankingApps.bypassed(ctx).toList()))
        o.put("excludedApps", JSONArray(Prefs.excludedApps.toList()))
        o.put("allowedDomains", JSONArray(Prefs.allowedDomains.toList()))
        o.put("daily", JSONArray().also { a ->
            Stats.lastDays(14).forEach { (d, v) ->
                a.put(JSONObject().apply { put("day", d); put("blocked", v[0]); put("allowed", v[1]); put("scams", v[2]) })
            }
        })
        o.put("hourlyBlockedToday", JSONArray(Stats.hourlySnapshot().toList()))
        o.put("companies", JSONArray().also { a ->
            Stats.companies().forEach { (n, c) -> a.put(JSONObject().apply { put("company", n); put("blocked", c) }) }
        })
        o.put("apps", JSONArray().also { a ->
            Stats.appsSnapshot().entries.sortedByDescending { it.value.blocked }.forEach { (pkg, s) ->
                a.put(JSONObject().apply {
                    put("package", pkg)
                    put("name", Notifications.appLabel(ctx, pkg))
                    put("blocked", s.blocked); put("allowed", s.allowed)
                    put("blockedDomains", JSONObject(s.domains.entries.sortedByDescending { it.value }
                        .take(50).associate { it.key to it.value } as Map<*, *>))
                })
            }
        })
        o.put("recentActivity", JSONArray().also { a ->
            val f = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US)
            Stats.eventsSnapshot().take(300).forEach { e ->
                a.put("${f.format(Date(e.time))} ${if (e.blocked) "BLOCK" else "allow"} ${e.reason} ${e.pkg} ${e.domain}")
            }
        })
        CrashLog.read()?.let { o.put("lastCrash", it) }
        return o.toString(2)
    }
}
