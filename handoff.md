# Handoff — PrivacyShield

_Last updated: 2026-11-27 (Asia/Dhaka)_

## What it is

**PrivacyShield**: open-source, on-device Android tracker / ad / scam blocker (Kotlin + Jetpack Compose).
Tagline: _"Apps can't watch what they can't see."_ Successor of "Unseen" (fresh project, new package, new key).

- Owner speaks Bengali; app has an instant English / বাংলা switch (`tr("en", "bn")` everywhere).
- Repo: `https://github.com/sobujraj50-sys/PrivacyShield`
- `applicationId`: `io.github.sobujraj50sys.privacyshield` (debug builds add `.debug`)
- Version: `versionCode = 1`, `versionName = "1.0.0"` (Pro Core)
- minSdk 29, target/compile 35. AGP 8.9.1, Kotlin 2.1.0, Gradle 8.14.3, Compose BOM 2024.12.01.
- Signing: PKCS12 `privacyshield-release.jks`, alias `privacyshield`, RSA 4096, 100 years.
  Lives only in `PrivacyShield-signing-key.zip` (owner's backup) + 4 GitHub secrets.
- Product decisions kept from Unseen: never show the word "VPN" in the UI except in the
  pre-permission explanation; no "Lite mode"/Private DNS mode; quiet notification.

## Code map (`app/src/main/java/io/github/sobujraj50sys/privacyshield/`)

- `PrivacyShieldApp.kt` – init CrashLog, Prefs, Stats, Blocklist, notification channels.
- `vpn/PrivacyShieldVpnService.kt` – DNS-only tunnel (tun `10.111.222.1/32`, DNS `10.111.222.2`),
  poll()-based read loop, forwards to 1.1.1.1 / 8.8.8.8 via protected sockets,
  per-app attribution with `ConnectivityManager.getConnectionOwnerUid()`,
  excluded apps + banking bypass via `addDisallowedApplication`, pause, scam alerts,
  package-added receiver (auto-bypass new banking apps), daily list update.
- `vpn/ProtectionTileService.kt` – QS tile, subtitle "On · N blocked", tap = pause/resume/start.
- `vpn/BootReceiver.kt` – restore after boot / app update. `vpn/Notifications.kt` – channels + notifications.
- `data/Dns.kt` – IPv4/UDP/DNS parse + blocked answers (0.0.0.0 / :: / NXDOMAIN). Unit tested.
- `data/DomainSet.kt` – suffix-matching set + hosts parser. `data/Blocklist.kt` – lists & classify().
- `data/TrackerInfo.kt` – ~100 tracker suffixes → company + category + bilingual blurb.
- `data/Grades.kt` – A+…F. `data/Stats.kt` – local JSON stats (30 days, hourly, per-app 7 days, 600 events).
- `data/BankingApps.kt` – known IDs + package keywords. `data/SystemHealth.kt` – battery, OEM auto-start, Private DNS.
- `data/UpdateChecker.kt` – GitHub releases/latest. `data/Report.kt` – Export report JSON. `data/CrashLog.kt`.
- `ui/` – `MainActivity` (permissions, app lock with framework BiometricPrompt), `Screens.kt`
  (onboarding, Home, Apps, App detail, Activity, Settings), `Components.kt`, `Theme.kt`, `Strings.kt`, `ShareCard.kt`.

## Status

- v1.0.0 written in one pass; not compiled locally (no Android SDK in the build sandbox).
  Pure-Kotlin logic (Dns, DomainSet, TrackerInfo, Grades) was compiled and checked.
  First real compile happens on GitHub Actions — fix any errors from the log.

## Ideas parked for later (owner's own list)

- Show data saved in taka using the user's data-pack price; onboarding "they profit, you pay";
  per-company "how it earns from your data" card. Keep the tone non-attacking.
- Go beyond DNS blocking for trackers that slip past.
