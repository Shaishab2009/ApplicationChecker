package com.appchecker.bangla

import android.graphics.drawable.Drawable

enum class RiskLevel(val labelBn: String, val labelEn: String, val shortBn: String, val shortEn: String, val priority: Int) {
    RED("লাল • ঝুঁকিপূর্ণ", "Red • High risk", "লাল", "High risk", 3),
    YELLOW("হলুদ • সতর্ক", "Yellow • Caution", "হলুদ", "Caution", 2),
    GREEN("সবুজ • নিরাপদ", "Green • Safe", "সবুজ", "Safe", 1);

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelBn
    fun shortLabel(isEn: Boolean): String = if (isEn) shortEn else shortBn
}

enum class PermissionSeverity(val labelBn: String, val labelEn: String, val priority: Int) {
    SPECIAL("বিশেষ অ্যাক্সেস", "Special access", 4),
    HIGH("উচ্চ ঝুঁকি", "High risk", 3),
    MEDIUM("সংবেদনশীল", "Sensitive", 2),
    NORMAL("সাধারণ", "Normal", 1);

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelBn
}

enum class InstallSourceType(val labelBn: String, val labelEn: String) {
    PLAY_STORE("Google Play Store", "Google Play Store"),
    TRUSTED_STORE("বিকল্প অফিসিয়াল স্টোর", "Official alt store"),
    SYSTEM_APP("সিস্টেম অ্যাপ", "System app"),
    THIRD_PARTY("থার্ড-পার্টি / অজানা", "Third-party / Unknown");

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelBn
}

enum class UserVerdict(val code: String, val labelBn: String, val labelEn: String) {
    GOOD("GOOD", "ভালো", "Trusted"),
    BAD("BAD", "খারাপ • ডিলিট", "Risky • Delete"),
    UNKNOWN("UNKNOWN", "চেক বাকি", "Pending");

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelBn

    companion object {
        fun fromCode(code: String?): UserVerdict =
            values().firstOrNull { it.code == code } ?: UNKNOWN
    }
}

data class TrustCheckItem(
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String,
    val subtitleEn: String,
    val delta: Int // 0 = no change, negative = penalty e.g. -2, -10
) {
    fun title(isEn: Boolean): String = if (isEn) titleEn else titleBn
    fun subtitle(isEn: Boolean): String = if (isEn) subtitleEn else subtitleBn
}

data class PermissionDetail(
    val fullName: String,
    val titleBn: String,
    val titleEn: String,
    val descriptionBn: String,
    val descriptionEn: String,
    val severity: PermissionSeverity,
    val isGranted: Boolean,
    val isExtraForApp: Boolean
) {
    fun title(isEn: Boolean): String = if (isEn) titleEn else titleBn
    fun description(isEn: Boolean): String = if (isEn) descriptionEn else descriptionBn
}

data class AppScanResult(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val targetSdk: Int,
    val installSourceType: InstallSourceType,
    val installerPackage: String?,
    val icon: Drawable?,
    val riskLevel: RiskLevel,
    val trustScore: Int, // 0..100 (100 = highest trust)
    val trustBadgeBn: String,
    val trustBadgeEn: String,
    val trustSummaryBn: String,
    val trustSummaryEn: String,
    val trustChecks: List<TrustCheckItem>,
    val reasonsBn: List<String>,
    val reasonsEn: List<String>,
    val extraPermissionsBn: List<String>,
    val extraPermissionsEn: List<String>,
    val permissions: List<PermissionDetail>,
    var verdict: UserVerdict = UserVerdict.UNKNOWN
) {
    val highCount: Int get() = permissions.count { it.severity == PermissionSeverity.SPECIAL || it.severity == PermissionSeverity.HIGH }
    val specialCount: Int get() = permissions.count { it.severity == PermissionSeverity.SPECIAL }
    val dangerousCount: Int get() = permissions.count { it.severity == PermissionSeverity.SPECIAL || it.severity == PermissionSeverity.HIGH || it.severity == PermissionSeverity.MEDIUM }
    val extraCount: Int get() = extraPermissionsBn.size

    fun trustBadge(isEn: Boolean): String = if (isEn) trustBadgeEn else trustBadgeBn
    fun trustSummary(isEn: Boolean): String = if (isEn) trustSummaryEn else trustSummaryBn
    fun reasons(isEn: Boolean): List<String> = if (isEn) reasonsEn else reasonsBn
    fun extraPermissions(isEn: Boolean): List<String> = if (isEn) extraPermissionsEn else extraPermissionsBn
}

data class DbAppRecord(
    val packageName: String,
    val appName: String,
    val riskLevel: String,
    val trustScore: Int,
    val source: String,
    val extraCount: Int,
    val verdict: UserVerdict,
    val lastScanned: Long
)
