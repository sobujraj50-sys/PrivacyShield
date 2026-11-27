package io.github.sobujraj50sys.privacyshield.data

import android.content.Context
import android.content.pm.ApplicationInfo

/**
 * Banking and mobile financial service (MFS) apps are kept outside the filter
 * by default, so payments never break and the shield never has to be paused.
 */
object BankingApps {
    /** Known package IDs. */
    private val known = setOf(
        "com.bKash.customerapp",        // bKash
        "com.konasl.nagad",             // Nagad
        "com.dbbl.mbs.apps.main",       // Rocket (DBBL)
        "com.dbbl.nexus.pay",           // NexusPay
    )

    /** Package-name fragments used by Bangladeshi banks / MFS (and banks in general). */
    private val keywords = listOf(
        "bkash", "nagad", "dbbl", "upay", "cellfin", "citytouch", "citybank", "skybanking",
        "bracbank", "astha", "nexuspay", "mtbank", "mtbsmart", "pubali", "sonali", "janata",
        "agrani", "rupali", "ific", "islamibank", "ibbl", "primebank", "myprime", "bankasia",
        "dutchbangla", "seblapp", "standardchartered", "sc.breeze", "hsbc", "mercantile",
        "dhakabank", "onebank", "trustbank", "okwallet", "surecash",
        "bank", "banking", "mbanking", "ewallet", "wallet.bd",
    )

    fun isBanking(pkg: String): Boolean {
        if (pkg in known) return true
        val p = pkg.lowercase()
        return keywords.any { p.contains(it) }
    }

    /** Installed banking apps (launchable user apps only). */
    fun installed(ctx: Context): List<String> {
        val pm = ctx.packageManager
        return pm.getInstalledApplications(0)
            .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 && isBanking(it.packageName) }
            .map { it.packageName }
            .filter { it != ctx.packageName }
    }

    /** Packages to keep outside the filter right now. */
    fun bypassed(ctx: Context): Set<String> =
        if (!Prefs.bankBypass) emptySet()
        else installed(ctx).filter { it !in Prefs.bankOverrides }.toSet()
}
