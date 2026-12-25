package com.phantom.apkanalyzer.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.phantom.apkanalyzer.databinding.ItemRowBinding

class RowAdapter : RecyclerView.Adapter<RowAdapter.VH>() {

    data class Row(
        val title: String,
        val subtitle: String,
        val meta: String,
        val accent: Int
    )

    private var items: List<Row> = emptyList()

    fun submit(list: List<Row>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(ItemRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(items[position])

    class VH(val b: ItemRowBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(row: Row) {
            b.tvTitle.text = row.title
            b.tvSubtitle.text = row.subtitle
            b.tvSubtitle.setTextColor(row.accent)
            b.tvMeta.text = row.meta
            b.tvMeta.visibility = if (row.meta.isEmpty()) View.GONE else View.VISIBLE
        }
    }
}
