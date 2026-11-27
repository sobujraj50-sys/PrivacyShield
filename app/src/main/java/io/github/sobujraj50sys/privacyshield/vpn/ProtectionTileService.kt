package io.github.sobujraj50sys.privacyshield.vpn

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.sobujraj50sys.privacyshield.data.Prefs
import io.github.sobujraj50sys.privacyshield.data.Stats
import io.github.sobujraj50sys.privacyshield.ui.L
import io.github.sobujraj50sys.privacyshield.ui.MainActivity

/** Quick Settings tile: tap to turn the shield on, pause it, or resume it. */
class ProtectionTileService : TileService() {

    companion object {
        fun refresh(ctx: Context) {
            try {
                requestListeningState(ctx, ComponentName(ctx, ProtectionTileService::class.java))
            } catch (_: Exception) {
            }
        }
    }

    override fun onStartListening() {
        super.onStartListening()
        render()
    }

    override fun onClick() {
        super.onClick()
        val running = PrivacyShieldVpnService.running
        when {
            running && PrivacyShieldVpnService.paused -> PrivacyShieldVpnService.resume(this)
            running -> PrivacyShieldVpnService.pause(this, 10)
            VpnService.prepare(this) == null && Prefs.onboarded ->
                try { PrivacyShieldVpnService.start(this) } catch (_: Exception) { openApp() }
            else -> openApp()
        }
        qsTile?.let { render() }
    }

    private fun openApp() {
        val i = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(i)
        }
    }

    private fun render() {
        val tile = qsTile ?: return
        val running = PrivacyShieldVpnService.running
        val paused = PrivacyShieldVpnService.paused
        tile.label = L.t("PrivacyShield", "প্রাইভেসি শিল্ড")
        tile.state = if (running && !paused) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = when {
            running && paused -> L.t("Paused", "বিরতি")
            running -> L.t("On · ${Stats.todayBlocked()} blocked", "চালু · ${Stats.todayBlocked()} আটকানো")
            else -> L.t("Off", "বন্ধ")
        }
        tile.updateTile()
    }
}
