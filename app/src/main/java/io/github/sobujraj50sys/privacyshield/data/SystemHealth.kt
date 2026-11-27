package io.github.sobujraj50sys.privacyshield.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import io.github.sobujraj50sys.privacyshield.vpn.PrivacyShieldVpnService

/**
 * Checks the things that silently stop the shield on Xiaomi, Realme, Oppo,
 * Vivo and Samsung phones, and opens the right settings screen to fix them.
 */
object SystemHealth {

    fun batteryUnrestricted(ctx: Context): Boolean =
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

    fun batteryIntent(ctx: Context): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))

    /** Strict Private DNS (a hostname) makes Android skip our filter. */
    fun privateDnsHost(ctx: Context): String? {
        val cm = ctx.getSystemService(ConnectivityManager::class.java)
        @Suppress("DEPRECATION")
        for (n in cm.allNetworks) {
            val lp = cm.getLinkProperties(n) ?: continue
            val host = lp.privateDnsServerName
            if (lp.isPrivateDnsActive && !host.isNullOrEmpty()) return host
        }
        return null
    }

    fun privateDnsSettings(): Intent = Intent("android.settings.PRIVATE_DNS_SETTINGS")
    fun vpnSettings(): Intent = Intent(Settings.ACTION_VPN_SETTINGS)

    val alwaysOn: Boolean get() = PrivacyShieldVpnService.alwaysOn
    val lockdown: Boolean get() = PrivacyShieldVpnService.lockdown

    val brand: String get() = Build.MANUFACTURER.lowercase()

    /** OEM "auto-start" / background screens, in the order to try. */
    private val autoStart = listOf(
        ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
        ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
        ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
        ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity"),
        ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
        ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
        ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
        ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
        ComponentName("com.samsung.android.sm", "com.samsung.android.sm.battery.ui.BatteryActivity"),
        ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
        ComponentName("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"),
    )

    /** An intent for the phone maker's auto-start screen, or the app's info page. */
    fun autoStartIntent(ctx: Context): Intent {
        val pm = ctx.packageManager
        for (c in autoStart) {
            val i = Intent().setComponent(c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (pm.resolveActivity(i, 0) != null) return i
        }
        return appDetails(ctx)
    }

    fun hasOemAutoStart(ctx: Context): Boolean {
        val pm = ctx.packageManager
        return autoStart.any { pm.resolveActivity(Intent().setComponent(it), 0) != null }
    }

    fun appDetails(ctx: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
