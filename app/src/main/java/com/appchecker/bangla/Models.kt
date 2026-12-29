package com.appchecker.bangla

import android.graphics.drawable.Drawable

enum class RiskLevel(val labelBn: String, val priority: Int) {
    RED("লাল • ঝুঁকিপূর্ণ", 3),
    YELLOW("হলুদ • সতর্ক", 2),
    GREEN("সবুজ • নিরাপদ", 1)
}

enum class PermissionSeverity(val labelBn: String, val priority: Int) {
    HIGH("উচ্চ ঝুঁকি", 3),
    MEDIUM("হালকা ঝুঁকি", 2),
    NORMAL("সাধারণ", 1)
}

enum class InstallSourceType(val labelBn: String) {
    PLAY_STORE("Google Play Store"),
    SYSTEM_APP("সিস্টেম অ্যাপ"),
    THIRD_PARTY("থার্ড-পার্টি / অজানা")
}

enum class UserVerdict(val code: String, val labelBn: String) {
    GOOD("GOOD", "ভালো"),
    BAD("BAD", "খারাপ • ডিলিট"),
    UNKNOWN("UNKNOWN", "চেক বাকি");

    companion object {
        fun fromCode(code: String?): UserVerdict =
            values().firstOrNull { it.code == code } ?: UNKNOWN
    }
}

data class PermissionDetail(
    val fullName: String,
    val titleBn: String,
    val descriptionBn: String,
    val severity: PermissionSeverity,
    val isGranted: Boolean,
    val isExtraForApp: Boolean
)

data class AppScanResult(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val targetSdk: Int,
    val installSourceType: InstallSourceType,
    val installerPackage: String?,
    val icon: Drawable?,
    val riskLevel: RiskLevel,
    val riskScore: Int,
    val reasonsBn: List<String>,
    val extraPermissions: List<String>,
    val permissions: List<PermissionDetail>,
    var verdict: UserVerdict = UserVerdict.UNKNOWN
) {
    val highCount: Int get() = permissions.count { it.severity == PermissionSeverity.HIGH }
    val mediumCount: Int get() = permissions.count { it.severity == PermissionSeverity.MEDIUM }
    val extraCount: Int get() = extraPermissions.size
}

data class DbAppRecord(
    val packageName: String,
    val appName: String,
    val riskLevel: String,
    val riskScore: Int,
    val source: String,
    val extraCount: Int,
    val verdict: UserVerdict,
    val lastScanned: Long
)
