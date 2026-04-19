package com.example.flyingfoxtaxirideapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.flyingfoxtaxirideapp.databinding.ItemDriverBinding

class DriverAdapter(
    private val drivers: List<DriverProfile>,
    private val onItemClick: (DriverProfile) -> Unit
) : RecyclerView.Adapter<DriverAdapter.DriverViewHolder>() {

    class DriverViewHolder(private val binding: ItemDriverBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(driver: DriverProfile, onItemClick: (DriverProfile) -> Unit) {
            binding.apply {
                tvDriverName.text = driver.name
                tvDriverPhone.text = driver.phone
                tvDriverEmail.text = driver.email
                tvVehicleModel.text = driver.vehicleModel
                tvVehicleNumber.text = driver.vehicleNumber
                tvExperience.text = "${driver.yearsOfExperience} years"
                tvLocation.text = driver.currentLocation
                tvLanguages.text = driver.languages.joinToString(", ")
                tvSpecialties.text = driver.specialties.joinToString(", ")
                
                // Load driver image
                if (driver.profileImageUrl.isNotEmpty()) {
                    Glide.with(binding.root.context)
                        .load(driver.profileImageUrl)
                        .into(binding.ivDriverImage)
                }
                
                // Set availability status
                if (driver.isAvailable) {
                    tvStatus.text = "Available"
                    tvStatus.setTextColor(binding.root.context.getColor(android.R.color.holo_green_light))
                } else {
                    tvStatus.text = "Busy"
                    tvStatus.setTextColor(binding.root.context.getColor(android.R.color.holo_red_light))
                }
                
                // Set click listener
                root.setOnClickListener {
                    onItemClick(driver)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DriverViewHolder {
        val binding = ItemDriverBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DriverViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DriverViewHolder, position: Int) {
        holder.bind(drivers[position], onItemClick)
    }

    override fun getItemCount(): Int = drivers.size
}