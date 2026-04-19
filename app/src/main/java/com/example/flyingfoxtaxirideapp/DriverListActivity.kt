package com.example.flyingfoxtaxirideapp
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.flyingfoxtaxirideapp.databinding.ActivityDriverListBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class DriverListActivity : AppCompatActivity() {
    private lateinit var binding: ActivityDriverListBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var driverAdapter: DriverAdapter
    private val driversList = mutableListOf<DriverProfile>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDriverListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        setupRecyclerView()
        loadDrivers()
        setupClickListeners()
    }

    private fun setupRecyclerView() {
        driverAdapter = DriverAdapter(driversList) { driver ->
            // Navigate to driver profile
            val intent = Intent(this, DriverProfileActivity::class.java)
            intent.putExtra("driver_id", driver.driverId)
            startActivity(intent)
        }
        
        binding.recyclerViewDrivers.apply {
            layoutManager = LinearLayoutManager(this@DriverListActivity)
            adapter = driverAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnFilter.setOnClickListener {
            // TODO: Implement filtering functionality
            Toast.makeText(this, "Filter feature coming soon!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadDrivers() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        
        firestore.collection("driverProfiles")
            .whereEqualTo("isAvailable", true)
            .orderBy("rating", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                driversList.clear()
                for (document in documents) {
                    val driver = document.toObject(DriverProfile::class.java)
                    driver.driverId = document.id
                    driversList.add(driver)
                }
                driverAdapter.notifyDataSetChanged()
                binding.progressBar.visibility = android.view.View.GONE
                
                if (driversList.isEmpty()) {
                    binding.tvNoDrivers.visibility = android.view.View.VISIBLE
                } else {
                    binding.tvNoDrivers.visibility = android.view.View.GONE
                }
            }
            .addOnFailureListener {
                binding.progressBar.visibility = android.view.View.GONE
                Toast.makeText(this, "Error loading drivers: ${it.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
