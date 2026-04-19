package com.example.flyingfoxtaxirideapp

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.flyingfoxtaxirideapp.databinding.ItemRideRequestBinding
import java.text.SimpleDateFormat
import java.util.*

class RideRequestAdapter(
    private val rideRequests: List<RideRequest>,
    private val onItemClick: (RideRequest) -> Unit
) : RecyclerView.Adapter<RideRequestAdapter.RideRequestViewHolder>() {

    class RideRequestViewHolder(private val binding: ItemRideRequestBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(rideRequest: RideRequest, onItemClick: (RideRequest) -> Unit) {
            binding.apply {
                tvPassengerName.text = rideRequest.passengerName
                tvPickupLocation.text = rideRequest.pickupLocation
                tvDestination.text = rideRequest.destination
                    tvFare.text = String.format("K %.2f", rideRequest.fare)
                tvDistance.text = String.format("%.1f km", rideRequest.distance)
                tvDistancePriority.text = "📍 ${String.format("%.1f", rideRequest.distance)} km"
                tvEstimatedTime.text = "${rideRequest.estimatedTime} min"
                
                // Format date
                val date = Date(rideRequest.requestedAt)
                val formatter = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
                tvRequestedAt.text = formatter.format(date)
                
                // Set status color
                val statusColor = when (rideRequest.status) {
                    "pending" -> android.R.color.holo_orange_light
                    "accepted" -> android.R.color.holo_blue_light
                    "completed" -> android.R.color.holo_green_light
                    "cancelled" -> android.R.color.holo_red_light
                    else -> android.R.color.darker_gray
                }
                tvStatus.setTextColor(binding.root.context.getColor(statusColor))
                tvStatus.text = rideRequest.status.uppercase()
                
                // Set click listener
                root.setOnClickListener {
                    onItemClick(rideRequest)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RideRequestViewHolder {
        val binding = ItemRideRequestBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RideRequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RideRequestViewHolder, position: Int) {
        holder.bind(rideRequests[position], onItemClick)
    }

    override fun getItemCount(): Int = rideRequests.size
}