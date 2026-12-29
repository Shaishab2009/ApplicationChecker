package com.appchecker.bangla

object PermissionCatalog {
    data class Meta(
        val titleBn: String,
        val titleEn: String,
        val descBn: String,
        val descEn: String,
        val severity: PermissionSeverity
    )

    val SPECIAL_ACCESS_PERMS = setOf(
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
        "android.permission.BIND_DEVICE_ADMIN",
        "android.permission.MANAGE_EXTERNAL_STORAGE"
    )

    val ULTRA_SENSITIVE_PERMS = setOf(
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.READ_CALL_LOG"
    )

    val DANGEROUS_RUNTIME_PERMS = setOf(
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.READ_CALL_LOG",
        "android.permission.CALL_PHONE",
        "android.permission.READ_CONTACTS",
        "android.permission.WRITE_CONTACTS",
        "android.permission.RECORD_AUDIO",
        "android.permission.CAMERA",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_COARSE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.READ_PHONE_STATE",
        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO",
        "android.permission.READ_MEDIA_AUDIO",
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.POST_NOTIFICATIONS",
        "android.permission.BLUETOOTH_CONNECT",
        "android.permission.BLUETOOTH_SCAN",
        "android.permission.READ_CALENDAR"
    )

    private val map = mapOf(
        "android.permission.BIND_ACCESSIBILITY_SERVICE" to Meta(
            "Accessibility সার্ভিস", "Accessibility service",
            "স্ক্রিনের লেখা পড়া ও অটো-ক্লিক করতে পারে।", "Can read screen content and perform taps.",
            PermissionSeverity.SPECIAL
        ),
        "android.permission.BIND_DEVICE_ADMIN" to Meta(
            "Device Admin", "Device Admin",
            "আনইনস্টল বন্ধ বা ফোন লক করতে পারে।", "Can lock the device or block uninstallation.",
            PermissionSeverity.SPECIAL
        ),
        "android.permission.REQUEST_INSTALL_PACKAGES" to Meta(
            "অন্য APK ইনস্টল", "Install other apps",
            "ফোনে নতুন APK ফাইল ইনস্টল করতে পারে।", "Can install other APK packages on the device.",
            PermissionSeverity.SPECIAL
        ),
        "android.permission.SYSTEM_ALERT_WINDOW" to Meta(
            "Overlay ডিসপ্লে", "Display over other apps",
            "অন্য অ্যাপের ওপর ফ্লোটিং উইন্ডো দেখাতে পারে।", "Can draw overlays on top of other apps.",
            PermissionSeverity.SPECIAL
        ),
        "android.permission.MANAGE_EXTERNAL_STORAGE" to Meta(
            "সম্পূর্ণ ফাইল অ্যাক্সেস", "All files access",
            "ফোনের সব ফাইল দেখতে ও পরিবর্তন করতে পারে।", "Can read and modify all files on storage.",
            PermissionSeverity.SPECIAL
        ),
        "android.permission.READ_SMS" to Meta(
            "SMS পড়া", "Read SMS",
            "ব্যক্তিগত মেসেজ ও OTP পড়তে পারে।", "Can read text messages and OTP codes.",
            PermissionSeverity.HIGH
        ),
        "android.permission.RECEIVE_SMS" to Meta(
            "SMS গ্রহণ", "Receive SMS",
            "নতুন মেসেজ ও ভেরিফিকেশন কোড দেখতে পারে।", "Can intercept incoming SMS messages.",
            PermissionSeverity.HIGH
        ),
        "android.permission.SEND_SMS" to Meta(
            "SMS পাঠানো", "Send SMS",
            "ফোন থেকে SMS পাঠাতে পারে (চার্জ কাটতে পারে)।", "Can send SMS messages (may incur charges).",
            PermissionSeverity.HIGH
        ),
        "android.permission.READ_CALL_LOG" to Meta(
            "কল লগ পড়া", "Read call log",
            "কল হিস্ট্রি দেখতে পারে।", "Can read your call history.",
            PermissionSeverity.HIGH
        ),
        "android.permission.ACCESS_BACKGROUND_LOCATION" to Meta(
            "ব্যাকগ্রাউন্ড লোকেশন", "Background location",
            "অ্যাপ বন্ধ থাকলেও লোকেশন ট্র্যাক করতে পারে।", "Can access location even when closed.",
            PermissionSeverity.HIGH
        ),
        "android.permission.READ_CONTACTS" to Meta(
            "কন্টাক্টস পড়া", "Read contacts",
            "সেভ করা নাম্বার ও কন্টাক্ট দেখতে পারে।", "Can read saved contacts.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.WRITE_CONTACTS" to Meta(
            "কন্টাক্টস পরিবর্তন", "Modify contacts",
            "কন্টাক্ট যোগ বা পরিবর্তন করতে পারে।", "Can add or edit saved contacts.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.CALL_PHONE" to Meta(
            "সরাসরি কল", "Make phone calls",
            "সরাসরি কল ডায়াল করতে পারে।", "Can initiate phone calls directly.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.RECORD_AUDIO" to Meta(
            "মাইক্রোফোন", "Microphone",
            "কথা ও শব্দ রেকর্ড করতে পারে।", "Can record audio using the microphone.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.CAMERA" to Meta(
            "ক্যামেরা", "Camera",
            "ছবি ও ভিডিও তুলতে পারে।", "Can take photos and record video.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.ACCESS_FINE_LOCATION" to Meta(
            "নিখুঁত GPS লোকেশন", "Precise location",
            "আপনার সঠিক GPS অবস্থান জানতে পারে।", "Can access precise GPS location.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.ACCESS_COARSE_LOCATION" to Meta(
            "আনুমানিক লোকেশন", "Approximate location",
            "এলাকার আনুমানিক অবস্থান জানতে পারে।", "Can access approximate location.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.READ_PHONE_STATE" to Meta(
            "ফোন স্ট্যাটাস", "Phone state",
            "কল অবস্থা ও নেটওয়ার্ক তথ্য দেখতে পারে।", "Can view phone call state and network info.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.READ_MEDIA_IMAGES" to Meta(
            "ছবি অ্যাক্সেস", "Photos & images",
            "গ্যালারির ছবি পড়তে পারে।", "Can access photos on the device.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.READ_MEDIA_VIDEO" to Meta(
            "ভিডিও অ্যাক্সেস", "Videos",
            "গ্যালারির ভিডিও পড়তে পারে।", "Can access videos on the device.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.READ_MEDIA_AUDIO" to Meta(
            "অডিও অ্যাক্সেস", "Music & audio",
            "ডিভাইসের অডিও ফাইল পড়তে পারে।", "Can access audio files on the device.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.READ_EXTERNAL_STORAGE" to Meta(
            "স্টোরেজ পড়া", "Read storage",
            "ফোনের ফাইল পড়তে পারে।", "Can read files from storage.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.WRITE_EXTERNAL_STORAGE" to Meta(
            "স্টোরেজ লেখা", "Write storage",
            "ফোনে ফাইল সেভ বা বদলাতে পারে।", "Can save or modify files on storage.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.POST_NOTIFICATIONS" to Meta(
            "নোটিফিকেশন", "Notifications",
            "বিজ্ঞপ্তি বা অ্যালার্ট পাঠাতে পারে।", "Can show notifications.",
            PermissionSeverity.NORMAL
        ),
        "android.permission.BLUETOOTH_CONNECT" to Meta(
            "ব্লুটুথ সংযোগ", "Bluetooth connect",
            "পেয়ার্ড ব্লুটুথ ডিভাইসের সাথে সংযোগ করে।", "Can connect to paired Bluetooth devices.",
            PermissionSeverity.NORMAL
        ),
        "android.permission.BLUETOOTH_SCAN" to Meta(
            "ব্লুটুথ স্ক্যান", "Bluetooth scan",
            "কাছাকাছি ব্লুটুথ ডিভাইস খুঁজতে পারে।", "Can discover nearby Bluetooth devices.",
            PermissionSeverity.NORMAL
        ),
        "android.permission.READ_CALENDAR" to Meta(
            "ক্যালেন্ডার পড়া", "Read calendar",
            "ক্যালেন্ডার ইভেন্ট দেখতে পারে।", "Can read calendar events.",
            PermissionSeverity.MEDIUM
        ),
        "android.permission.INTERNET" to Meta(
            "ইন্টারনেট", "Internet",
            "ইন্টারনেটে সংযোগ করতে পারে।", "Can access the internet.",
            PermissionSeverity.NORMAL
        ),
        "android.permission.ACCESS_NETWORK_STATE" to Meta(
            "নেটওয়ার্ক স্ট্যাটাস", "Network state",
            "ইন্টারনেট চালু আছে কি না দেখে।", "Can check network connectivity.",
            PermissionSeverity.NORMAL
        ),
        "android.permission.VIBRATE" to Meta(
            "ভাইব্রেশন", "Vibrate",
            "ফোন ভাইব্রেট করে।", "Can control vibration.",
            PermissionSeverity.NORMAL
        ),
        "android.permission.FLASHLIGHT" to Meta(
            "ফ্ল্যাশলাইট", "Flashlight",
            "টর্চ লাইট ব্যবহার করে।", "Can control the flashlight.",
            PermissionSeverity.NORMAL
        )
    )

    fun describe(perm: String): Meta = map[perm] ?: Meta(
        titleBn = perm.substringAfterLast('.').replace('_', ' '),
        titleEn = perm.substringAfterLast('.').replace('_', ' '),
        descBn = "অ্যাপের নিজস্ব বা বিশেষ পারমিশন।",
        descEn = "App-specific or platform permission.",
        severity = PermissionSeverity.NORMAL
    )

    fun isCommunicationApp(appName: String, packageName: String): Boolean {
        val s = "${appName.lowercase()} ${packageName.lowercase()}"
        val keywords = listOf(
            "sms", "message", "mms", "dial", "phone", "call", "contact", "chat",
            "whatsapp", "telegram", "messenger", "viber", "imo", "signal", "telecom",
            "bank", "bkash", "nagad", "rocket", "upay", "pay", "wallet", "finance",
            "truecaller", "sim", "carrier", "verif", "otp", "auth"
        )
        return keywords.any { s.contains(it) }
    }

    fun isLocationExpectedApp(appName: String, packageName: String): Boolean {
        val s = "${appName.lowercase()} ${packageName.lowercase()}"
        val keywords = listOf(
            "map", "nav", "gps", "weather", "uber", "pathao", "ride", "food", "delivery",
            "fitness", "run", "health", "travel", "hotel", "taxi", "compass", "find",
            "location", "google.android.gms", "play services", "camera", "prayer", "namaz"
        )
        return keywords.any { s.contains(it) }
    }

    fun isSimpleUtilityApp(appName: String, packageName: String): Boolean {
        val s = "${appName.lowercase()} ${packageName.lowercase()}"
        val utilityWords = listOf(
            "calculator", "calc", "ক্যালকুলেটর", "torch", "flashlight", "টর্চ",
            "wallpaper", "ওয়ালপেপার", "notepad", "sticky note", "ruler", "unit converter",
            "alarm clock", "stopwatch", "timer", "qr scanner", "compass"
        )
        // Exclude full-featured system suites or file managers / cameras
        val excludeWords = listOf("whatsapp", "google", "camera", "samsung", "miui", "system", "android.settings")
        if (excludeWords.any { s.contains(it) }) return false
        return utilityWords.any { s.contains(it) }
    }

    /** Returns pairs of (rawPermName, Meta) for permissions clearly mismatched to a simple utility app */
    fun findExtraPermissions(appName: String, packageName: String, perms: Array<String>): List<String> {
        if (!isSimpleUtilityApp(appName, packageName)) return emptyList()
        val s = "${appName.lowercase()} ${packageName.lowercase()}"
        val isQrOrTorch = s.contains("qr") || s.contains("torch") || s.contains("flash") || s.contains("টর্চ")
        val suspicious = mutableSetOf(
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.SEND_SMS",
            "android.permission.READ_CONTACTS",
            "android.permission.READ_CALL_LOG",
            "android.permission.RECORD_AUDIO",
            "android.permission.ACCESS_FINE_LOCATION",
            "android.permission.ACCESS_BACKGROUND_LOCATION",
            "android.permission.BIND_ACCESSIBILITY_SERVICE",
            "android.permission.BIND_DEVICE_ADMIN",
            "android.permission.REQUEST_INSTALL_PACKAGES"
        )
        // Camera is expected for QR scanners / flashlights that toggle flash via Camera API
        if (!isQrOrTorch) suspicious.add("android.permission.CAMERA")
        return perms.filter { it in suspicious }
    }
}
