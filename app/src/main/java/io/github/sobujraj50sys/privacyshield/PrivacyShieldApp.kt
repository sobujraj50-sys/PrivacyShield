package io.github.sobujraj50sys.privacyshield

import android.app.Application
import io.github.sobujraj50sys.privacyshield.data.Blocklist
import io.github.sobujraj50sys.privacyshield.data.CrashLog
import io.github.sobujraj50sys.privacyshield.data.Prefs
import io.github.sobujraj50sys.privacyshield.data.Stats
import io.github.sobujraj50sys.privacyshield.vpn.Notifications

class PrivacyShieldApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        Prefs.init(this)
        Stats.init(this)
        Blocklist.init(this)
        Notifications.createChannels(this)
    }
}
