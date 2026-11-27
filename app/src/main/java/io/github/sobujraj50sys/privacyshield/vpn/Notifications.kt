package io.github.sobujraj50sys.privacyshield.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.github.sobujraj50sys.privacyshield.R
import io.github.sobujraj50sys.privacyshield.data.Prefs
import io.github.sobujraj50sys.privacyshield.data.Stats
import io.github.sobujraj50sys.privacyshield.ui.L
import io.github.sobujraj50sys.privacyshield.ui.MainActivity

object Notifications {
    const val SHIELD_ID = 1
    private const val SCAM_ID_BASE = 1000
    private const val CH_SHIELD = "shield"
    private const val CH_ALERTS = "alerts"
    private const val CH_UPDATES = "updates"

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_SHIELD, "Shield status", NotificationManager.IMPORTANCE_MIN).apply {
                setShowBadge(false)
                description = "Quiet notification while the shield is on"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_ALERTS, "Dangerous site alerts", NotificationManager.IMPORTANCE_HIGH)
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_UPDATES, "App updates", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun serviceAction(ctx: Context, action: String, code: Int): PendingIntent = PendingIntent.getService(
        ctx, code,
        Intent(ctx, PrivacyShieldVpnService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    fun shield(ctx: Context): Notification {
        val blocked = Stats.todayBlocked()
        val paused = PrivacyShieldVpnService.paused
        val title = if (paused) L.t("Shield paused", "শিল্ড বিরতিতে আছে")
        else L.t("Shield is on", "শিল্ড চালু আছে")
        val text = L.t("$blocked blocked today", "আজ $blocked টি আটকানো হয়েছে")
        val b = Notification.Builder(ctx, CH_SHIELD)
            .setSmallIcon(R.drawable.ic_shield_tile)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp(ctx))
            .setOngoing(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setVisibility(Notification.VISIBILITY_SECRET)
        if (paused) {
            b.addAction(Notification.Action.Builder(null, L.t("Resume", "আবার চালু"),
                serviceAction(ctx, PrivacyShieldVpnService.ACTION_RESUME, 2)).build())
        } else {
            b.addAction(Notification.Action.Builder(null, L.t("Pause 10 min", "১০ মিনিট বিরতি"),
                serviceAction(ctx, PrivacyShieldVpnService.ACTION_PAUSE, 1)).build())
        }
        return b.build()
    }

    fun updateShield(ctx: Context) {
        if (!PrivacyShieldVpnService.running) return
        try {
            ctx.getSystemService(NotificationManager::class.java).notify(SHIELD_ID, shield(ctx))
        } catch (_: SecurityException) {
        }
    }

    fun scam(ctx: Context, domain: String, pkg: String) {
        val app = appLabel(ctx, pkg)
        val n = Notification.Builder(ctx, CH_ALERTS)
            .setSmallIcon(R.drawable.ic_shield_tile)
            .setContentTitle(L.t("Dangerous site blocked", "বিপজ্জনক সাইট আটকানো হয়েছে"))
            .setContentText(L.t("$domain (from $app) is a known scam or phishing site.",
                "$domain ($app থেকে) একটি পরিচিত প্রতারণা বা ফিশিং সাইট।"))
            .setStyle(Notification.BigTextStyle().bigText(L.t(
                "$domain (opened from $app) is on a public list of scam and phishing sites. PrivacyShield stopped it. Never enter your PIN, OTP or password on a site you reached from a message.",
                "$domain ($app থেকে খোলা হয়েছিল) প্রতারণা ও ফিশিং সাইটের তালিকায় আছে। PrivacyShield এটা আটকে দিয়েছে। মেসেজের লিংক থেকে খোলা কোনো সাইটে কখনো PIN, OTP বা পাসওয়ার্ড দেবেন না।")))
            .setContentIntent(openApp(ctx))
            .setAutoCancel(true)
            .build()
        try {
            ctx.getSystemService(NotificationManager::class.java)
                .notify(SCAM_ID_BASE + (domain.hashCode() and 0xFFF), n)
        } catch (_: SecurityException) {
        }
    }

    fun update(ctx: Context, version: String) {
        val n = Notification.Builder(ctx, CH_UPDATES)
            .setSmallIcon(R.drawable.ic_shield_tile)
            .setContentTitle(L.t("Update available", "নতুন আপডেট এসেছে"))
            .setContentText(L.t("PrivacyShield $version is ready. Tap to open.", "PrivacyShield $version এসেছে। খুলতে চাপুন।"))
            .setContentIntent(openApp(ctx))
            .setAutoCancel(true)
            .build()
        try {
            ctx.getSystemService(NotificationManager::class.java).notify(3, n)
        } catch (_: SecurityException) {
        }
    }

    fun appLabel(ctx: Context, pkg: String): String = when (pkg) {
        "android.system" -> L.t("Android system", "Android সিস্টেম")
        "unknown" -> L.t("Unknown app", "অজানা অ্যাপ")
        else -> try {
            val pm = ctx.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (_: Exception) { pkg }
    }
}
