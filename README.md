# PrivacyShield

**Apps can't watch what they can't see.**

PrivacyShield is a free, open-source Android app that stops trackers, ads and
scam sites inside your apps — without turning off any permission and without
sending your data to any server. Interface in **English** and **বাংলা**.

## Features (v1.0.0 — Pro Core)

- On-device DNS filter: trackers, ads, scam/phishing and (optional) gambling sites
- Per-app report: which app contacted which company, with an A+–F privacy grade
- Tracker companies shown by name (Meta, Google, ByteDance/TikTok, Microsoft, Unity, AppsFlyer …)
- Banking & MFS auto-bypass: bKash, Nagad, Rocket, Upay, CellFin and bank apps are kept outside the filter automatically
- Quick Settings tile with today's blocked count, 10-minute pause
- Instant English / বাংলা switch
- System health & battery guard (battery optimization, Xiaomi/Realme/Oppo/Vivo/Samsung auto-start, Private DNS, always-on)
- In-app update checker (GitHub Releases)
- App lock (fingerprint / face / PIN), scam-site alerts
- Export report (JSON) and weekly share card

## How it works

Android calls it a "VPN", but only DNS questions enter it. They go to a virtual
address inside the phone (`10.111.222.2`); blocked names get an empty answer and
everything else is forwarded to a public resolver (1.1.1.1, fallback 8.8.8.8).
No other traffic passes through, the IP address and location never change, and
there is no PrivacyShield server.

Strict *Private DNS* (Settings → Network → Private DNS → hostname) bypasses any
such filter; the app warns about it.

## Build

```
./gradlew assembleDebug
```

Requires Android 10 or newer. Every push to `main` builds a debug APK on GitHub
Actions (**Actions** → latest run → *Artifacts*).

## Releases (signed APK)

Every published GitHub release gets a signed APK attached automatically
(`.github/workflows/release.yml`).

One-time setup, in **Settings → Secrets and variables → Actions**, add:

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | the release keystore, base64-encoded |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | `privacyshield` |
| `KEY_PASSWORD` | key password |

To release: **Releases → Draft a new release →** new tag like `v1.0.1` → **Publish**.
After a few minutes `PrivacyShield-v1.0.1.apk` appears on the release page.
Remember to raise `versionCode` / `versionName` in `app/build.gradle.kts` first.
The key itself is never stored in this repository.

## Privacy

No analytics, no ads, no servers. PrivacyShield only downloads the public block
lists once a day and checks GitHub for a newer version; nothing about you or
your apps is ever sent.

## Lists

- Trackers: `app/src/main/assets/blocklist.txt` (one domain per line; subdomains blocked too)
- Ads and gambling: [StevenBlack/hosts](https://github.com/StevenBlack/hosts) (MIT)
- Phishing and malware: [malware-filter](https://gitlab.com/malware-filter) by curben (CC BY-SA 4.0),
  built from OpenPhish, PhishTank and URLhaus data. OpenPhish's community feed is for
  non-commercial use: check this before charging money for the app.
