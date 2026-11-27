package io.github.sobujraj50sys.privacyshield.ui

import android.Manifest
import android.app.KeyguardManager
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import io.github.sobujraj50sys.privacyshield.data.Prefs
import io.github.sobujraj50sys.privacyshield.vpn.PrivacyShieldVpnService
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    /** True while the app lock screen must be shown. */
    val locked = mutableStateOf(false)

    private val vpnPermission = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == RESULT_OK) {
            PrivacyShieldVpnService.start(this)
            Prefs.onboarded = true
        } else {
            Toast.makeText(this, L.t("Permission is needed to turn the shield on.",
                "শিল্ড চালু করতে অনুমতি দরকার।"), Toast.LENGTH_LONG).show()
        }
        Ui.bump()
    }

    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        askVpnPermission()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (!listenerAdded) {
            listenerAdded = true
            Prefs.onChange { runOnUiThread { Ui.bump() } }
        }
        locked.value = Prefs.appLock
        setContent {
            LaunchedEffect(Unit) {
                while (true) { delay(1000); Ui.bump() }
            }
            val tick = Ui.tick.intValue
            CompositionLocalProvider(LocalBangla provides (tick >= 0 && Prefs.bangla)) {
                PrivacyShieldTheme {
                    AppRoot(this@MainActivity)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (locked.value) unlock()
    }

    override fun onStop() {
        super.onStop()
        if (Prefs.appLock && !isChangingConfigurations) locked.value = true
    }

    /** Turn on: notifications permission (Android 13+), then Android's own permission dialog. */
    fun turnOn() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            askVpnPermission()
        }
    }

    private fun askVpnPermission() {
        val i = VpnService.prepare(this)
        if (i == null) {
            PrivacyShieldVpnService.start(this)
            Prefs.onboarded = true
            Ui.bump()
        } else {
            try { vpnPermission.launch(i) } catch (_: Exception) { }
        }
    }

    fun turnOff() {
        PrivacyShieldVpnService.stop(this)
        Ui.bump()
    }

    fun deviceSecure(): Boolean = getSystemService(KeyguardManager::class.java).isDeviceSecure

    /** Shows the fingerprint / face / PIN prompt. */
    fun authenticate(onSuccess: () -> Unit) {
        if (!deviceSecure()) { onSuccess(); return }
        val b = BiometricPrompt.Builder(this)
            .setTitle(L.t("Unlock PrivacyShield", "PrivacyShield আনলক করুন"))
            .setSubtitle(L.t("Confirm it's you", "নিশ্চিত করুন এটা আপনি"))
        if (Build.VERSION.SDK_INT >= 30) {
            b.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            @Suppress("DEPRECATION")
            b.setDeviceCredentialAllowed(true)
        }
        try {
            b.build().authenticate(CancellationSignal(), mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }
            })
        } catch (_: Exception) {
            onSuccess()
        }
    }

    fun unlock() {
        authenticate { locked.value = false }
    }

    companion object {
        private var listenerAdded = false
    }
}
