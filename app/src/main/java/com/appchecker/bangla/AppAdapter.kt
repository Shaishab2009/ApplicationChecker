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
            b.ivIcon.setImageDrawable(item.icon)
            b.tvAppName.text = item.appName
            b.tvSourceAndVersion.text = "${item.installSourceType.labelBn} • v${item.versionName}"
            b.tvPermSummary.text = "উচ্চ ঝুঁকি: ${item.highCount} • এক্সট্রা: ${item.extraCount} • স্কোর: ${item.riskScore}/100"

            val (tc, bc, label) = when (item.riskLevel) {
                RiskLevel.RED -> Triple(ContextCompat.getColor(ctx, R.color.risk_red), ContextCompat.getColor(ctx, R.color.risk_red_bg), "লাল")
                RiskLevel.YELLOW -> Triple(ContextCompat.getColor(ctx, R.color.risk_yellow), ContextCompat.getColor(ctx, R.color.risk_yellow_bg), "হলুদ")
                RiskLevel.GREEN -> Triple(ContextCompat.getColor(ctx, R.color.risk_green), ContextCompat.getColor(ctx, R.color.risk_green_bg), "সবুজ")
            }
            b.tvRiskBadge.text = label
            b.tvRiskBadge.setTextColor(tc)
            b.tvRiskBadge.background = GradientDrawable().apply { cornerRadius = 100f; setColor(bc) }
            b.tvDbTag.text = item.verdict.labelBn
            b.root.setOnClickListener { onClick(item) }
        }
    }
}
