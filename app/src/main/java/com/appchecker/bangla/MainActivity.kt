package com.appchecker.bangla

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.appchecker.bangla.databinding.ActivityMainBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var db: AppDatabaseHelper
    private lateinit var scanAdapter: AppAdapter
    private lateinit var dbAdapter: AppAdapter
    private var allApps: List<AppScanResult> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = getSharedPreferences("checker_prefs", Context.MODE_PRIVATE)
        applyThemeMode(prefs.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM))

        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = AppDatabaseHelper(this)
        scanAdapter = AppAdapter { openDetail(it) }
        dbAdapter = AppAdapter { openDetail(it) }

        binding.recyclerApps.layoutManager = LinearLayoutManager(this)
        binding.recyclerApps.adapter = scanAdapter
        binding.recyclerDatabase.layoutManager = LinearLayoutManager(this)
        binding.recyclerDatabase.adapter = dbAdapter

        setupSettings(prefs)
        setupNavigation()

        binding.btnRescan.setOnClickListener { runScan() }
        binding.chipGroupFilters.setOnCheckedStateChangeListener { _, _ -> applyFilters() }
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { applyFilters() }
            override fun afterTextChanged(s: Editable?) {}
        })

        runScan()
    }

    override fun onResume() {
        super.onResume()
        if (allApps.isNotEmpty()) {
            allApps.forEach { it.verdict = db.getVerdict(it.packageName) }
            applyFilters()
            refreshDatabaseTab()
        }
    }

    private fun openDetail(app: AppScanResult) {
        AppCache.results = allApps.associateBy { it.packageName }
        startActivity(Intent(this, AppDetailActivity::class.java).putExtra("pkg", app.packageName))
    }

    private fun setupNavigation() {
        binding.bottomNav.setOnItemSelectedListener { item ->
            binding.tabScan.visibility = if (item.itemId == R.id.nav_scan) View.VISIBLE else View.GONE
            binding.tabDatabase.visibility = if (item.itemId == R.id.nav_database) View.VISIBLE else View.GONE
            binding.tabSettings.visibility = if (item.itemId == R.id.nav_settings) View.VISIBLE else View.GONE
            binding.tabAbout.visibility = if (item.itemId == R.id.nav_about) View.VISIBLE else View.GONE
            if (item.itemId == R.id.nav_database) refreshDatabaseTab()
            true
        }
    }

    private fun setupSettings(prefs: android.content.SharedPreferences) {
        when (prefs.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)) {
            AppCompatDelegate.MODE_NIGHT_NO -> binding.rbLight.isChecked = true
            AppCompatDelegate.MODE_NIGHT_YES -> binding.rbDark.isChecked = true
            else -> binding.rbSystem.isChecked = true
        }
        binding.rgTheme.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.rbLight -> AppCompatDelegate.MODE_NIGHT_NO
                R.id.rbDark -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
            prefs.edit().putInt("theme_mode", mode).apply()
            applyThemeMode(mode)
        }

        binding.swShowSystem.isChecked = prefs.getBoolean("show_system", false)
        binding.swShowSystem.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("show_system", checked).apply()
            runScan()
        }

        binding.swStrictThirdParty.isChecked = prefs.getBoolean("strict_third_party", false)
        binding.swStrictThirdParty.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("strict_third_party", checked).apply()
            runScan()
        }

        binding.btnClearDb.setOnClickListener {
            db.clearAll()
            allApps.forEach { it.verdict = UserVerdict.UNKNOWN }
            applyFilters()
            refreshDatabaseTab()
            Toast.makeText(this, "ডাটাবেস রিসেট করা হয়েছে।", Toast.LENGTH_SHORT).show()
        }
    }

    private fun applyThemeMode(mode: Int) {
        AppCompatDelegate.setDefaultNightMode(mode)
    }

    private fun runScan() {
        val prefs = getSharedPreferences("checker_prefs", Context.MODE_PRIVATE)
        val showSystem = prefs.getBoolean("show_system", false)
        val strict = prefs.getBoolean("strict_third_party", false)

        binding.progressScan.visibility = View.VISIBLE
        lifecycleScope.launch {
            val scanned = withContext(Dispatchers.IO) {
                RiskAnalyzer.scanApps(this@MainActivity, db, showSystem, strict)
            }
            allApps = scanned
            AppCache.results = scanned.associateBy { it.packageName }
            binding.tvCountTotal.text = scanned.size.toString()
            binding.tvCountGreen.text = scanned.count { it.riskLevel == RiskLevel.GREEN }.toString()
            binding.tvCountYellow.text = scanned.count { it.riskLevel == RiskLevel.YELLOW }.toString()
            binding.tvCountRed.text = scanned.count { it.riskLevel == RiskLevel.RED }.toString()
            binding.progressScan.visibility = View.GONE
            applyFilters()
            refreshDatabaseTab()
        }
    }

    private fun applyFilters() {
        val q = binding.etSearch.text?.toString()?.trim()?.lowercase().orEmpty()
        val id = binding.chipGroupFilters.checkedChipId
        val filtered = allApps.filter { app ->
            val okFilter = when (id) {
                R.id.chipRed -> app.riskLevel == RiskLevel.RED
                R.id.chipYellow -> app.riskLevel == RiskLevel.YELLOW
                R.id.chipGreen -> app.riskLevel == RiskLevel.GREEN
                R.id.chipThirdParty -> app.installSourceType == InstallSourceType.THIRD_PARTY
                else -> true
            }
            okFilter && (q.isEmpty() || app.appName.lowercase().contains(q) || app.packageName.lowercase().contains(q))
        }
        scanAdapter.submitList(filtered)
    }

    private fun refreshDatabaseTab() {
        val records = db.getAllRecords()
        val good = records.count { it.verdict == UserVerdict.GOOD }
        val bad = records.count { it.verdict == UserVerdict.BAD }
        val pending = records.count { it.verdict == UserVerdict.UNKNOWN }
        binding.tvDbSummary.text = "মোট: ${records.size} • ভালো: $good • খারাপ (ডিলিট): $bad • বাকি: $pending"
        dbAdapter.submitList(allApps.sortedByDescending { it.verdict == UserVerdict.BAD })
    }
}

object AppCache {
    var results: Map<String, AppScanResult> = emptyMap()
}
