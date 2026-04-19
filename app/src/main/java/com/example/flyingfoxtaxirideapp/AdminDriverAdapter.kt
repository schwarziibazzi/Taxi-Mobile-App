package com.example.flyingfoxtaxirideapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.flyingfoxtaxirideapp.databinding.ItemAdminDriverBinding

class AdminDriverAdapter(
    private val drivers: List<DriverProfile>,
    private val onDriverAction: (DriverProfile, String) -> Unit
) : RecyclerView.Adapter<AdminDriverAdapter.DriverViewHolder>() {

    class DriverViewHolder(private val binding: ItemAdminDriverBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(driver: DriverProfile, onDriverAction: (DriverProfile, String) -> Unit) {
            binding.apply {
                tvDriverName.text = driver.name
                tvDriverEmail.text = driver.email
                tvDriverPhone.text = driver.phone
                tvVehicleInfo.text = "${driver.vehicleModel} (${driver.vehicleNumber})"
                tvExperience.text = "${driver.yearsOfExperience} years experience"
                tvRating.text = String.format("%.1f", driver.rating)
                tvTotalRides.text = driver.totalRides.toString()
                
                // Set availability status
                if (driver.isAvailable) {
                    tvStatus.text = "Available"
                    tvStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
                    btnToggleStatus.text = "Set Unavailable"
                } else {
                    tvStatus.text = "Unavailable"
                    tvStatus.setTextColor(android.graphics.Color.parseColor("#F44336"))
                    btnToggleStatus.text = "Set Available"
                }

                // Load profile image
                if (driver.profileImageUrl.isNotEmpty()) {
                    Glide.with(binding.root.context)
                        .load(driver.profileImageUrl)
                        .into(binding.ivDriverImage)
                } else {
                    binding.ivDriverImage.setImageResource(com.example.flyingfoxtaxirideapp.R.drawable.ic_person)
                }

                // Set click listeners
                btnViewDetails.setOnClickListener {
                    onDriverAction(driver, "view")
                }

                btnToggleStatus.setOnClickListener {
                    onDriverAction(driver, "toggle")
                }

                btnEditDriver.setOnClickListener {
                    onDriverAction(driver, "edit")
                }

                btnDeleteDriver.setOnClickListener {
                    onDriverAction(driver, "delete")
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DriverViewHolder {
        val binding = ItemAdminDriverBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return DriverViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DriverViewHolder, position: Int) {
        holder.bind(drivers[position], onDriverAction)
    }

    override fun getItemCount(): Int = drivers.size
}
