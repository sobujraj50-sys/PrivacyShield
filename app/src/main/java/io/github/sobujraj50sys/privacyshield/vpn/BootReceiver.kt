package io.github.sobujraj50sys.privacyshield.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import io.github.sobujraj50sys.privacyshield.data.Prefs

/** Turns the shield back on after a restart or an app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        if (!Prefs.wantOn) return
        if (VpnService.prepare(ctx) != null) return // permission was taken away
        try { PrivacyShieldVpnService.start(ctx) } catch (_: Exception) { }
    }
}
