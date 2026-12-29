package com.appchecker.bangla

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import java.io.ByteArrayInputStream
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate

object RiskAnalyzer {

    private val PLAY_STORES = setOf(
        "com.android.vending",
        "com.google.android.feedback"
    )

    private val TRUSTED_ALT_STORES = setOf(
        "com.sec.android.app.samsungapps",
        "com.xiaomi.mipicks",
        "com.huawei.appmarket",
        "com.amazon.venezia",
        "org.fdroid.fdroid",
        "com.heytap.market",
        "com.oppo.market",
        "com.vivo.appstore",
        "com.oneplus.store",
        "com.aurora.store"
    )

    fun scanApps(
        context: Context,
        db: AppDatabaseHelper,
        showSystemApps: Boolean,
        strictThirdParty: Boolean
    ): List<AppScanResult> {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_PERMISSIONS.toLong() or PackageManager.GET_SIGNING_CERTIFICATES.toLong()
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_PERMISSIONS.toLong() or PackageManager.GET_SIGNATURES.toLong()
        }

        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(flags.toInt())
        }

        val newestApi = maxOf(36, Build.VERSION.SDK_INT)

        return packages.mapNotNull { pkg ->
            val info = pkg.applicationInfo ?: return@mapNotNull null
            val isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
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
                installer in TRUSTED_ALT_STORES -> InstallSourceType.TRUSTED_STORE
                else -> InstallSourceType.THIRD_PARTY
            }

            val label = try {
                pm.getApplicationLabel(info).toString()
            } catch (_: Exception) {
                pkg.packageName
            }

            val req = pkg.requestedPermissions ?: emptyArray()
            val reqFlags = pkg.requestedPermissionsFlags ?: IntArray(0)
            val reqSet = req.toSet()

            val extraRaw = PermissionCatalog.findExtraPermissions(label, pkg.packageName, req).toSet()
            val extraBn = extraRaw.map { PermissionCatalog.describe(it).titleBn }
            val extraEn = extraRaw.map { PermissionCatalog.describe(it).titleEn }

            val perms = req.mapIndexed { idx, perm ->
                val meta = PermissionCatalog.describe(perm)
                val granted = idx < reqFlags.size &&
                    (reqFlags[idx] and PackageInfo.REQUESTED_PERMISSION_GRANTED) != 0
                PermissionDetail(
                    fullName = perm,
                    titleBn = meta.titleBn,
                    titleEn = meta.titleEn,
                    descriptionBn = meta.descBn,
                    descriptionEn = meta.descEn,
                    severity = meta.severity,
                    isGranted = granted,
                    isExtraForApp = perm in extraRaw
                )
            }.sortedWith(
                compareByDescending<PermissionDetail> { it.isExtraForApp }
                    .thenByDescending { it.severity.priority }
                    .thenByDescending { it.isGranted }
                    .thenBy { it.titleEn }
            )

            // Signature & Signing key inspection
            val (hasSignature, isDebugKey) = inspectSignature(pkg)
            val isDebuggable = (info.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

            val checks = mutableListOf<TrustCheckItem>()
            val reasonsBn = mutableListOf<String>()
            val reasonsEn = mutableListOf<String>()
            var trust = 100
            var hasCriticalCombo = false

            // 1. Signature
            if (hasSignature) {
                checks.add(
                    TrustCheckItem(
                        "সিগনেচার", "Signature",
                        "বৈধ ডেভেলপার সিগনেচার রয়েছে", "Valid developer signature present",
                        0
                    )
                )
            } else {
                trust -= 15
                checks.add(
                    TrustCheckItem(
                        "সিগনেচার", "Signature",
                        "সিগনেচার যাচাই করা যায়নি", "Could not verify developer signature",
                        -15
                    )
                )
                reasonsBn.add("অ্যাপটির ডেভেলপার সিগনেচার যাচাই করা যায়নি।")
                reasonsEn.add("Developer signature could not be verified.")
            }

            // 2. Signing key
            if (isDebugKey) {
                trust -= 15
                checks.add(
                    TrustCheckItem(
                        "সাইনিং কি", "Signing key",
                        "Android Debug কি দিয়ে সাইন করা (রিলিজ অ্যাপ নয়)", "Signed with Android debug key (not a release key)",
                        -15
                    )
                )
                reasonsBn.add("অ্যাপটি Debug কি দিয়ে সাইন করা, যা সাধারণত প্লে স্টোর বা নিরাপদ রিলিজ অ্যাপে থাকে না।")
                reasonsEn.add("Signed with a debug key rather than a developer release key.")
            } else {
                checks.add(
                    TrustCheckItem(
                        "সাইনিং কি", "Signing key",
                        "ডেভেলপারের নিজস্ব কি", "The developer's own key",
                        0
                    )
                )
            }

            // 3. Install source
            val sourceDelta = when (source) {
                InstallSourceType.PLAY_STORE -> 0
                InstallSourceType.SYSTEM_APP -> 0
                InstallSourceType.TRUSTED_STORE -> -2
                InstallSourceType.THIRD_PARTY -> if (strictThirdParty) -20 else -10
            }
            trust += sourceDelta
            checks.add(
                TrustCheckItem(
                    "ইনস্টল উৎস", "Install source",
                    source.labelBn, source.labelEn,
                    sourceDelta
                )
            )
            if (source == InstallSourceType.THIRD_PARTY) {
                reasonsBn.add("অ্যাপটি Google Play Store বা অফিসিয়াল স্টোরের বাইরে থেকে ইনস্টল করা হয়েছে।")
                reasonsEn.add("Installed from a third-party or unknown source outside Play Store.")
            }

            // 4. Special access (only truly powerful system-level permissions)
            val specialPerms = perms.filter { it.fullName in PermissionCatalog.SPECIAL_ACCESS_PERMS }
            var specialDelta = 0
            if (specialPerms.isNotEmpty()) {
                val isFromOfficial = source != InstallSourceType.THIRD_PARTY
                specialPerms.forEach { sp ->
                    specialDelta -= when (sp.fullName) {
                        "android.permission.BIND_ACCESSIBILITY_SERVICE",
                        "android.permission.BIND_DEVICE_ADMIN" -> if (isFromOfficial) 4 else 15
                        "android.permission.REQUEST_INSTALL_PACKAGES",
                        "android.permission.MANAGE_EXTERNAL_STORAGE" -> if (isFromOfficial) 2 else 6
                        "android.permission.SYSTEM_ALERT_WINDOW" -> if (isFromOfficial) 2 else 5
                        else -> 2
                    }
                }
                specialDelta = specialDelta.coerceAtLeast(-25)
                trust += specialDelta
                val namesBn = specialPerms.joinToString(", ") { it.titleBn }
                val namesEn = specialPerms.joinToString(", ") { it.titleEn }
                checks.add(
                    TrustCheckItem(
                        "বিশেষ অ্যাক্সেস", "Special access",
                        namesBn, namesEn,
                        specialDelta
                    )
                )
                if (specialDelta <= -6) {
                    reasonsBn.add("বিশেষ অ্যাক্সেস রয়েছে: $namesBn।")
                    reasonsEn.add("Requests powerful special access: $namesEn.")
                }
            } else {
                checks.add(
                    TrustCheckItem(
                        "বিশেষ অ্যাক্সেস", "Special access",
                        "কোনোটি পাওয়া যায়নি", "None found",
                        0
                    )
                )
            }

            // 5. Dangerous permissions (smart scoring: avoid false positives on normal apps!)
            val dangerousPerms = perms.filter { it.fullName in PermissionCatalog.DANGEROUS_RUNTIME_PERMS }
            val grantedDangerous = dangerousPerms.filter { it.isGranted }
            val isComm = PermissionCatalog.isCommunicationApp(label, pkg.packageName)
            val isLocExpected = PermissionCatalog.isLocationExpectedApp(label, pkg.packageName)

            var permDelta = when {
                dangerousPerms.size >= 10 -> -4
                dangerousPerms.size >= 4 -> -2
                else -> 0
            }

            // Extra gentle check for actually-GRANTED ultra-sensitive permissions on non-communication apps
            val grantedUltra = grantedDangerous.filter { it.fullName in PermissionCatalog.ULTRA_SENSITIVE_PERMS }
            if (grantedUltra.isNotEmpty() && !isComm && !isSystem) {
                val perPenalty = if (source == InstallSourceType.THIRD_PARTY) 6 else 2
                val penalty = (grantedUltra.size * perPenalty).coerceAtMost(12)
                permDelta -= penalty
                reasonsBn.add("কমিউনিকেশন অ্যাপ না হয়েও ${grantedUltra.size}টি SMS/কল লগ পারমিশন চালু (Granted) আছে।")
                reasonsEn.add("${grantedUltra.size} SMS/call-log permission(s) granted to a non-communication app.")
            }

            val bgLocGranted = grantedDangerous.any { it.fullName == "android.permission.ACCESS_BACKGROUND_LOCATION" }
            if (bgLocGranted && !isLocExpected && !isSystem) {
                permDelta -= if (source == InstallSourceType.THIRD_PARTY) 6 else 2
                reasonsBn.add("অ্যাপ বন্ধ থাকলেও ব্যাকগ্রাউন্ড লোকেশন চালু আছে।")
                reasonsEn.add("Background location access is granted.")
            }

            permDelta = permDelta.coerceAtLeast(-20)
            trust += permDelta
            val permSubBn = if (dangerousPerms.isEmpty()) "কোনোটি পাওয়া যায়নি"
            else "${dangerousPerms.size}টি চাওয়া হয়েছে (${grantedDangerous.size}টি চালু)"
            val permSubEn = if (dangerousPerms.isEmpty()) "None found"
            else "${dangerousPerms.size} requested (${grantedDangerous.size} granted)"
            checks.add(
                TrustCheckItem(
                    "সংবেদনশীল পারমিশন", "Dangerous permissions",
                    permSubBn, permSubEn,
                    permDelta
                )
            )

            // 6. Real dangerous malware combinations
            val comboListBn = mutableListOf<String>()
            val comboListEn = mutableListOf<String>()
            var comboDelta = 0
            val hasAccess = "android.permission.BIND_ACCESSIBILITY_SERVICE" in reqSet
            val hasSms = "android.permission.READ_SMS" in reqSet ||
                "android.permission.RECEIVE_SMS" in reqSet ||
                "android.permission.SEND_SMS" in reqSet
            val hasOverlay = "android.permission.SYSTEM_ALERT_WINDOW" in reqSet
            val hasAdmin = "android.permission.BIND_DEVICE_ADMIN" in reqSet
            val hasInstall = "android.permission.REQUEST_INSTALL_PACKAGES" in reqSet
            val hasContacts = "android.permission.READ_CONTACTS" in reqSet
            val hasBgLoc = "android.permission.ACCESS_BACKGROUND_LOCATION" in reqSet

            if (hasAccess && hasSms && !isSystem) {
                comboDelta -= 25
                hasCriticalCombo = true
                comboListBn.add("Accessibility + SMS (OTP চুরির ঝুঁকি)")
                comboListEn.add("Accessibility + SMS (OTP theft risk)")
            }
            if (hasAccess && hasOverlay && !isSystem && source == InstallSourceType.THIRD_PARTY) {
                comboDelta -= 18
                hasCriticalCombo = true
                comboListBn.add("Accessibility + Overlay")
                comboListEn.add("Accessibility + Overlay")
            }
            if (hasAdmin && hasOverlay && !isSystem && source == InstallSourceType.THIRD_PARTY) {
                comboDelta -= 15
                hasCriticalCombo = true
                comboListBn.add("Device Admin + Overlay")
                comboListEn.add("Device Admin + Overlay")
            }
            if (hasSms && hasContacts && hasBgLoc && source == InstallSourceType.THIRD_PARTY) {
                comboDelta -= 18
                hasCriticalCombo = true
                comboListBn.add("SMS + Contacts + Background Location")
                comboListEn.add("SMS + Contacts + Background Location")
            }
            if (hasInstall && hasOverlay && source == InstallSourceType.THIRD_PARTY) {
                comboDelta -= 12
                comboListBn.add("Install APK + Overlay")
                comboListEn.add("Install APK + Overlay")
            }

            if (comboDelta < 0) {
                comboDelta = comboDelta.coerceAtLeast(-35)
                trust += comboDelta
                checks.add(
                    TrustCheckItem(
                        "বিপজ্জনক কম্বিনেশন", "Risky combinations",
                        comboListBn.joinToString(", "), comboListEn.joinToString(", "),
                        comboDelta
                    )
                )
                reasonsBn.add("বিপজ্জনক পারমিশন কম্বিনেশন শনাক্ত হয়েছে: ${comboListBn.joinToString(", ")}।")
                reasonsEn.add("Risky permission combination detected: ${comboListEn.joinToString(", ")}.")
            }

            // 7. Extra / mismatched permissions (only simple utility apps)
            if (extraRaw.isNotEmpty()) {
                val extraDelta = -(extraRaw.size * 8).coerceAtMost(24)
                trust += extraDelta
                checks.add(
                    TrustCheckItem(
                        "অতিরিক্ত পারমিশন", "Unexpected permissions",
                        "${extraRaw.size}টি অপ্রয়োজনীয় পারমিশন", "${extraRaw.size} unexpected for app type",
                        extraDelta
                    )
                )
                reasonsBn.add("সাধারণ ইউটিলিটি অ্যাপের তুলনায় ${extraRaw.size}টি অতিরিক্ত পারমিশন রয়েছে।")
                reasonsEn.add("Requests ${extraRaw.size} permission(s) unexpected for a simple utility app.")
            }

            // 8. Target Android version
            val targetSdk = info.targetSdkVersion
            val targetDelta = when {
                targetSdk >= 33 -> 0
                targetSdk in 29..32 -> -3
                targetSdk in 23..28 -> -8
                else -> -18
            }
            trust += targetDelta
            checks.add(
                TrustCheckItem(
                    "টার্গেট অ্যান্ড্রয়েড ভার্সন", "Target Android version",
                    "API $targetSdk টার্গেট করে (সর্বশেষ $newestApi)",
                    "Targets API $targetSdk (newest is $newestApi)",
                    targetDelta
                )
            )
            if (targetSdk < 29) {
                reasonsBn.add("অ্যাপটি অনেক পুরোনো Android API ($targetSdk) টার্গেট করে।")
                reasonsEn.add("Targets an outdated Android API level ($targetSdk).")
            }

            // 9. Build type
            val buildDelta = if (isDebuggable) -10 else 0
            trust += buildDelta
            checks.add(
                TrustCheckItem(
                    "বিল্ড টাইপ", "Build type",
                    if (isDebuggable) "Debug বিল্ড (পরীক্ষামূলক)" else "Release বিল্ড",
                    if (isDebuggable) "Debug build" else "Release build",
                    buildDelta
                )
            )
            if (isDebuggable) {
                reasonsBn.add("অ্যাপটি Debug বিল্ড হিসেবে তৈরি, যা নিরাপদ নয়।")
                reasonsEn.add("App is compiled as a debuggable build.")
            }

            val trustScore = trust.coerceIn(0, 100)

            // Fair, low-false-positive classification:
            val riskLevel = when {
                hasCriticalCombo -> RiskLevel.RED
                trustScore < 45 -> RiskLevel.RED
                strictThirdParty && source == InstallSourceType.THIRD_PARTY && trustScore < 80 -> RiskLevel.RED
                trustScore < 75 -> RiskLevel.YELLOW
                source == InstallSourceType.THIRD_PARTY -> RiskLevel.YELLOW
                else -> RiskLevel.GREEN
            }

            val (badgeBn, badgeEn, sumBn, sumEn) = when (riskLevel) {
                RiskLevel.GREEN -> Quad(
                    "বিশ্বস্ত • নিরাপদ", "Trusted",
                    "মৌলিক নিরাপত্তা যাচাইয়ে অ্যাপটি নিরাপদ মনে হচ্ছে। (অফলাইন স্ক্যান — ম্যালওয়্যার/VirusTotal যাচাই বাদে)",
                    "Passed offline security checks with a strong score. Malware and VirusTotal scans were not run."
                )
                RiskLevel.YELLOW -> Quad(
                    "সীমিত সতর্কতা", "Caution",
                    "কিছু সতর্কতামূলক দিক পাওয়া গেছে (যেমন উৎস, বিশেষ অ্যাক্সেস বা পুরোনো API)। শুধু পারমিশন দেখেই ঝুঁকিপূর্ণ বলা হচ্ছে না।",
                    "Some minor warnings were found (such as source, special access, or older API). Review the checks below."
                )
                RiskLevel.RED -> Quad(
                    "উচ্চ ঝুঁকি", "High risk",
                    "একাধিক গুরুতর নিরাপত্তা সংকেত বা বিপজ্জনক পারমিশন কম্বিনেশন পাওয়া গেছে। সাবধানে ব্যবহার করুন বা আনইনস্টল করুন।",
                    "Serious security warnings or risky permission combinations were detected. Review carefully."
                )
            }

            if (reasonsBn.isEmpty()) {
                reasonsBn.add("কোনো বিপজ্জনক কম্বিনেশন বা সন্দেহজনক আচরণ শনাক্ত হয়নি।")
                reasonsEn.add("No risky combinations or suspicious indicators detected.")
            }

            val result = AppScanResult(
                appName = label,
                packageName = pkg.packageName,
                versionName = pkg.versionName ?: "N/A",
                targetSdk = targetSdk,
                installSourceType = source,
                installerPackage = installer,
                icon = try { pm.getApplicationIcon(info) } catch (_: Exception) { null },
                riskLevel = riskLevel,
                trustScore = trustScore,
                trustBadgeBn = badgeBn,
                trustBadgeEn = badgeEn,
                trustSummaryBn = sumBn,
                trustSummaryEn = sumEn,
                trustChecks = checks,
                reasonsBn = reasonsBn,
                reasonsEn = reasonsEn,
                extraPermissionsBn = extraBn,
                extraPermissionsEn = extraEn,
                permissions = perms
            )
            db.upsertScan(result)
            result.verdict = db.getVerdict(result.packageName)
            result
        }.sortedWith(
            compareByDescending<AppScanResult> { it.riskLevel.priority }
                .thenBy { it.trustScore }
        )
    }

    private fun inspectSignature(pkg: PackageInfo): Pair<Boolean, Boolean> {
        return try {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = pkg.signingInfo ?: return false to false
                if (signingInfo.hasMultipleSigners()) signingInfo.apkContentsSigners
                else signingInfo.signingCertificateHistory
            } else {
                @Suppress("DEPRECATION")
                pkg.signatures
            }
            if (signatures.isNullOrEmpty()) return false to false
            val certFactory = CertificateFactory.getInstance("X.509")
            val isDebug = signatures.any { sig ->
                try {
                    val cert = certFactory.generateCertificate(ByteArrayInputStream(sig.toByteArray())) as X509Certificate
                    val dn = cert.subjectX500Principal.name.lowercase()
                    dn.contains("android debug") || dn.contains("cn=android debug")
                } catch (_: Exception) {
                    false
                }
            }
            true to isDebug
        } catch (_: Exception) {
            // If OS hides signing info, don't falsely penalize normal apps
            true to false
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
}
