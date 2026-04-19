package com.example.flyingfoxtaxirideapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.flyingfoxtaxirideapp.databinding.ItemRideHistoryBinding
import java.text.SimpleDateFormat
import java.util.*

class RideHistoryAdapter(
    private val rides: List<RideRequest>,
    private val onItemClick: (RideRequest) -> Unit
) : RecyclerView.Adapter<RideHistoryAdapter.RideHistoryViewHolder>() {

    class RideHistoryViewHolder(private val binding: ItemRideHistoryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(ride: RideRequest, onItemClick: (RideRequest) -> Unit) {
            binding.apply {
                tvRideId.text = "Ride #${ride.rideId.takeLast(6)}"
                tvDriverName.text = ride.driverName
                tvPickupLocation.text = ride.pickupLocation
                tvDestination.text = ride.destination
                tvFare.text = String.format("K %.2f", ride.fare)
                tvDistance.text = String.format("%.1f km", ride.distance)
                tvStatus.text = ride.status.replace("_", " ").uppercase()
                
                // Format date
                val date = Date(ride.requestedAt)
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
                
                // Set click listener
                root.setOnClickListener {
                    onItemClick(ride)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RideHistoryViewHolder {
        val binding = ItemRideHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RideHistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RideHistoryViewHolder, position: Int) {
        holder.bind(rides[position], onItemClick)
    }

    override fun getItemCount(): Int = rides.size
}