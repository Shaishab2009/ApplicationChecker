package com.appchecker.bangla

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.appchecker.bangla.databinding.ActivityAppDetailBinding

class AppDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAppDetailBinding
    private lateinit var db: AppDatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = AppDatabaseHelper(this)
        binding.toolbar.setNavigationOnClickListener { finish() }

        val pkg = intent.getStringExtra("pkg") ?: return finish()
        val app = AppCache.results[pkg] ?: return finish()

        binding.ivDetailIcon.setImageDrawable(app.icon)
        binding.tvDetailName.text = app.appName
        binding.tvDetailPkg.text = app.packageName
        binding.tvDetailSource.text = "উৎস: ${app.installSourceType.labelBn} • ভার্সন ${app.versionName}"

        val (tc, bc) = when (app.riskLevel) {
            RiskLevel.RED -> ContextCompat.getColor(this, R.color.risk_red) to ContextCompat.getColor(this, R.color.risk_red_bg)
            RiskLevel.YELLOW -> ContextCompat.getColor(this, R.color.risk_yellow) to ContextCompat.getColor(this, R.color.risk_yellow_bg)
            RiskLevel.GREEN -> ContextCompat.getColor(this, R.color.risk_green) to ContextCompat.getColor(this, R.color.risk_green_bg)
        }
        binding.tvRiskBanner.text = "${app.riskLevel.labelBn} • স্কোর: ${app.riskScore}/100 • ডাটাবেস: ${app.verdict.labelBn}"
        binding.tvRiskBanner.setTextColor(tc)
        binding.tvRiskBanner.setBackgroundColor(bc)

        binding.tvReasons.text = app.reasonsBn.joinToString("\n") { "• $it" }
        binding.tvExtraBody.text = if (app.extraPermissions.isEmpty()) {
            "কোনো অপ্রয়োজনীয় অতিরিক্ত পারমিশন শনাক্ত হয়নি।"
        } else {
            app.extraPermissions.joinToString("\n") { "• $it (অ্যাপের কাজের সাথে অসামঞ্জস্যপূর্ণ হতে পারে)" }
        }

        binding.btnMarkGood.setOnClickListener {
            db.setVerdict(app.packageName, UserVerdict.GOOD)
            app.verdict = UserVerdict.GOOD
            Toast.makeText(this, "ডাটাবেসে 'ভালো (নিরাপদ)' হিসেবে সেভ হয়েছে।", Toast.LENGTH_SHORT).show()
            binding.tvRiskBanner.text = "${app.riskLevel.labelBn} • স্কোর: ${app.riskScore}/100 • ডাটাবেস: ${app.verdict.labelBn}"
        }

        binding.btnMarkBad.setOnClickListener {
            db.setVerdict(app.packageName, UserVerdict.BAD)
            app.verdict = UserVerdict.BAD
            Toast.makeText(this, "ডাটাবেসে 'খারাপ (ডিলিট)' হিসেবে সেভ হয়েছে।", Toast.LENGTH_SHORT).show()
            binding.tvRiskBanner.text = "${app.riskLevel.labelBn} • স্কোর: ${app.riskScore}/100 • ডাটাবেস: ${app.verdict.labelBn}"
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
                    p.isExtraForApp || p.severity == PermissionSeverity.HIGH -> R.color.risk_red_bg
                    p.severity == PermissionSeverity.MEDIUM -> R.color.risk_yellow_bg
                    else -> R.color.surface_card
                }
                setBackgroundColor(ContextCompat.getColor(this@AppDetailActivity, bg))
            }
            val tag = if (p.isExtraForApp) " [এক্সট্রা]" else ""
            val title = TextView(this).apply {
                text = "${p.titleBn}$tag • ${p.severity.labelBn}"
                textSize = 13f
                paint.isFakeBoldText = true
                setTextColor(ContextCompat.getColor(this@AppDetailActivity, R.color.text_primary))
            }
            val desc = TextView(this).apply {
                text = "${p.descriptionBn}\nস্ট্যাটাস: ${if (p.isGranted) "চালু" else "বন্ধ"} • ${p.fullName}"
                textSize = 11f
                setTextColor(ContextCompat.getColor(this@AppDetailActivity, R.color.text_secondary))
            }
            card.addView(title)
            card.addView(desc)
            binding.containerPerms.addView(card)
        }
    }
}
