package com.appchecker.bangla

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build

object RiskAnalyzer {

    private val PLAY_STORES = setOf("com.android.vending", "com.google.android.feedback")

    fun scanApps(
        context: Context,
        db: AppDatabaseHelper,
        showSystemApps: Boolean,
        strictThirdParty: Boolean
    ): List<AppScanResult> {
        val pm = context.packageManager
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(PackageManager.GET_PERMISSIONS)
        }

        return packages.mapNotNull { pkg ->
            val info = pkg.applicationInfo ?: return@mapNotNull null
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            if (isSystem && !showSystemApps) return@mapNotNull null

            val installer = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    pm.getInstallSourceInfo(pkg.packageName).installingPackageName
                } else {
                    @Suppress("DEPRECATION")
                    pm.getInstallerPackageName(pkg.packageName)
                }
            } catch (_: Exception) { null }

            val source = when {
                installer in PLAY_STORES -> InstallSourceType.PLAY_STORE
                isSystem -> InstallSourceType.SYSTEM_APP
                else -> InstallSourceType.THIRD_PARTY
            }

            val label = try { pm.getApplicationLabel(info).toString() } catch (_: Exception) { pkg.packageName }
            val req = pkg.requestedPermissions ?: emptyArray()
            val flags = pkg.requestedPermissionsFlags ?: IntArray(0)
            val extras = PermissionCatalog.findExtraPermissions(label, req)

            val perms = req.mapIndexed { idx, perm ->
                val meta = PermissionCatalog.describe(perm)
                val granted = idx < flags.size && (flags[idx] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                PermissionDetail(perm, meta.titleBn, meta.descBn, meta.severity, granted, meta.titleBn in extras)
            }.sortedWith(compareByDescending<PermissionDetail> { it.isExtraForApp }.thenByDescending { it.severity.priority })

            val reasons = mutableListOf<String>()
            var score = 0
            val high = perms.filter { it.severity == PermissionSeverity.HIGH }
            val grantedHigh = high.filter { it.isGranted }
            val names = req.toSet()

            if (source == InstallSourceType.THIRD_PARTY) {
                score += if (strictThirdParty) 50 else 35
                reasons.add("অ্যাপটি Play Store থেকে নয়, থার্ড-পার্টি উৎস থেকে ইনস্টল করা হয়েছে।")
            }
            if (extras.isNotEmpty()) {
                score += extras.size * 15
                reasons.add("অ্যাপের ধরনের তুলনায় ${extras.size}টি অতিরিক্ত/অপ্রয়োজনীয় পারমিশন নিয়েছে।")
            }
            if (grantedHigh.isNotEmpty()) {
                score += grantedHigh.size * 16
                reasons.add("${grantedHigh.size}টি উচ্চ ঝুঁকিপূর্ণ পারমিশন বর্তমানে চালু (Granted) আছে।")
            }
            if ("android.permission.BIND_ACCESSIBILITY_SERVICE" in names &&
                ("android.permission.READ_SMS" in names || "android.permission.RECEIVE_SMS" in names)
            ) {
                score += 40
                reasons.add("বিপজ্জনক কম্বিনেশন: Accessibility + SMS (OTP চুরির ঝুঁকি)।")
            }

            val risk = when {
                source == InstallSourceType.THIRD_PARTY && (strictThirdParty || high.isNotEmpty() || score >= 55) -> RiskLevel.RED
                score >= 55 -> RiskLevel.RED
                source == InstallSourceType.THIRD_PARTY || high.isNotEmpty() || extras.isNotEmpty() || score >= 18 -> RiskLevel.YELLOW
                else -> RiskLevel.GREEN
            }

            if (reasons.isEmpty()) reasons.add("কোনো সন্দেহজনক পারমিশন বা অজানা উৎস পাওয়া যায়নি।")

            val result = AppScanResult(
                appName = label,
                packageName = pkg.packageName,
                versionName = pkg.versionName ?: "N/A",
                targetSdk = info.targetSdkVersion,
                installSourceType = source,
                installerPackage = installer,
                icon = try { pm.getApplicationIcon(info) } catch (_: Exception) { null },
                riskLevel = risk,
                riskScore = score.coerceAtMost(100),
                reasonsBn = reasons,
                extraPermissions = extras,
                permissions = perms
            )
            db.upsertScan(result)
            result.verdict = db.getVerdict(result.packageName)
            result
        }.sortedWith(compareByDescending<AppScanResult> { it.riskLevel.priority }.thenByDescending { it.riskScore })
    }
}
