package com.appchecker.bangla

object PermissionCatalog {
    data class Meta(val titleBn: String, val descBn: String, val severity: PermissionSeverity)

    private val map = mapOf(
        "android.permission.READ_SMS" to Meta("SMS পড়া", "ব্যক্তিগত মেসেজ ও OTP পড়তে পারে।", PermissionSeverity.HIGH),
        "android.permission.RECEIVE_SMS" to Meta("SMS গ্রহণ", "নতুন মেসেজ ও ভেরিফিকেশন কোড দেখতে পারে।", PermissionSeverity.HIGH),
        "android.permission.SEND_SMS" to Meta("SMS পাঠানো", "আপনার অজান্তেই টাকা কেটে SMS পাঠাতে পারে।", PermissionSeverity.HIGH),
        "android.permission.READ_CALL_LOG" to Meta("কল লগ পড়া", "কার সাথে কখন কথা হয়েছে তা দেখতে পারে।", PermissionSeverity.HIGH),
        "android.permission.CALL_PHONE" to Meta("সরাসরি কল", "অনুমতি ছাড়া কল করতে পারে।", PermissionSeverity.HIGH),
        "android.permission.READ_CONTACTS" to Meta("কন্টাক্টস পড়া", "সেভ করা সব নাম্বার সংগ্রহ করতে পারে।", PermissionSeverity.HIGH),
        "android.permission.RECORD_AUDIO" to Meta("মাইক্রোফোন", "কথা ও শব্দ রেকর্ড করতে পারে।", PermissionSeverity.HIGH),
        "android.permission.CAMERA" to Meta("ক্যামেরা", "ছবি ও ভিডিও তুলতে পারে।", PermissionSeverity.HIGH),
        "android.permission.ACCESS_FINE_LOCATION" to Meta("নিখুঁত GPS লোকেশন", "আপনার সঠিক অবস্থান ট্র্যাক করতে পারে।", PermissionSeverity.HIGH),
        "android.permission.ACCESS_BACKGROUND_LOCATION" to Meta("ব্যাকগ্রাউন্ড লোকেশন", "অ্যাপ বন্ধ থাকলেও লোকেশন ট্র্যাক করে।", PermissionSeverity.HIGH),
        "android.permission.SYSTEM_ALERT_WINDOW" to Meta("Overlay ডিসপ্লে", "অন্য অ্যাপের ওপর ভুয়া স্ক্রিন দেখাতে পারে।", PermissionSeverity.HIGH),
        "android.permission.REQUEST_INSTALL_PACKAGES" to Meta("অন্য APK ইনস্টল", "অজানা ক্ষতিকর অ্যাপ ইনস্টল করতে পারে।", PermissionSeverity.HIGH),
        "android.permission.BIND_ACCESSIBILITY_SERVICE" to Meta("Accessibility সার্ভিস", "স্ক্রিনের সব লেখা পড়া ও ক্লিক করতে পারে।", PermissionSeverity.HIGH),
        "android.permission.BIND_DEVICE_ADMIN" to Meta("Device Admin", "আনইনস্টল বন্ধ বা ফোন লক করতে পারে।", PermissionSeverity.HIGH),
        "android.permission.MANAGE_EXTERNAL_STORAGE" to Meta("সম্পূর্ণ ফাইল অ্যাক্সেস", "ফোনের সব ফাইল দেখতে ও মুছতে পারে।", PermissionSeverity.HIGH),
        "android.permission.READ_PHONE_STATE" to Meta("ফোন আইডি ও স্ট্যাটাস", "IMEI/সিম তথ্য ও কল অবস্থা দেখতে পারে।", PermissionSeverity.HIGH),
        "android.permission.ACCESS_COARSE_LOCATION" to Meta("আনুমানিক লোকেশন", "এলাকার আনুমানিক অবস্থান জানতে পারে।", PermissionSeverity.MEDIUM),
        "android.permission.READ_MEDIA_IMAGES" to Meta("ছবি অ্যাক্সেস", "গ্যালারির ছবি পড়তে পারে।", PermissionSeverity.MEDIUM),
        "android.permission.READ_MEDIA_VIDEO" to Meta("ভিডিও অ্যাক্সেস", "গ্যালারির ভিডিও পড়তে পারে।", PermissionSeverity.MEDIUM),
        "android.permission.READ_EXTERNAL_STORAGE" to Meta("স্টোরেজ পড়া", "ফোনের ফাইল পড়তে পারে।", PermissionSeverity.MEDIUM),
        "android.permission.WRITE_EXTERNAL_STORAGE" to Meta("স্টোরেজ লেখা", "ফোনে ফাইল সেভ বা বদলাতে পারে।", PermissionSeverity.MEDIUM),
        "android.permission.POST_NOTIFICATIONS" to Meta("নোটিফিকেশন", "বিজ্ঞপ্তি বা অ্যালার্ট পাঠাতে পারে।", PermissionSeverity.MEDIUM),
        "android.permission.INTERNET" to Meta("ইন্টারনেট", "ইন্টারনেটে সংযোগ করতে পারে।", PermissionSeverity.NORMAL),
        "android.permission.ACCESS_NETWORK_STATE" to Meta("নেটওয়ার্ক স্ট্যাটাস", "ইন্টারনেট চালু আছে কি না দেখে।", PermissionSeverity.NORMAL),
        "android.permission.VIBRATE" to Meta("ভাইব্রেশন", "ফোন ভাইব্রেট করে।", PermissionSeverity.NORMAL),
        "android.permission.FLASHLIGHT" to Meta("ফ্ল্যাশলাইট", "টর্চ লাইট ব্যবহার করে।", PermissionSeverity.NORMAL)
    )

    fun describe(perm: String): Meta = map[perm] ?: Meta(
        titleBn = perm.substringAfterLast('.').replace('_', ' '),
        descBn = "অ্যাপের নিজস্ব বা বিশেষ পারমিশন।",
        severity = PermissionSeverity.NORMAL
    )

    /** Heuristic check for extra/suspicious permissions based on simple app names */
    fun findExtraPermissions(appName: String, perms: Array<String>): List<String> {
        val lower = appName.lowercase()
        val sensitive = setOf(
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.SEND_SMS",
            "android.permission.READ_CONTACTS",
            "android.permission.READ_CALL_LOG",
            "android.permission.RECORD_AUDIO",
            "android.permission.CAMERA",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.BIND_ACCESSIBILITY_SERVICE",
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.REQUEST_INSTALL_PACKAGES"
        )
        val isUtility = listOf("calc", "ক্যালকুলেটর", "torch", "flash", "টর্চ", "wallpaper", "note", "নোট", "pdf", "clock", "ঘড়ি")
            .any { lower.contains(it) }
        if (!isUtility) return emptyList()
        return perms.filter { it in sensitive }.map { describe(it).titleBn }
    }
}
