package io.github.sobujraj50sys.privacyshield.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sobujraj50sys.privacyshield.BuildConfig
import io.github.sobujraj50sys.privacyshield.data.AppStats
import io.github.sobujraj50sys.privacyshield.data.BankingApps
import io.github.sobujraj50sys.privacyshield.data.Blocklist
import io.github.sobujraj50sys.privacyshield.data.Category
import io.github.sobujraj50sys.privacyshield.data.Event
import io.github.sobujraj50sys.privacyshield.data.Grades
import io.github.sobujraj50sys.privacyshield.data.Prefs
import io.github.sobujraj50sys.privacyshield.data.Report
import io.github.sobujraj50sys.privacyshield.data.Stats
import io.github.sobujraj50sys.privacyshield.data.SystemHealth
import io.github.sobujraj50sys.privacyshield.data.TrackerInfo
import io.github.sobujraj50sys.privacyshield.data.UpdateChecker
import io.github.sobujraj50sys.privacyshield.vpn.Notifications
import io.github.sobujraj50sys.privacyshield.vpn.PrivacyShieldVpnService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class Tab { HOME, APPS, ACTIVITY, SETTINGS }

/** Shared state for the update checker. */
object UpdateState {
    var release by mutableStateOf<UpdateChecker.Release?>(null)
    var checking by mutableStateOf(false)
    var checkedOnce by mutableStateOf(false)
    val available: Boolean
        get() = release?.let { UpdateChecker.isNewer(it.version, BuildConfig.VERSION_NAME) } == true
}

private fun n(v: Any) = L.n(v)

@Composable
fun AppRoot(act: MainActivity) {
    @Suppress("UNUSED_VARIABLE") val tick = Ui.tick.intValue
    when {
        act.locked.value -> LockScreen(act)
        !Prefs.onboarded -> Onboarding(act)
        else -> MainScaffold(act)
    }
}

// ---------------------------------------------------------------- lock

@Composable
private fun LockScreen(act: MainActivity) {
    Column(
        Modifier.fillMaxSize().background(C.Bg).padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ShieldLogo(88.dp)
        Gap(20.dp)
        Text(tr("PrivacyShield is locked", "PrivacyShield লক করা আছে"), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Gap(8.dp)
        Text(tr("Only you can see your activity or turn the shield off.", "শুধু আপনিই হিসাব দেখতে বা শিল্ড বন্ধ করতে পারবেন।"),
            color = C.Muted, textAlign = TextAlign.Center)
        Gap(28.dp)
        Button(onClick = { act.unlock() }, colors = ButtonDefaults.buttonColors(containerColor = C.Accent)) {
            Icon(Icons.Default.Lock, null); HGap(8.dp); Text(tr("Unlock", "আনলক করুন"))
        }
    }
}

// ---------------------------------------------------------------- onboarding

@Composable
private fun Onboarding(act: MainActivity) {
    var page by remember { mutableStateOf(0) }
    BackHandler(enabled = page > 0) { page-- }
    Column(
        Modifier.fillMaxSize().background(C.Bg).statusBarsPadding().padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            LanguageToggle()
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when (page) {
                0 -> OnboardPage(
                    title = tr("Apps can't watch what they can't see.", "যা দেখতে পায় না, তা ট্র্যাক করতে পারে না।"),
                    body = tr(
                        "Many apps quietly send what you do to Facebook, Google, TikTok and ad companies. PrivacyShield stops those trackers, so your apps keep working while your data stays with you.",
                        "অনেক অ্যাপ আপনার অজান্তে আপনি কী করছেন তা Facebook, Google, TikTok আর বিজ্ঞাপন কোম্পানিকে পাঠায়। PrivacyShield সেই ট্র্যাকারগুলো আটকে দেয়, অ্যাপ ঠিকমতো চলে, আর আপনার তথ্য আপনার কাছেই থাকে।",
                    ),
                    points = emptyList(),
                )
                1 -> OnboardPage(
                    title = tr("Before you turn it on", "চালু করার আগে জেনে নিন"),
                    body = tr(
                        "Android will now ask to allow a \"VPN connection\". That is only Android's name for a filter inside your phone. A small key icon will show in the status bar while the shield is on.",
                        "এখন Android জিজ্ঞেস করবে \"VPN connection\" চালু করবেন কিনা। এটা আসলে আপনার ফোনের ভেতরের একটা ফিল্টারের জন্য Android-এর দেওয়া নাম। শিল্ড চালু থাকলে স্ট্যাটাস বারে ছোট একটা চাবির চিহ্ন দেখাবে।",
                    ),
                    points = listOf(
                        tr("Everything stays on your phone. No server.", "সব কিছু ফোনেই থাকে। কোনো সার্ভার নেই।"),
                        tr("Your location and IP address do not change.", "আপনার লোকেশন বা IP ঠিকানা বদলায় না।"),
                        tr("bKash, Nagad, Rocket and bank apps keep working.", "বিকাশ, নগদ, রকেট আর ব্যাংক অ্যাপ স্বাভাবিকভাবে চলবে।"),
                        tr("The code is open for everyone on GitHub.", "কোড সবার জন্য GitHub-এ খোলা।"),
                    ),
                )
                else -> OnboardPage(
                    title = tr("Ready", "সব প্রস্তুত"),
                    body = tr(
                        "Tap Turn on. Android will show its permission box once; tap OK there.",
                        "\"চালু করুন\" চাপুন। Android একবার অনুমতির বক্স দেখাবে, সেখানে OK চাপুন।",
                    ),
                    points = emptyList(),
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            repeat(3) { i ->
                Box(
                    Modifier.padding(4.dp).clip(RoundedCornerShape(50))
                        .background(if (i == page) C.Accent else C.CardHigh)
                        .padding(horizontal = if (i == page) 12.dp else 4.dp, vertical = 4.dp)
                )
            }
        }
        Gap(16.dp)
        Button(
            onClick = { if (page < 2) page++ else act.turnOn() },
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = C.Accent),
            contentPadding = PaddingValues(vertical = 16.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(if (page < 2) tr("Continue", "পরবর্তী") else tr("Turn on", "চালু করুন"), style = MaterialTheme.typography.titleMedium)
        }
        if (page == 2) TextButton(onClick = { Prefs.onboarded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(tr("Later", "পরে করব"), color = C.Muted)
        }
    }
}

@Composable
private fun OnboardPage(title: String, body: String, points: List<String>) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        ShieldLogo(104.dp)
        Gap(28.dp)
        Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Gap(14.dp)
        Text(body, style = MaterialTheme.typography.bodyLarge, color = C.Muted, textAlign = TextAlign.Center)
        if (points.isNotEmpty()) {
            Gap(20.dp)
            Panel {
                points.forEach { p ->
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("✓", color = C.Good, fontWeight = FontWeight.Bold)
                        HGap(10.dp)
                        Text(p, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageToggle() {
    Row(Modifier.clip(RoundedCornerShape(50)).background(C.Card).padding(3.dp)) {
        listOf("en" to "English", "bn" to "বাংলা").forEach { (code, label) ->
            val sel = Prefs.language == code
            Text(
                label,
                Modifier.clip(RoundedCornerShape(50))
                    .background(if (sel) C.Accent else Color.Transparent)
                    .clickable { Prefs.language = code }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                color = if (sel) Color.White else C.Muted,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

// ---------------------------------------------------------------- scaffold

@Composable
private fun MainScaffold(act: MainActivity) {
    var tab by remember { mutableStateOf(Tab.HOME) }
    var openPkg by remember { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current

    LaunchedEffect(Unit) {
        if (!UpdateState.checkedOnce && System.currentTimeMillis() - Prefs.lastUpdateCheck > 12L * 3600 * 1000) {
            UpdateState.checkedOnce = true
            val r = withContext(Dispatchers.IO) { UpdateChecker.latest() }
            if (r != null) {
                UpdateState.release = r
                Prefs.lastUpdateCheck = System.currentTimeMillis()
                if (UpdateState.available) Notifications.update(ctx, r.version)
            }
        }
    }

    BackHandler(enabled = openPkg != null || tab != Tab.HOME) {
        if (openPkg != null) openPkg = null else tab = Tab.HOME
    }

    Scaffold(
        containerColor = C.Bg,
        bottomBar = {
            if (openPkg == null) NavigationBar(containerColor = C.Surface) {
                NavItem(tab == Tab.HOME, Icons.Default.Home, tr("Home", "হোম")) { tab = Tab.HOME }
                NavItem(tab == Tab.APPS, Icons.Default.List, tr("Apps", "অ্যাপ")) { tab = Tab.APPS }
                NavItem(tab == Tab.ACTIVITY, Icons.Default.Notifications, tr("Activity", "কার্যকলাপ")) { tab = Tab.ACTIVITY }
                NavItem(tab == Tab.SETTINGS, Icons.Default.Settings, tr("Settings", "সেটিংস")) { tab = Tab.SETTINGS }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            val p = openPkg
            if (p != null) AppDetail(p) { openPkg = null }
            else when (tab) {
                Tab.HOME -> HomeScreen(act) { tab = it }
                Tab.APPS -> AppsScreen { openPkg = it }
                Tab.ACTIVITY -> ActivityScreen { openPkg = it }
                Tab.SETTINGS -> SettingsScreen(act)
            }
        }
    }
}

@Composable
private fun RowScope.NavItem(selected: Boolean, icon: ImageVector, label: String, onClick: () -> Unit) {
    NavigationBarItem(
        selected = selected, onClick = onClick,
        icon = { Icon(icon, null) }, label = { Text(label, maxLines = 1) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Color.White, indicatorColor = C.Accent,
            unselectedIconColor = C.Muted, unselectedTextColor = C.Muted, selectedTextColor = C.Text,
        ),
    )
}

@Composable
private fun ScreenList(content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 24.dp),
        content = content,
    )
}

@Composable
private fun Header(title: String, subtitle: String? = null, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineLarge)
            if (subtitle != null) Text(subtitle, color = C.Muted, style = MaterialTheme.typography.bodyMedium)
        }
        trailing?.invoke()
    }
}

// ---------------------------------------------------------------- home

@Composable
private fun HomeScreen(act: MainActivity, goTo: (Tab) -> Unit) {
    @Suppress("UNUSED_VARIABLE") val tick = Ui.tick.intValue
    val ctx = LocalContext.current
    val running = PrivacyShieldVpnService.running
    val paused = PrivacyShieldVpnService.paused
    val blocked = Stats.todayBlocked()
    val scams = Stats.todayScams()
    val week = Stats.lastDays(7)
    val weekBlocked = week.sumOf { it.second[0] }
    val companies = remember(tick / 5) { Stats.companies().take(5) }
    val batteryOk = remember(tick / 10) { SystemHealth.batteryUnrestricted(ctx) }
    val privateDns = remember(tick / 10) { SystemHealth.privateDnsHost(ctx) }

    ScreenList {
        item {
            Header("PrivacyShield", trailing = { ShieldLogo(34.dp) })
        }
        item {
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ShieldOrb(running, paused) { if (running) act.turnOff() else act.turnOn() }
                Gap(10.dp)
                val left = ((Prefs.pausedUntil - System.currentTimeMillis()) / 60_000 + 1).coerceAtLeast(1)
                Text(
                    when {
                        running && paused -> tr("Paused · ${n(left)} min left", "বিরতি · আর ${n(left)} মিনিট")
                        running -> tr("Shield is on", "শিল্ড চালু আছে")
                        else -> tr("Shield is off", "শিল্ড বন্ধ আছে")
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (running && !paused) C.Text else if (paused) C.Warn else C.Muted,
                )
                Text(
                    if (running) tr("Stays on your phone · No server · Location unchanged",
                        "ফোনেই থাকে · কোনো সার্ভার নেই · লোকেশন বদলায় না")
                    else tr("Tap the shield to turn it on", "চালু করতে শিল্ডে চাপুন"),
                    color = C.Muted, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                )
                if (running) {
                    Gap(12.dp)
                    OutlinedButton(onClick = {
                        if (paused) PrivacyShieldVpnService.resume(ctx) else PrivacyShieldVpnService.pause(ctx, 10)
                        Ui.bump()
                    }) {
                        Text(if (paused) tr("Resume now", "এখনই চালু করুন") else tr("Pause 10 min", "১০ মিনিট বিরতি"), color = C.AccentSoft)
                    }
                }
            }
        }
        if (UpdateState.available) item {
            Gap(8.dp)
            Panel(Modifier.clickable { goTo(Tab.SETTINGS) }) {
                Text(tr("Update available: ${UpdateState.release?.version}", "নতুন আপডেট: ${UpdateState.release?.version}"),
                    style = MaterialTheme.typography.titleMedium, color = C.AccentSoft)
                Text(tr("Open Settings → App updates", "Settings → অ্যাপ আপডেট খুলুন"), color = C.Muted)
            }
        }
        if (running && (privateDns != null || !batteryOk)) item {
            Gap(8.dp)
            Panel(Modifier.clickable { goTo(Tab.SETTINGS) }) {
                Text(tr("Needs attention", "মনোযোগ দরকার"), style = MaterialTheme.typography.titleMedium, color = C.Warn)
                if (privateDns != null) Text(tr("Private DNS is on ($privateDns), so the shield can't see anything. Turn it off or set it to Automatic.",
                    "Private DNS চালু আছে ($privateDns), তাই শিল্ড কিছুই দেখতে পাচ্ছে না। এটা বন্ধ বা Automatic করুন।"), color = C.Muted)
                if (!batteryOk) Text(tr("Battery saver may stop the shield. Fix it in System health.",
                    "ব্যাটারি সেভার শিল্ড বন্ধ করে দিতে পারে। System health থেকে ঠিক করুন।"), color = C.Muted)
            }
        }
        item {
            Gap(12.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(n(blocked), tr("Blocked today", "আজ আটকানো"), C.AccentSoft)
                StatTile(n(scams), tr("Scam sites", "প্রতারণার সাইট"), if (scams > 0) C.Bad else C.Text)
                StatTile(n(String.format(Locale.US, "%.1f", Stats.estimatedMbSaved(blocked))) + " MB", tr("Data saved", "ডেটা বাঁচল"), C.Good)
            }
        }
        item {
            SectionTitle(tr("Last 7 days", "গত ৭ দিন"))
            Panel {
                Text(tr("${n(weekBlocked)} tracking attempts stopped", "${n(weekBlocked)} বার ট্র্যাকিংয়ের চেষ্টা আটকানো হয়েছে"),
                    style = MaterialTheme.typography.titleMedium)
                Gap(12.dp)
                val dayFmt = SimpleDateFormat("EEE", if (LocalBangla.current) Locale("bn") else Locale.US)
                val parse = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                BarChart(week.map { it.second[0] }, week.map { d ->
                    try { dayFmt.format(parse.parse(d.first)!!) } catch (_: Exception) { "" }
                })
            }
        }
        item {
            SectionTitle(tr("Who wanted your data", "কারা আপনার তথ্য চাইছিল"))
            Panel {
                if (companies.isEmpty()) {
                    Text(tr("Nothing yet. Use your phone as usual and check back.", "এখনো কিছু নেই। স্বাভাবিকভাবে ফোন ব্যবহার করুন, পরে দেখুন।"), color = C.Muted)
                } else {
                    val max = companies.first().second.toFloat()
                    companies.forEachIndexed { i, (name, count) ->
                        if (i > 0) Gap(12.dp)
                        Row(Modifier.fillMaxWidth()) {
                            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Text(n(count), color = C.Muted)
                        }
                        Gap(6.dp)
                        ShareBar(count / max)
                    }
                    Gap(12.dp)
                    TextButton(onClick = { goTo(Tab.APPS) }) { Text(tr("See which apps", "কোন অ্যাপগুলো দেখুন"), color = C.AccentSoft) }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- apps

private class AppRow(val pkg: String, val label: String, val stats: AppStats?, val grade: String, val companies: Int)

private fun companiesOf(s: AppStats?): Set<String> =
    s?.domains?.keys?.mapNotNull { TrackerInfo.lookup(it)?.companyKey }?.toSet() ?: emptySet()

private fun gradeOf(s: AppStats?): String {
    if (s == null) return "A+"
    val infos = s.domains.keys.mapNotNull { TrackerInfo.lookup(it) }
    val sensitive = infos.any { it.category == Category.SESSION || it.category == Category.ATTRIBUTION }
    return Grades.grade(infos.map { it.companyKey }.toSet().size, s.blocked, sensitive)
}

@Composable
private fun AppsScreen(open: (String) -> Unit) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showAll by remember { mutableStateOf(false) }
    val tick = Ui.tick.intValue
    val rows by produceState(initialValue = emptyList<AppRow>(), tick / 5, showAll) {
        value = withContext(Dispatchers.IO) {
            val stats = Stats.appsSnapshot()
            val pkgs = LinkedHashSet<String>(stats.keys)
            if (showAll) {
                val pm = ctx.packageManager
                val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                pm.queryIntentActivities(launcher, 0).forEach { pkgs.add(it.activityInfo.packageName) }
            }
            pkgs.remove(ctx.packageName)
            pkgs.map { p ->
                val s = stats[p]
                AppRow(p, Notifications.appLabel(ctx, p), s, gradeOf(s), companiesOf(s).size)
            }.sortedWith(compareByDescending<AppRow> { it.stats?.blocked ?: 0 }.thenBy { it.label.lowercase() })
        }
    }
    val excluded = Prefs.excludedApps
    val bypassed = remember(tick / 10) { BankingApps.bypassed(ctx) }
    val shown = rows.filter { query.isBlank() || it.label.contains(query, true) || it.pkg.contains(query, true) }

    ScreenList {
        item { Header(tr("Apps", "অ্যাপ"), tr("Last 7 days · tap an app for details", "গত ৭ দিন · বিস্তারিত দেখতে অ্যাপে চাপুন")) }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text(tr("Search apps", "অ্যাপ খুঁজুন")) },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = C.Accent, unfocusedBorderColor = C.Line),
            )
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !showAll, onClick = { showAll = false }, label = { Text(tr("Seen by shield", "শিল্ড যেগুলো দেখেছে")) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = C.Accent))
                FilterChip(selected = showAll, onClick = { showAll = true }, label = { Text(tr("All apps", "সব অ্যাপ")) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = C.Accent))
            }
        }
        if (shown.isEmpty()) item {
            Panel { Text(tr("No apps yet. Turn the shield on and use your phone for a while.",
                "এখনো কোনো অ্যাপ নেই। শিল্ড চালু রেখে কিছুক্ষণ ফোন ব্যবহার করুন।"), color = C.Muted) }
        }
        items(shown, key = { it.pkg }) { r ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { open(r.pkg) }.padding(vertical = 10.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIcon(r.pkg, 44.dp)
                HGap(12.dp)
                Column(Modifier.weight(1f)) {
                    Text(r.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val status = when {
                        r.pkg in bypassed -> tr("Banking app · kept outside", "ব্যাংকিং অ্যাপ · ফিল্টারের বাইরে")
                        r.pkg in excluded -> tr("Excluded by you", "আপনি বাদ দিয়েছেন")
                        r.stats == null || r.stats.blocked == 0 -> tr("No trackers blocked", "কোনো ট্র্যাকার আটকানো হয়নি")
                        else -> tr("${n(r.stats.blocked)} blocked · ${n(r.companies)} companies", "${n(r.stats.blocked)} আটকানো · ${n(r.companies)}টি কোম্পানি")
                    }
                    Text(status, color = C.Muted, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                }
                GradeBadge(r.grade)
            }
        }
    }
}

@Composable
private fun AppDetail(pkg: String, back: () -> Unit) {
    val ctx = LocalContext.current
    @Suppress("UNUSED_VARIABLE") val tick = Ui.tick.intValue
    val s = remember(tick / 3) { Stats.appsSnapshot()[pkg] }
    val label = remember(pkg) { Notifications.appLabel(ctx, pkg) }
    val grade = gradeOf(s)
    val isBank = BankingApps.isBanking(pkg)
    val bypassed = isBank && Prefs.bankBypass && pkg !in Prefs.bankOverrides
    val excluded = pkg in Prefs.excludedApps
    val allowed = Prefs.allowedDomains
    val byCompany = remember(s) {
        (s?.domains ?: emptyMap()).entries.groupBy { TrackerInfo.lookup(it.key)?.companyKey ?: "" }
            .mapValues { e -> e.value.sumOf { it.value } }
            .entries.sortedByDescending { it.value }
    }

    ScreenList {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = back) { Icon(Icons.Default.ArrowBack, tr("Back", "ফিরে যান")) }
                Text(tr("App details", "অ্যাপের বিস্তারিত"), style = MaterialTheme.typography.titleLarge)
            }
        }
        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(pkg, 56.dp)
                    HGap(14.dp)
                    Column(Modifier.weight(1f)) {
                        Text(label, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                        Text(pkg, color = C.Muted, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    GradeBadge(grade, 56.dp)
                }
                Gap(14.dp)
                Text(
                    when (grade) {
                        "A+" -> tr("No trackers seen. This app looks clean.", "কোনো ট্র্যাকার দেখা যায়নি। অ্যাপটা পরিষ্কার মনে হচ্ছে।")
                        "A", "B" -> tr("A few trackers, all stopped.", "কিছু ট্র্যাকার আছে, সবগুলো আটকানো হয়েছে।")
                        "C" -> tr("Several companies wanted data from this app.", "এই অ্যাপ থেকে কয়েকটা কোম্পানি তথ্য নিতে চেয়েছিল।")
                        else -> tr("Heavy tracking. Many companies tried to collect data from this app.", "অনেক বেশি ট্র্যাকিং। অনেক কোম্পানি এই অ্যাপ থেকে তথ্য নিতে চেয়েছিল।")
                    },
                    color = C.Muted,
                )
                Gap(10.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(n(s?.blocked ?: 0), tr("Blocked", "আটকানো"), C.AccentSoft)
                    StatTile(n(s?.allowed ?: 0), tr("Allowed", "অনুমোদিত"))
                    StatTile(n(byCompany.count { it.key.isNotEmpty() }), tr("Companies", "কোম্পানি"))
                }
            }
        }
        item {
            SectionTitle(tr("Shield for this app", "এই অ্যাপের জন্য শিল্ড"))
            Panel {
                if (isBank) {
                    SettingSwitch(
                        tr("Keep outside the shield (banking)", "শিল্ডের বাইরে রাখুন (ব্যাংকিং)"),
                        tr("Recommended for payment apps.", "পেমেন্ট অ্যাপের জন্য এটাই ভালো।"),
                        checked = bypassed, enabled = Prefs.bankBypass,
                    ) { keepOut -> Prefs.filterBankApp(pkg, !keepOut); PrivacyShieldVpnService.reload() }
                    Divider()
                }
                SettingSwitch(
                    tr("Exclude this app", "এই অ্যাপ বাদ দিন"),
                    tr("Use if the app stops working. Its trackers will not be blocked.", "অ্যাপ ঠিকমতো না চললে এটা চালু করুন। তখন এর ট্র্যাকার আটকানো হবে না।"),
                    checked = excluded,
                ) { Prefs.excludeApp(pkg, it); PrivacyShieldVpnService.reload() }
            }
        }
        if (byCompany.isNotEmpty()) item {
            SectionTitle(tr("Companies", "কোম্পানি"))
            Panel {
                byCompany.forEachIndexed { i, (key, count) ->
                    if (i > 0) { Gap(10.dp); Divider(); Gap(10.dp) }
                    val c = TrackerInfo.company(key)
                    Row(Modifier.fillMaxWidth()) {
                        Text(c?.name ?: tr("Ad & tracking lists", "বিজ্ঞাপন ও ট্র্যাকিং তালিকা"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text(n(count), color = C.Muted)
                    }
                    if (c != null) Text(tr(c.en, c.bn), color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (s != null && s.domains.isNotEmpty()) {
            item { SectionTitle(tr("Blocked addresses", "আটকানো ঠিকানা")) }
            items(s.domains.entries.sortedByDescending { it.value }.take(100), key = { it.key }) { (d, c) ->
                val isAllowed = d in allowed
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(d, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val info = TrackerInfo.lookup(d)
                        Text("${n(c)}× · " + (info?.let { tr(it.category.en, it.category.bn) } ?: tr("Blocked by list", "তালিকা থেকে আটকানো")),
                            color = C.Muted, style = MaterialTheme.typography.labelMedium)
                    }
                    TextButton(onClick = { Prefs.allowDomain(d, !isAllowed); Blocklist.reloadAllowed() }) {
                        Text(if (isAllowed) tr("Block again", "আবার আটকান") else tr("Allow", "অনুমতি দিন"),
                            color = if (isAllowed) C.Warn else C.AccentSoft)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- activity

@Composable
private fun ActivityScreen(open: (String) -> Unit) {
    val ctx = LocalContext.current
    val tick = Ui.tick.intValue
    var onlyBlocked by remember { mutableStateOf(true) }
    val events = remember(tick / 2, onlyBlocked) {
        Stats.eventsSnapshot().filter { !onlyBlocked || it.blocked }.take(200)
    }
    val hourly = remember(tick / 5) { Stats.hourlySnapshot() }
    val f = remember { SimpleDateFormat("HH:mm", Locale.US) }

    ScreenList {
        item { Header(tr("Activity", "কার্যকলাপ"), tr("What apps tried to contact", "অ্যাপগুলো কোথায় যোগাযোগ করতে চেয়েছে")) }
        item {
            Panel {
                Text(tr("Blocked today by hour", "আজ ঘণ্টা অনুযায়ী আটকানো"), style = MaterialTheme.typography.titleMedium)
                Gap(10.dp)
                BarChart(hourly.toList(), listOf("0", "", "", "", "", "", "6", "", "", "", "", "", "12", "", "", "", "", "", "18", "", "", "", "", "23"),
                    height = 90.dp, highlightLast = false)
                val night = hourly.slice(0..5).sum()
                if (night > 0) {
                    Gap(8.dp)
                    Text(tr("${n(night)} attempts between midnight and 6 am, while you were likely asleep.",
                        "রাত ১২টা থেকে ভোর ৬টার মধ্যে ${n(night)} বার চেষ্টা, যখন সম্ভবত আপনি ঘুমাচ্ছিলেন।"),
                        color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        item {
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = onlyBlocked, onClick = { onlyBlocked = true }, label = { Text(tr("Blocked", "আটকানো")) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = C.Accent))
                FilterChip(selected = !onlyBlocked, onClick = { onlyBlocked = false }, label = { Text(tr("Everything", "সব")) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = C.Accent))
            }
        }
        if (events.isEmpty()) item {
            Panel { Text(tr("Nothing yet.", "এখনো কিছু নেই।"), color = C.Muted) }
        }
        items(events) { e -> EventRow(e, f, Notifications.appLabel(ctx, e.pkg)) { open(e.pkg) } }
    }
}

@Composable
private fun EventRow(e: Event, f: SimpleDateFormat, app: String, onClick: () -> Unit) {
    val color = when {
        e.reason == "scam" -> C.Bad
        e.blocked -> C.AccentSoft
        else -> C.Muted
    }
    val reason = when (e.reason) {
        "scam" -> tr("Scam site", "প্রতারণার সাইট")
        "tracker" -> TrackerInfo.companyName(e.domain) ?: tr("Tracker", "ট্র্যাকার")
        "ads" -> TrackerInfo.companyName(e.domain) ?: tr("Ad", "বিজ্ঞাপন")
        "gambling" -> tr("Gambling", "জুয়া")
        "user" -> tr("Allowed by you", "আপনি অনুমতি দিয়েছেন")
        else -> tr("Allowed", "অনুমোদিত")
    }
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(f.format(Date(e.time)), color = C.Muted, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 10.dp))
        Column(Modifier.weight(1f)) {
            Text(e.domain, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(app, color = C.Muted, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
        Pill(reason, color)
    }
}

// ---------------------------------------------------------------- settings

@Composable
private fun SettingsScreen(act: MainActivity) {
    val ctx = LocalContext.current
    val tick = Ui.tick.intValue
    val scope = rememberCoroutineScope()
    var listsUpdating by remember { mutableStateOf(false) }
    val banks = remember(tick / 10) { BankingApps.installed(ctx) }
    val batteryOk = remember(tick / 3) { SystemHealth.batteryUnrestricted(ctx) }
    val privateDns = remember(tick / 3) { SystemHealth.privateDnsHost(ctx) }
    val hasOem = remember { SystemHealth.hasOemAutoStart(ctx) }
    val counts = remember(tick / 5) { Blocklist.counts() }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    ctx.contentResolver.openOutputStream(uri)?.use { it.write(Report.build(ctx).toByteArray()) }
                    true
                } catch (_: Exception) { false }
            }
            Toast.makeText(ctx, if (ok) L.t("Report saved", "রিপোর্ট সেভ হয়েছে") else L.t("Could not save", "সেভ করা যায়নি"), Toast.LENGTH_SHORT).show()
        }
    }

    fun open(i: Intent) {
        try { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {
            try { ctx.startActivity(SystemHealth.appDetails(ctx)) } catch (_: Exception) { }
        }
    }

    ScreenList {
        item { Header(tr("Settings", "সেটিংস")) }

        item {
            SectionTitle(tr("Language", "ভাষা"))
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("App language", "অ্যাপের ভাষা"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    LanguageToggle()
                }
            }
        }

        item {
            SectionTitle(tr("What to block", "কী আটকাবে"))
            Panel {
                SettingSwitch(tr("Trackers", "ট্র্যাকার"), tr("Analytics and tracking SDKs inside apps (${n(counts["tracker"] ?: 0)})",
                    "অ্যাপের ভেতরের অ্যানালিটিক্স ও ট্র্যাকিং SDK (${n(counts["tracker"] ?: 0)})"), Prefs.blockTrackers) { Prefs.blockTrackers = it }
                Divider()
                SettingSwitch(tr("Ads", "বিজ্ঞাপন"), tr("Saves data and battery (${n(counts["ads"] ?: 0)})",
                    "ডেটা ও ব্যাটারি বাঁচায় (${n(counts["ads"] ?: 0)})"), Prefs.blockAds) { Prefs.blockAds = it }
                Divider()
                SettingSwitch(tr("Scam and phishing sites", "প্রতারণা ও ফিশিং সাইট"), tr("Fake bKash, bank and prize pages (${n(counts["scam"] ?: 0)})",
                    "ভুয়া বিকাশ, ব্যাংক আর পুরস্কারের পেজ (${n(counts["scam"] ?: 0)})"), Prefs.blockScams) { Prefs.blockScams = it }
                Divider()
                SettingSwitch(tr("Alert me about scam sites", "প্রতারণার সাইটে সতর্ক করুন"), null, Prefs.scamAlerts, enabled = Prefs.blockScams) { Prefs.scamAlerts = it }
                Divider()
                SettingSwitch(tr("Gambling sites", "জুয়ার সাইট"), tr("Betting and casino sites (${n(counts["gambling"] ?: 0)})",
                    "বেটিং ও ক্যাসিনো সাইট (${n(counts["gambling"] ?: 0)})"), Prefs.blockGambling) { Prefs.blockGambling = it }
                Divider()
                val updated = if (Prefs.listsUpdatedAt == 0L) tr("never", "এখনো হয়নি")
                else SimpleDateFormat("d MMM, HH:mm", Locale.US).format(Date(Prefs.listsUpdatedAt))
                SettingRow(
                    tr("Update lists now", "এখনই তালিকা আপডেট করুন"),
                    tr("Public lists, updated daily. Last: $updated", "পাবলিক তালিকা, প্রতিদিন আপডেট হয়। শেষবার: $updated"),
                    trailing = if (listsUpdating) "…" else tr("Update", "আপডেট"),
                ) {
                    if (!listsUpdating) {
                        listsUpdating = true
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { Blocklist.updateNow() }
                            listsUpdating = false
                            Toast.makeText(ctx, if (ok) L.t("Lists updated", "তালিকা আপডেট হয়েছে") else L.t("Could not update. Check internet.", "আপডেট হয়নি। ইন্টারনেট দেখুন।"), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }

        item {
            SectionTitle(tr("Banking & mobile money", "ব্যাংকিং ও মোবাইল ব্যাংকিং"))
            Panel {
                SettingSwitch(
                    tr("Keep banking apps outside the shield", "ব্যাংকিং অ্যাপ শিল্ডের বাইরে রাখুন"),
                    tr("bKash, Nagad, Rocket, Upay, CellFin and bank apps are found automatically, so payments never break.",
                        "বিকাশ, নগদ, রকেট, উপায়, সেলফিন আর ব্যাংক অ্যাপ নিজে থেকেই খুঁজে নেয়, তাই লেনদেনে কখনো সমস্যা হবে না।"),
                    Prefs.bankBypass,
                ) { Prefs.bankBypass = it; PrivacyShieldVpnService.reload() }
                if (Prefs.bankBypass) {
                    if (banks.isEmpty()) Text(tr("No banking apps found on this phone.", "এই ফোনে কোনো ব্যাংকিং অ্যাপ পাওয়া যায়নি।"), color = C.Muted)
                    banks.forEach { p ->
                        Divider()
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(p, 32.dp); HGap(10.dp)
                            Text(Notifications.appLabel(ctx, p), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val out = p !in Prefs.bankOverrides
                            Pill(if (out) tr("Outside", "বাইরে") else tr("Filtered", "ফিল্টারে"), if (out) C.Good else C.Warn,
                                Modifier.clickable { Prefs.filterBankApp(p, out); PrivacyShieldVpnService.reload() })
                        }
                    }
                }
            }
        }

        item {
            SectionTitle(tr("System health & battery guard", "সিস্টেম হেলথ ও ব্যাটারি গার্ড"))
            Panel {
                SettingRow(
                    tr("Battery: unrestricted", "ব্যাটারি: আনরেস্ট্রিক্টেড"),
                    if (batteryOk) tr("Android will not stop the shield.", "Android শিল্ড বন্ধ করবে না।")
                    else tr("Battery saver can stop the shield in the background.", "ব্যাটারি সেভার ব্যাকগ্রাউন্ডে শিল্ড বন্ধ করে দিতে পারে।"),
                    trailing = if (batteryOk) "✓" else tr("Fix", "ঠিক করুন"),
                    trailingColor = if (batteryOk) C.Good else C.Warn,
                ) { if (!batteryOk) open(SystemHealth.batteryIntent(ctx)) }
                Divider()
                SettingRow(
                    tr("Auto-start after restart", "রিস্টার্টের পর নিজে চালু"),
                    if (hasOem) tr("Your phone (${SystemHealth.brand}) has its own auto-start switch. Turn it on for PrivacyShield.",
                        "আপনার ফোনে (${SystemHealth.brand}) আলাদা Auto-start সুইচ আছে। PrivacyShield-এর জন্য সেটা চালু করুন।")
                    else tr("PrivacyShield turns itself back on after a restart.", "রিস্টার্টের পর PrivacyShield নিজেই আবার চালু হয়।"),
                    trailing = if (hasOem) tr("Open", "খুলুন") else "✓",
                    trailingColor = if (hasOem) C.AccentSoft else C.Good,
                ) { if (hasOem) open(SystemHealth.autoStartIntent(ctx)) }
                Divider()
                SettingRow(
                    tr("Always-on shield", "সবসময় চালু শিল্ড"),
                    if (SystemHealth.alwaysOn) tr("On. Android keeps the shield running.", "চালু। Android নিজেই শিল্ড চালু রাখে।")
                    else tr("Optional: in Android settings tap the ⚙ next to PrivacyShield and turn on \"Always-on\". Do not turn on \"Block connections without VPN\".",
                        "ঐচ্ছিক: Android সেটিংসে PrivacyShield-এর পাশের ⚙ চেপে \"Always-on\" চালু করুন। \"Block connections without VPN\" চালু করবেন না।"),
                    trailing = if (SystemHealth.alwaysOn) "✓" else tr("Open", "খুলুন"),
                    trailingColor = if (SystemHealth.alwaysOn) C.Good else C.AccentSoft,
                ) { open(SystemHealth.vpnSettings()) }
                if (SystemHealth.lockdown) {
                    Text(tr("\"Block connections without VPN\" is on. Excluded and banking apps may lose internet. Turn it off in Android settings.",
                        "\"Block connections without VPN\" চালু আছে। বাদ দেওয়া ও ব্যাংকিং অ্যাপে ইন্টারনেট না-ও চলতে পারে। Android সেটিংস থেকে এটা বন্ধ করুন।"), color = C.Warn)
                }
                Divider()
                SettingRow(
                    tr("Private DNS", "Private DNS"),
                    if (privateDns == null) tr("Off or Automatic. Good.", "বন্ধ বা Automatic। ঠিক আছে।")
                    else tr("Set to $privateDns. The shield can't see anything while this is on.", "$privateDns সেট করা আছে। এটা চালু থাকলে শিল্ড কিছু দেখতে পায় না।"),
                    trailing = if (privateDns == null) "✓" else tr("Fix", "ঠিক করুন"),
                    trailingColor = if (privateDns == null) C.Good else C.Bad,
                ) { if (privateDns != null) open(SystemHealth.privateDnsSettings()) }
            }
        }

        item {
            SectionTitle(tr("Security", "নিরাপত্তা"))
            Panel {
                SettingSwitch(
                    tr("App lock", "অ্যাপ লক"),
                    tr("Ask for fingerprint, face or PIN to open PrivacyShield.", "PrivacyShield খুলতে ফিঙ্গারপ্রিন্ট, ফেস বা PIN লাগবে।"),
                    Prefs.appLock,
                ) { on ->
                    if (on && !act.deviceSecure()) {
                        Toast.makeText(ctx, L.t("Set a screen lock on your phone first.", "আগে ফোনে স্ক্রিন লক সেট করুন।"), Toast.LENGTH_LONG).show()
                    } else {
                        act.authenticate { Prefs.appLock = on }
                    }
                }
            }
        }

        item {
            SectionTitle(tr("Your data", "আপনার তথ্য"))
            Panel {
                SettingRow(tr("Export report", "Export report"),
                    tr("Daily, hourly, per-app and per-address counts in one file.", "দিন, ঘণ্টা, অ্যাপ আর ঠিকানা অনুযায়ী পুরো হিসাব একটা ফাইলে।"),
                    trailing = tr("Save", "সেভ")) { exportLauncher.launch(Report.fileName()) }
                Divider()
                SettingRow(tr("Share weekly card", "সাপ্তাহিক কার্ড শেয়ার"),
                    tr("A picture of this week's result for friends.", "এই সপ্তাহের ফল নিয়ে বন্ধুদের জন্য একটা ছবি।"),
                    trailing = tr("Share", "শেয়ার")) { ShareCard.share(ctx) }
                Divider()
                val allowed = Prefs.allowedDomains
                SettingRow(tr("Allowed addresses", "অনুমতি দেওয়া ঠিকানা"),
                    if (allowed.isEmpty()) tr("None", "কিছু নেই") else allowed.sorted().joinToString(", "),
                    trailing = if (allowed.isEmpty()) null else tr("Clear", "মুছুন")) {
                    if (allowed.isNotEmpty()) { Prefs.allowedDomains = emptySet(); Blocklist.reloadAllowed() }
                }
                Divider()
                SettingRow(tr("Clear statistics", "হিসাব মুছে ফেলুন"), null, trailing = tr("Clear", "মুছুন"), trailingColor = C.Bad) {
                    Stats.clear(); Ui.bump()
                }
            }
        }

        item {
            SectionTitle(tr("App updates (GitHub)", "অ্যাপ আপডেট (GitHub)"))
            Panel {
                val r = UpdateState.release
                Text(tr("Installed: ${BuildConfig.VERSION_NAME}", "ইনস্টল আছে: ${BuildConfig.VERSION_NAME}"), style = MaterialTheme.typography.titleMedium)
                Gap(4.dp)
                Text(
                    when {
                        UpdateState.checking -> tr("Checking…", "চেক করা হচ্ছে…")
                        r == null -> tr("Tap Check to look for a new version.", "নতুন ভার্সন খুঁজতে Check চাপুন।")
                        UpdateState.available -> tr("New version ${r.version} is ready.", "নতুন ভার্সন ${r.version} এসেছে।")
                        else -> tr("You have the latest version.", "আপনার কাছে সর্বশেষ ভার্সন আছে।")
                    },
                    color = if (UpdateState.available) C.AccentSoft else C.Muted,
                )
                if (UpdateState.available && r != null && r.notes.isNotBlank()) {
                    Gap(6.dp)
                    Text(r.notes.take(600), color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                }
                Gap(10.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = {
                        if (!UpdateState.checking) {
                            UpdateState.checking = true
                            scope.launch {
                                val res = withContext(Dispatchers.IO) { UpdateChecker.latest() }
                                UpdateState.checking = false
                                if (res != null) { UpdateState.release = res; Prefs.lastUpdateCheck = System.currentTimeMillis() }
                                else Toast.makeText(ctx, L.t("Could not reach GitHub.", "GitHub-এ পৌঁছানো যায়নি।"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) { Text(tr("Check", "Check"), color = C.AccentSoft) }
                    if (UpdateState.available && r != null) {
                        Button(onClick = { open(Intent(Intent.ACTION_VIEW, Uri.parse(r.apkUrl ?: r.pageUrl))) },
                            colors = ButtonDefaults.buttonColors(containerColor = C.Accent)) {
                            Text(tr("Download APK", "APK ডাউনলোড"))
                        }
                    }
                }
            }
        }

        item {
            SectionTitle(tr("About", "সম্পর্কে"))
            Panel {
                Text("PrivacyShield ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
                Gap(6.dp)
                Text(tr(
                    "No analytics, no ads, no servers. The only things PrivacyShield downloads are public block lists (once a day) and the latest version number from GitHub. Nothing about you or your apps is ever sent.",
                    "কোনো অ্যানালিটিক্স নেই, বিজ্ঞাপন নেই, সার্ভার নেই। PrivacyShield শুধু পাবলিক ব্লক তালিকা (দিনে একবার) আর GitHub থেকে নতুন ভার্সনের নম্বর নামায়। আপনার বা আপনার অ্যাপের কোনো তথ্য কোথাও পাঠানো হয় না।"),
                    color = C.Muted, style = MaterialTheme.typography.bodyMedium)
                Gap(8.dp)
                Text(tr("Lists: StevenBlack/hosts (MIT), malware-filter by curben (CC BY-SA 4.0).",
                    "তালিকা: StevenBlack/hosts (MIT), curben-এর malware-filter (CC BY-SA 4.0)।"),
                    color = C.Muted, style = MaterialTheme.typography.labelMedium)
                Gap(8.dp)
                TextButton(onClick = { open(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${UpdateChecker.REPO}"))) }) {
                    Text("github.com/${UpdateChecker.REPO}", color = C.AccentSoft)
                }
            }
        }
    }
}
