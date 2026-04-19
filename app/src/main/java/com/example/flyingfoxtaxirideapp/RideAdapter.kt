package com.example.flyingfoxtaxirideapp

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.flyingfoxtaxirideapp.databinding.ItemRideBinding
import java.text.SimpleDateFormat
import java.util.*

class RideAdapter(
    private val rides: List<Ride>,
    private val onItemClick: (Ride, String) -> Unit
) : RecyclerView.Adapter<RideAdapter.RideViewHolder>() {

    class RideViewHolder(private val binding: ItemRideBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(ride: Ride, onItemClick: (Ride, String) -> Unit) {
            binding.apply {
                tvRideId.text = "Ride #${ride.rideId.takeLast(6)}"
                tvPassengerName.text = ride.passengerName
                tvDriverName.text = ride.driverName
                tvPickupLocation.text = ride.pickupLocation
                tvDestination.text = ride.destination
                    tvFare.text = String.format("K %.2f", ride.fare)
                tvDistance.text = String.format("%.1f km", ride.distance)
                tvStatus.text = ride.status.replace("_", " ").uppercase()
                
                // Format date
                val date = Date(ride.createdAt)
                val formatter = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
                tvCreatedAt.text = formatter.format(date)
                
                // Set status color
                val statusColor = when (ride.status) {
                    "pending" -> android.R.color.holo_orange_light
                    "accepted" -> android.R.color.holo_blue_light
                    "in_progress" -> android.R.color.holo_blue_dark
                    "completed" -> android.R.color.holo_green_light
                    "cancelled" -> android.R.color.holo_red_light
                    else -> android.R.color.darker_gray
                }
                tvStatus.setTextColor(binding.root.context.getColor(statusColor))
                
                // Set click listeners
                btnViewDetails.setOnClickListener {
                    onItemClick(ride, "view_details")
                }
                
                btnUpdateStatus.setOnClickListener {
                    onItemClick(ride, "update_status")
                }
                
                btnContactDriver.setOnClickListener {
                    onItemClick(ride, "contact_driver")
                }
                
                btnContactPassenger.setOnClickListener {
                    onItemClick(ride, "contact_passenger")
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RideViewHolder {
        val binding = ItemRideBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RideViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RideViewHolder, position: Int) {
        holder.bind(rides[position], onItemClick)
    }

    override fun getItemCount(): Int = rides.size
}
