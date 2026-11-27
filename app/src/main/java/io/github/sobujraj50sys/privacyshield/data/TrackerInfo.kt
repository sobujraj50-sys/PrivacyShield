package io.github.sobujraj50sys.privacyshield.data

enum class Category(val en: String, val bn: String) {
    ADS("Advertising", "বিজ্ঞাপন"),
    ANALYTICS("Analytics", "অ্যানালিটিক্স"),
    ATTRIBUTION("Install tracking", "ইনস্টল ট্র্যাকিং"),
    SOCIAL("Social tracking", "সোশ্যাল ট্র্যাকিং"),
    SESSION("Screen recording", "স্ক্রিন রেকর্ডিং"),
    SCAM("Dangerous site", "বিপজ্জনক সাইট"),
    OTHER("Tracker", "ট্র্যাকার"),
}

class Company(val name: String, val en: String, val bn: String)

/** Maps tracker domains to the company that receives the data. Offline, no server. */
object TrackerInfo {
    private val companies = mapOf(
        "Google" to Company("Google",
            "Ads and app analytics (AdMob, Firebase Analytics). Builds an ad profile from your app use.",
            "বিজ্ঞাপন ও অ্যাপ অ্যানালিটিক্স (AdMob, Firebase)। আপনার অ্যাপ ব্যবহার থেকে বিজ্ঞাপনের প্রোফাইল তৈরি করে।"),
        "Meta" to Company("Meta (Facebook)",
            "Facebook ads SDK and pixel. Links what you do in other apps to your Facebook profile.",
            "Facebook-এর বিজ্ঞাপন SDK ও পিক্সেল। অন্য অ্যাপে আপনি কী করছেন তা Facebook প্রোফাইলের সাথে মেলায়।"),
        "ByteDance" to Company("ByteDance (TikTok)",
            "TikTok analytics and Pangle ad network.",
            "TikTok অ্যানালিটিক্স ও Pangle বিজ্ঞাপন নেটওয়ার্ক।"),
        "Microsoft" to Company("Microsoft",
            "Clarity screen recording, Bing ads and App Center analytics.",
            "Clarity স্ক্রিন রেকর্ডিং, Bing বিজ্ঞাপন ও App Center অ্যানালিটিক্স।"),
        "Amazon" to Company("Amazon", "Amazon ad system.", "Amazon-এর বিজ্ঞাপন ব্যবস্থা।"),
        "X" to Company("X (Twitter)", "X/Twitter ads and conversion tracking.", "X/Twitter বিজ্ঞাপন ও কনভার্শন ট্র্যাকিং।"),
        "Yandex" to Company("Yandex", "AppMetrica analytics and Yandex ads.", "AppMetrica অ্যানালিটিক্স ও Yandex বিজ্ঞাপন।"),
        "Unity" to Company("Unity", "Unity Ads, mostly inside games.", "Unity Ads, বেশিরভাগ গেমের ভেতরে।"),
        "AppLovin" to Company("AppLovin", "Mobile ad network and ad mediation.", "মোবাইল বিজ্ঞাপন নেটওয়ার্ক।"),
        "ironSource" to Company("ironSource", "Ad network, mostly in games.", "বিজ্ঞাপন নেটওয়ার্ক, বেশিরভাগ গেমে।"),
        "AppsFlyer" to Company("AppsFlyer", "Tracks which ad made you install an app, and what you do after.", "কোন বিজ্ঞাপন দেখে অ্যাপ ইনস্টল করলেন আর পরে কী করলেন, তা ট্র্যাক করে।"),
        "Adjust" to Company("Adjust", "Install and in-app event tracking.", "ইনস্টল ও অ্যাপের ভেতরের কাজ ট্র্যাকিং।"),
        "Branch" to Company("Branch", "Deep link and install tracking.", "ডিপ লিংক ও ইনস্টল ট্র্যাকিং।"),
        "Mixpanel" to Company("Mixpanel", "Product analytics: every tap and screen.", "প্রোডাক্ট অ্যানালিটিক্স: প্রতিটা ট্যাপ ও স্ক্রিন।"),
        "Amplitude" to Company("Amplitude", "Product analytics.", "প্রোডাক্ট অ্যানালিটিক্স।"),
        "Segment" to Company("Segment (Twilio)", "Collects app events and forwards them to many other services.", "অ্যাপের তথ্য জমা করে অনেক সার্ভিসে পাঠায়।"),
        "CleverTap" to Company("CleverTap", "User engagement analytics.", "ব্যবহারকারী আচরণ বিশ্লেষণ।"),
        "MoEngage" to Company("MoEngage", "User engagement analytics.", "ব্যবহারকারী আচরণ বিশ্লেষণ।"),
        "WebEngage" to Company("WebEngage", "User engagement analytics.", "ব্যবহারকারী আচরণ বিশ্লেষণ।"),
        "Hotjar" to Company("Hotjar", "Records taps and scrolling.", "ট্যাপ ও স্ক্রল রেকর্ড করে।"),
        "Smartlook" to Company("Smartlook", "Session recording.", "সেশন রেকর্ডিং।"),
        "UXCam" to Company("UXCam", "Session recording.", "সেশন রেকর্ডিং।"),
        "Kochava" to Company("Kochava", "Install tracking.", "ইনস্টল ট্র্যাকিং।"),
        "Singular" to Company("Singular", "Install tracking.", "ইনস্টল ট্র্যাকিং।"),
        "mParticle" to Company("mParticle", "Customer data platform.", "গ্রাহক ডেটা প্ল্যাটফর্ম।"),
        "Flurry" to Company("Flurry (Yahoo)", "App analytics.", "অ্যাপ অ্যানালিটিক্স।"),
        "Vungle" to Company("Liftoff / Vungle", "Video ad network.", "ভিডিও বিজ্ঞাপন নেটওয়ার্ক।"),
        "Chartboost" to Company("Chartboost", "Game ad network.", "গেম বিজ্ঞাপন নেটওয়ার্ক।"),
        "InMobi" to Company("InMobi", "Mobile ad network.", "মোবাইল বিজ্ঞাপন নেটওয়ার্ক।"),
        "Mintegral" to Company("Mintegral", "Mobile ad network.", "মোবাইল বিজ্ঞাপন নেটওয়ার্ক।"),
        "Start.io" to Company("Start.io", "Mobile ad network.", "মোবাইল বিজ্ঞাপন নেটওয়ার্ক।"),
        "Criteo" to Company("Criteo", "Retargeting ads that follow you around.", "যে বিজ্ঞাপন আপনাকে সব জায়গায় অনুসরণ করে।"),
        "Taboola" to Company("Taboola / Outbrain", "Sponsored content ads.", "স্পনসরড কনটেন্ট বিজ্ঞাপন।"),
        "Other ad networks" to Company("Other ad networks", "Ad exchanges that trade your ad profile.", "বিজ্ঞাপন এক্সচেঞ্জ, আপনার প্রোফাইল কেনাবেচা করে।"),
    )

    private class Rule(val company: String, val category: Category)

    private val rules: Map<String, Rule> = buildMap {
        fun r(c: String, cat: Category, vararg ds: String) = ds.forEach { put(it, Rule(c, cat)) }
        r("Google", Category.ADS, "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "adservice.google.com", "admob.com", "googletagservices.com")
        r("Google", Category.ANALYTICS, "google-analytics.com", "app-measurement.com",
            "firebaselogging-pa.googleapis.com", "googletagmanager.com", "crashlytics.com",
            "firebase-settings.crashlytics.com")
        r("Meta", Category.SOCIAL, "an.facebook.com", "connect.facebook.net", "pixel.facebook.com")
        r("ByteDance", Category.ANALYTICS, "analytics.tiktok.com", "analytics-sg.tiktok.com", "tiktokv.com")
        r("ByteDance", Category.ADS, "ads.tiktok.com", "pangleglobal.com", "pangle.io", "bytedance.com")
        r("Microsoft", Category.SESSION, "clarity.ms")
        r("Microsoft", Category.ADS, "bat.bing.com")
        r("Microsoft", Category.ANALYTICS, "appcenter.ms", "vortex.data.microsoft.com")
        r("Amazon", Category.ADS, "amazon-adsystem.com")
        r("X", Category.ADS, "ads-api.twitter.com", "analytics.twitter.com", "static.ads-twitter.com")
        r("Yandex", Category.ANALYTICS, "appmetrica.yandex.net", "startup.mobile.yandex.net")
        r("Yandex", Category.ADS, "yandexadexchange.net", "ads.mobile.yandex.net")
        r("Unity", Category.ADS, "unityads.unity3d.com", "ads.unity3d.com")
        r("AppLovin", Category.ADS, "applovin.com", "applvn.com")
        r("ironSource", Category.ADS, "ironsrc.com", "ironsrc.mobi", "supersonicads.com")
        r("AppsFlyer", Category.ATTRIBUTION, "appsflyer.com", "appsflyersdk.com")
        r("Adjust", Category.ATTRIBUTION, "adjust.com", "adjust.net.in")
        r("Branch", Category.ATTRIBUTION, "branch.io")
        r("Kochava", Category.ATTRIBUTION, "kochava.com")
        r("Singular", Category.ATTRIBUTION, "singular.net")
        r("Mixpanel", Category.ANALYTICS, "mixpanel.com")
        r("Amplitude", Category.ANALYTICS, "amplitude.com")
        r("Segment", Category.ANALYTICS, "segment.io", "segment.com")
        r("mParticle", Category.ANALYTICS, "mparticle.com")
        r("Flurry", Category.ANALYTICS, "flurry.com")
        r("CleverTap", Category.ANALYTICS, "clevertap-prod.com", "wzrkt.com")
        r("MoEngage", Category.ANALYTICS, "moengage.com")
        r("WebEngage", Category.ANALYTICS, "webengage.com")
        r("Hotjar", Category.SESSION, "hotjar.com", "hotjar.io")
        r("Smartlook", Category.SESSION, "smartlook.com")
        r("UXCam", Category.SESSION, "uxcam.com")
        r("Vungle", Category.ADS, "vungle.com", "liftoff.io")
        r("Chartboost", Category.ADS, "chartboost.com")
        r("InMobi", Category.ADS, "inmobi.com")
        r("Mintegral", Category.ADS, "mintegral.com", "mintegral.net", "rayjump.com")
        r("Start.io", Category.ADS, "startapp.com", "start.io")
        r("Criteo", Category.ADS, "criteo.com", "criteo.net")
        r("Taboola", Category.ADS, "taboola.com", "outbrain.com")
        r("Other ad networks", Category.ADS, "adcolony.com", "smaato.net", "fyber.com", "inner-active.mobi",
            "tapjoy.com", "tapjoyads.com", "mopub.com", "bidmachine.io", "adnxs.com", "pubmatic.com",
            "rubiconproject.com", "openx.net", "moatads.com", "scorecardresearch.com", "quantserve.com",
            "adsrvr.org", "bidswitch.net", "casalemedia.com", "media.net", "yieldmo.com", "3lift.com",
            "sharethrough.com", "teads.tv")
    }

    class Info(val companyKey: String, val company: Company, val category: Category)

    fun lookup(domain: String): Info? {
        var d = domain.lowercase().trimEnd('.')
        while (true) {
            rules[d]?.let { r -> return Info(r.company, companies.getValue(r.company), r.category) }
            val dot = d.indexOf('.')
            if (dot < 0) return null
            d = d.substring(dot + 1)
        }
    }

    /** Company display name for a blocked domain ("Unknown" lists fall back to the domain). */
    fun companyName(domain: String): String? = lookup(domain)?.company?.name

    fun company(key: String): Company? = companies[key]

    val ruleCount: Int get() = rules.size
}
