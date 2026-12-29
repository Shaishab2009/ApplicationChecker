package com.appchecker.bangla

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.appchecker.bangla.databinding.ItemAppBinding

class AppAdapter(private val onClick: (AppScanResult) -> Unit) :
    RecyclerView.Adapter<AppAdapter.VH>() {

    private var list: List<AppScanResult> = emptyList()

    fun submitList(items: List<AppScanResult>) {
        list = items
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemAppBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(list[position])

    override fun getItemCount(): Int = list.size

    inner class VH(private val b: ItemAppBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: AppScanResult) {
            val ctx = b.root.context
            val isEn = LocaleHelper.isEnglish(ctx)
            b.ivIcon.setImageDrawable(item.icon)
            b.tvAppName.text = item.appName
            b.tvSourceAndVersion.text = "${item.installSourceType.label(isEn)} • v${item.versionName}"
            b.tvPermSummary.text = if (isEn) {
                "Trust: ${item.trustScore}/100 • Special: ${item.specialCount} • Extra: ${item.extraCount}"
            } else {
                "ট্রাস্ট: ${item.trustScore}/100 • বিশেষ: ${item.specialCount} • এক্সট্রা: ${item.extraCount}"
            }

            val (tc, bc) = when (item.riskLevel) {
                RiskLevel.RED -> ContextCompat.getColor(ctx, R.color.risk_red) to ContextCompat.getColor(ctx, R.color.risk_red_bg)
                RiskLevel.YELLOW -> ContextCompat.getColor(ctx, R.color.risk_yellow) to ContextCompat.getColor(ctx, R.color.risk_yellow_bg)
                RiskLevel.GREEN -> ContextCompat.getColor(ctx, R.color.risk_green) to ContextCompat.getColor(ctx, R.color.risk_green_bg)
            }
            b.tvRiskBadge.text = "${item.trustScore}/100"
            b.tvRiskBadge.setTextColor(tc)
            b.tvRiskBadge.background = GradientDrawable().apply { cornerRadius = 100f; setColor(bc) }
            b.tvDbTag.text = "${item.riskLevel.shortLabel(isEn)} • ${item.verdict.label(isEn)}"
            b.root.setOnClickListener { onClick(item) }
        }
    }
}
