package com.example.flyingfoxtaxirideapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.flyingfoxtaxirideapp.databinding.ItemDriverSelectionBinding

class DriverSelectionAdapter(
    private val drivers: MutableList<DriverProfile>,
    private val onItemClick: (DriverProfile) -> Unit
) : RecyclerView.Adapter<DriverSelectionAdapter.DriverSelectionViewHolder>() {

    class DriverSelectionViewHolder(private val binding: ItemDriverSelectionBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(driver: DriverProfile, onItemClick: (DriverProfile) -> Unit) {
            binding.apply {
                tvDriverName.text = driver.name
                tvDriverPhone.text = driver.phone
                tvVehicleInfo.text = "${driver.vehicleModel} - ${driver.vehicleNumber}"
                tvRating.text = String.format("%.1f", driver.rating)
                tvExperience.text = "${driver.yearsOfExperience} years experience"

                // Load driver image
                if (driver.profileImageUrl.isNotEmpty()) {
                    Glide.with(binding.root.context)
                        .load(driver.profileImageUrl)
                        .into(binding.ivDriverImage)
                } else {
                    binding.ivDriverImage.setImageResource(R.drawable.ic_person)
                }

                // Set availability status
                tvStatus.text = "Available Now"
                tvStatus.setTextColor(binding.root.context.getColor(R.color.green))

                // Set rating stars
                val rating = driver.rating
                val starsText = when {
                    rating >= 4.5 -> "⭐⭐⭐⭐⭐"
                    rating >= 4.0 -> "⭐⭐⭐⭐☆"
                    rating >= 3.5 -> "⭐⭐⭐☆☆"
                    rating >= 3.0 -> "⭐⭐☆☆☆"
                    else -> "⭐☆☆☆☆"
                }
                tvRatingStars.text = starsText

                root.setOnClickListener {
                    onItemClick(driver)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DriverSelectionViewHolder {
        val binding = ItemDriverSelectionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DriverSelectionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DriverSelectionViewHolder, position: Int) {
        holder.bind(drivers[position], onItemClick)
    }

    override fun getItemCount(): Int = drivers.size
}
