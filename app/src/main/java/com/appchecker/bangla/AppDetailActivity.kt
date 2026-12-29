package com.appchecker.bangla

import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.appchecker.bangla.databinding.ActivityAppDetailBinding
import com.appchecker.bangla.databinding.ItemTrustCheckBinding

class AppDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppDetailBinding
    private lateinit var db: AppDatabaseHelper

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val isEn = LocaleHelper.isEnglish(this)
        db = AppDatabaseHelper(this)
        binding.toolbar.setNavigationOnClickListener { finish() }

        val pkg = intent.getStringExtra("pkg") ?: return finish()
        val app = AppCache.results[pkg] ?: return finish()

        binding.ivDetailIcon.setImageDrawable(app.icon)
        binding.tvDetailName.text = app.appName
        binding.tvDetailPkg.text = app.packageName
        binding.tvDetailSource.text = if (isEn) {
            "Source: ${app.installSourceType.label(true)} • v${app.versionName}"
        } else {
            "উৎস: ${app.installSourceType.label(false)} • ভার্সন ${app.versionName}"
        }

        val (tc, bc) = when (app.riskLevel) {
            RiskLevel.RED -> ContextCompat.getColor(this, R.color.risk_red) to ContextCompat.getColor(this, R.color.risk_red_bg)
            RiskLevel.YELLOW -> ContextCompat.getColor(this, R.color.risk_yellow) to ContextCompat.getColor(this, R.color.risk_yellow_bg)
            RiskLevel.GREEN -> ContextCompat.getColor(this, R.color.risk_green) to ContextCompat.getColor(this, R.color.risk_green_bg)
        }

        fun refreshBanner() {
            binding.tvRiskBanner.text = if (isEn) {
                "${app.riskLevel.label(true)} • Trust: ${app.trustScore}/100 • DB: ${app.verdict.label(true)}"
            } else {
                "${app.riskLevel.label(false)} • ট্রাস্ট: ${app.trustScore}/100 • ডাটাবেস: ${app.verdict.label(false)}"
            }
        }
        refreshBanner()
        binding.tvRiskBanner.setTextColor(tc)
        binding.tvRiskBanner.background = GradientDrawable().apply {
            cornerRadius = 18f
            setColor(bc)
        }

        // --- Trust Score card (screenshot-style) ---
        binding.tvTrustScoreValue.text = "${app.trustScore}/100"
        binding.tvTrustBadgeText.text = app.trustBadge(isEn)
        val (badgeTextColor, badgeBgColor) = when (app.riskLevel) {
            RiskLevel.GREEN -> ContextCompat.getColor(this, R.color.risk_green) to ContextCompat.getColor(this, R.color.risk_green_bg)
            RiskLevel.YELLOW -> ContextCompat.getColor(this, R.color.trust_badge_text) to ContextCompat.getColor(this, R.color.trust_badge_bg)
            RiskLevel.RED -> ContextCompat.getColor(this, R.color.risk_red) to ContextCompat.getColor(this, R.color.risk_red_bg)
        }
        binding.tvTrustBadgeText.setTextColor(badgeTextColor)
        binding.ivTrustBadgeIcon.setColorFilter(badgeTextColor)
        binding.llTrustBadge.background = GradientDrawable().apply {
            cornerRadius = 100f
            setColor(badgeBgColor)
        }
        binding.tvTrustSummary.text = app.trustSummary(isEn)

        // Dynamic check rows matching the screenshot
        binding.containerTrustChecks.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val noChangeLabel = getString(R.string.no_change)
        app.trustChecks.forEach { check ->
            val rowBinding = ItemTrustCheckBinding.inflate(inflater, binding.containerTrustChecks, false)
            rowBinding.tvCheckTitle.text = check.title(isEn)
            rowBinding.tvCheckSubtitle.text = check.subtitle(isEn)

            val (pillText, pillTextColor, pillBgColor) = when {
                check.delta == 0 -> Triple(
                    noChangeLabel,
                    ContextCompat.getColor(this, R.color.pill_neutral_text),
                    ContextCompat.getColor(this, R.color.pill_neutral_bg)
                )
                check.delta <= -10 -> Triple(
                    "${check.delta}",
                    ContextCompat.getColor(this, R.color.pill_danger_text),
                    ContextCompat.getColor(this, R.color.pill_danger_bg)
                )
                else -> Triple(
                    "${check.delta}",
                    ContextCompat.getColor(this, R.color.pill_warn_text),
                    ContextCompat.getColor(this, R.color.pill_warn_bg)
                )
            }
            rowBinding.tvCheckDelta.text = pillText
            rowBinding.tvCheckDelta.setTextColor(pillTextColor)
            rowBinding.tvCheckDelta.background = GradientDrawable().apply {
                cornerRadius = 100f
                setColor(pillBgColor)
            }
            binding.containerTrustChecks.addView(rowBinding.root)
        }

        // Summary & Extra permissions
        binding.tvReasons.text = app.reasons(isEn).joinToString("\n") { "• $it" }
        val extras = app.extraPermissions(isEn)
        binding.tvExtraBody.text = if (extras.isEmpty()) {
            getString(R.string.extra_none)
        } else {
            val suffix = if (isEn) "(unexpected for this app type)" else "(অ্যাপের কাজের সাথে অসামঞ্জস্যপূর্ণ হতে পারে)"
            extras.joinToString("\n") { "• $it $suffix" }
        }

        // Actions
        binding.btnMarkGood.setOnClickListener {
            db.setVerdict(app.packageName, UserVerdict.GOOD)
            app.verdict = UserVerdict.GOOD
            Toast.makeText(this, getString(R.string.saved_good), Toast.LENGTH_SHORT).show()
            refreshBanner()
        }

        binding.btnMarkBad.setOnClickListener {
            db.setVerdict(app.packageName, UserVerdict.BAD)
            app.verdict = UserVerdict.BAD
            Toast.makeText(this, getString(R.string.saved_bad), Toast.LENGTH_SHORT).show()
            refreshBanner()
        }

        binding.btnUninstall.setOnClickListener {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:${app.packageName}")
            }
            startActivity(intent)
        }

        binding.btnAppSettings.setOnClickListener {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
            }
            startActivity(intent)
        }

        // All Permissions (A to Z)
        val extraTag = " ${getString(R.string.perm_extra_tag)}"
        val statusLabel = getString(R.string.perm_status_label)
        val grantedStr = getString(R.string.perm_granted)
        val deniedStr = getString(R.string.perm_denied)

        binding.containerPerms.removeAllViews()
        app.permissions.forEach { p ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(24, 18, 24, 18)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 12 }
                val bg = when {
                    p.isExtraForApp || p.severity == PermissionSeverity.SPECIAL -> R.color.risk_red_bg
                    p.severity == PermissionSeverity.HIGH || p.severity == PermissionSeverity.MEDIUM -> R.color.risk_yellow_bg
                    else -> R.color.surface_card
                }
                background = GradientDrawable().apply {
                    cornerRadius = 16f
                    setColor(ContextCompat.getColor(this@AppDetailActivity, bg))
                }
            }
            val tag = if (p.isExtraForApp) extraTag else ""
            val title = TextView(this).apply {
                text = "${p.title(isEn)}$tag • ${p.severity.label(isEn)}"
                textSize = 13f
                paint.isFakeBoldText = true
                setTextColor(ContextCompat.getColor(this@AppDetailActivity, R.color.text_primary))
            }
            val desc = TextView(this).apply {
                text = "${p.description(isEn)}\n$statusLabel ${if (p.isGranted) grantedStr else deniedStr} • ${p.fullName}"
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@AppDetailActivity, R.color.text_secondary))
            }
            card.addView(title)
            card.addView(desc)
            binding.containerPerms.addView(card)
        }
    }
}
