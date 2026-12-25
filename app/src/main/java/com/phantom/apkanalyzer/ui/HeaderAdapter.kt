package com.phantom.apkanalyzer.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.phantom.apkanalyzer.databinding.ItemHeaderBinding

class HeaderAdapter(
    private val onReady: (ItemHeaderBinding) -> Unit
) : RecyclerView.Adapter<HeaderAdapter.VH>() {

    class VH(val b: ItemHeaderBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemHeaderBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        onReady(b)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) = Unit
    override fun getItemCount(): Int = 1
}
