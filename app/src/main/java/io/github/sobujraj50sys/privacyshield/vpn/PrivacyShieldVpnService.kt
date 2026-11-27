package io.github.sobujraj50sys.privacyshield.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.system.Os
import android.system.OsConstants
import android.system.StructPollfd
import androidx.core.content.ContextCompat
import io.github.sobujraj50sys.privacyshield.data.BankingApps
import io.github.sobujraj50sys.privacyshield.data.Blocklist
import io.github.sobujraj50sys.privacyshield.data.Dns
import io.github.sobujraj50sys.privacyshield.data.DnsQuery
import io.github.sobujraj50sys.privacyshield.data.Prefs
import io.github.sobujraj50sys.privacyshield.data.Stats
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * The on-device shield. Android calls this a "VPN", but only DNS questions
 * enter it: they go to a virtual address inside the phone, trackers get an
 * empty answer and everything else is forwarded to a public DNS resolver.
 * No other traffic passes through, and no server of ours exists.
 */
class PrivacyShieldVpnService : VpnService() {

    companion object {
        const val ACTION_START = "io.github.sobujraj50sys.privacyshield.START"
        const val ACTION_STOP = "io.github.sobujraj50sys.privacyshield.STOP"
        const val ACTION_PAUSE = "io.github.sobujraj50sys.privacyshield.PAUSE"
        const val ACTION_RESUME = "io.github.sobujraj50sys.privacyshield.RESUME"

        private const val TUN_ADDRESS = "10.111.222.1"
        private const val VIRTUAL_DNS = "10.111.222.2"
        private val UPSTREAM = listOf("1.1.1.1", "8.8.8.8")

        @Volatile var running = false
            private set
        @Volatile var alwaysOn = false
            private set
        @Volatile var lockdown = false
            private set
        @Volatile private var instance: PrivacyShieldVpnService? = null

        val paused: Boolean get() = System.currentTimeMillis() < Prefs.pausedUntil

        fun start(ctx: Context) {
            val i = Intent(ctx, PrivacyShieldVpnService::class.java).setAction(ACTION_START)
            ContextCompat.startForegroundService(ctx, i)
        }

        fun stop(ctx: Context) {
            Prefs.wantOn = false
            Prefs.pausedUntil = 0
            instance?.shutdown()
        }

        fun pause(ctx: Context, minutes: Int) {
            Prefs.pausedUntil = System.currentTimeMillis() + minutes * 60_000L
            instance?.onStateChanged()
        }

        fun resume(ctx: Context) {
            Prefs.pausedUntil = 0
            instance?.onStateChanged()
        }

        /** Re-creates the tunnel so excluded / bypassed app changes take effect. */
        fun reload() { instance?.restartTunnel() }
    }

    private var tun: ParcelFileDescriptor? = null
    @Volatile private var loop: Thread? = null
    @Volatile private var stopLoop = false
    private var out: FileOutputStream? = null
    private val outLock = Any()
    private val pool = Executors.newFixedThreadPool(6)
    private val handler = Handler(Looper.getMainLooper())
    private val uidCache = ConcurrentHashMap<Int, String>()
    @Volatile private var connectivity: ConnectivityManager? = null
    private val lastScamAlert = ConcurrentHashMap<String, Long>()

    private val ticker = object : Runnable {
        override fun run() {
            Stats.save()
            Notifications.updateShield(this@PrivacyShieldVpnService)
            ProtectionTileService.refresh(this@PrivacyShieldVpnService)
            if (Prefs.pausedUntil != 0L && !paused) Prefs.pausedUntil = 0
            handler.postDelayed(this, 30_000)
        }
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val pkg = i.data?.schemeSpecificPart ?: return
            if (BankingApps.isBanking(pkg)) restartTunnel()
        }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, packageReceiver, f, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Always become foreground first: Android requires it within seconds.
        val n = Notifications.shield(this)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(Notifications.SHIELD_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(Notifications.SHIELD_ID, n)
        }
        when (intent?.action) {
            ACTION_STOP -> { stop(this); return START_NOT_STICKY }
            ACTION_PAUSE -> pause(this, 10)
            ACTION_RESUME -> resume(this)
            else -> {
                // ACTION_START, or null when Android restarts us / always-on starts us.
                if (prepare(this) != null) { shutdown(); return START_NOT_STICKY }
                Prefs.wantOn = true
                if (tun == null) startTunnel()
            }
        }
        return START_STICKY
    }

    private fun startTunnel() {
        val fd = try { buildTunnel() } catch (e: Exception) { null }
        if (fd == null) { shutdown(); return }
        tun = fd
        out = FileOutputStream(fd.fileDescriptor)
        running = true
        alwaysOn = isAlwaysOn
        lockdown = isLockdownEnabled
        stopLoop = false
        loop = Thread({ readLoop(fd) }, "shield-loop").apply { start() }
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        maybeUpdateLists()
        onStateChanged()
    }

    private fun buildTunnel(): ParcelFileDescriptor? {
        val b = Builder()
            .setSession("PrivacyShield")
            .addAddress(TUN_ADDRESS, 32)
            .addRoute(VIRTUAL_DNS, 32)
            .addDnsServer(VIRTUAL_DNS)
            .setMtu(1500)
            .setBlocking(false)
        b.setMetered(false)
        val excluded = buildSet {
            add(packageName)
            addAll(Prefs.excludedApps)
            addAll(BankingApps.bypassed(this@PrivacyShieldVpnService))
        }
        for (p in excluded) {
            try { b.addDisallowedApplication(p) } catch (_: PackageManager.NameNotFoundException) { }
        }
        b.setConfigureIntent(Notifications.openApp(this))
        return b.establish()
    }

    private fun readLoop(fd: ParcelFileDescriptor) {
        val input = FileInputStream(fd.fileDescriptor)
        val buf = ByteArray(32767)
        val pfd = StructPollfd().apply {
            this.fd = fd.fileDescriptor
            events = OsConstants.POLLIN.toShort()
        }
        while (!stopLoop) {
            try {
                pfd.revents = 0
                val ready = Os.poll(arrayOf(pfd), 1000)
                if (stopLoop) break
                if (ready <= 0) continue
                val n = input.read(buf)
                if (n <= 0) continue
                val q = Dns.parseQuery(buf, n) ?: continue
                pool.execute { handle(q) }
            } catch (e: Exception) {
                if (stopLoop) break
                try { Thread.sleep(50) } catch (_: InterruptedException) { break }
            }
        }
    }

    private fun handle(q: DnsQuery) {
        val pkg = ownerOf(q)
        val reason = if (paused) null else Blocklist.classify(q.name)
        if (reason != null && reason != "user") {
            write(Dns.buildResponsePacket(q, Dns.blockedResponse(q.payload)))
            Stats.record(pkg, q.name, true, reason)
            if (reason == "scam") scamAlert(q.name, pkg)
        } else {
            val answer = forward(q.payload) ?: return
            write(Dns.buildResponsePacket(q, answer))
            Stats.record(pkg, q.name, false, reason ?: "allowed")
        }
    }

    private fun forward(payload: ByteArray): ByteArray? {
        for (server in UPSTREAM) {
            try {
                DatagramSocket().use { s ->
                    protect(s)
                    s.soTimeout = 4000
                    val addr = InetAddress.getByName(server)
                    s.send(DatagramPacket(payload, payload.size, addr, 53))
                    val buf = ByteArray(8192)
                    val p = DatagramPacket(buf, buf.size)
                    s.receive(p)
                    return buf.copyOf(p.length)
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun write(packet: ByteArray) {
        synchronized(outLock) {
            try { out?.write(packet) } catch (_: Exception) { }
        }
    }

    /** Which app asked? Android tells VPN owners the UID behind each connection. */
    private fun ownerOf(q: DnsQuery): String {
        val uid = try {
            val cm = connectivity ?: getSystemService(ConnectivityManager::class.java).also { connectivity = it }
            cm.getConnectionOwnerUid(
                OsConstants.IPPROTO_UDP,
                InetSocketAddress(InetAddress.getByAddress(q.srcIp), q.srcPort),
                InetSocketAddress(InetAddress.getByAddress(q.dstIp), q.dstPort),
            )
        } catch (_: Exception) { -1 }
        if (uid < 0) return "unknown"
        if (uid < 10000) return "android.system"
        return uidCache.getOrPut(uid) {
            packageManager.getPackagesForUid(uid)?.minOrNull() ?: "uid.$uid"
        }
    }

    private fun scamAlert(domain: String, pkg: String) {
        if (!Prefs.scamAlerts) return
        val now = System.currentTimeMillis()
        val last = lastScamAlert[domain] ?: 0L
        if (now - last < 10 * 60_000) return
        lastScamAlert[domain] = now
        handler.post { Notifications.scam(this, domain, pkg) }
    }

    private fun maybeUpdateLists() {
        if (!Blocklist.needsUpdate()) return
        Thread { Blocklist.updateNow() }.apply { isDaemon = true; name = "lists-update" }.start()
    }

    fun onStateChanged() {
        handler.post {
            Notifications.updateShield(this)
            ProtectionTileService.refresh(this)
        }
        if (paused) {
            handler.postDelayed({ onStateChanged() }, (Prefs.pausedUntil - System.currentTimeMillis()).coerceAtLeast(1000) + 500)
        }
    }

    private fun closeTunnel() {
        stopLoop = true
        loop?.let { try { it.join(1500) } catch (_: InterruptedException) { } }
        loop = null
        synchronized(outLock) { out = null }
        try { tun?.close() } catch (_: Exception) { }
        tun = null
    }

    fun restartTunnel() {
        handler.post {
            if (tun == null) return@post
            closeTunnel()
            startTunnel()
        }
    }

    fun shutdown() {
        handler.post {
            handler.removeCallbacksAndMessages(null)
            closeTunnel()
            running = false
            Stats.save()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            ProtectionTileService.refresh(this)
        }
    }

    override fun onRevoke() {
        // The user turned us off in Android settings, or another app took over.
        Prefs.wantOn = false
        shutdown()
    }

    override fun onDestroy() {
        closeTunnel()
        running = false
        instance = null
        try { unregisterReceiver(packageReceiver) } catch (_: Exception) { }
        pool.shutdownNow()
        Stats.save()
        ProtectionTileService.refresh(this)
        super.onDestroy()
    }
}
