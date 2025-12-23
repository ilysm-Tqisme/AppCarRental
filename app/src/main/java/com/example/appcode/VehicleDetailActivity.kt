package com.example.appcode

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.example.appcode.Model.Vehicle
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class VehicleDetailActivity : AppCompatActivity() {
    private lateinit var ivVehicleImage: ImageView
    private lateinit var tvVehicleName: TextView
    private lateinit var tvBrandType: TextView
    private lateinit var tvBranch: TextView
    private lateinit var tvPricePerDay: TextView
    private lateinit var tvSeats: TextView
    private lateinit var tvDescription: TextView
    private lateinit var tvStatus: TextView
    private lateinit var btnBookVehicle: Button
    private lateinit var btnHome: Button
    private lateinit var btnRentals: Button
    private lateinit var btnNotifications: Button
    private lateinit var btnProfile: Button

    private var vehicleId: Int = 0
    private var vehicle: Vehicle? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_vehicle_detail)
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Get vehicle ID from intent
        vehicleId = intent.getIntExtra("vehicleId", 0)
        if (vehicleId == 0) {
            Toast.makeText(this, "Không tìm thấy thông tin xe", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Initialize views
        ivVehicleImage = findViewById(R.id.ivVehicleImage)
        tvVehicleName = findViewById(R.id.tvVehicleName)
        tvBrandType = findViewById(R.id.tvBrandType)
        tvBranch = findViewById(R.id.tvBranch)
        tvPricePerDay = findViewById(R.id.tvPricePerDay)
        tvSeats = findViewById(R.id.tvSeats)
        tvDescription = findViewById(R.id.tvDescription)
        tvStatus = findViewById(R.id.tvStatus)
        btnBookVehicle = findViewById(R.id.btnBookVehicle)
        btnHome = findViewById(R.id.btnHome)
        btnRentals = findViewById(R.id.btnRentals)
        btnNotifications = findViewById(R.id.btnNotifications)
        btnProfile = findViewById(R.id.btnProfile)

        // Setup Bottom Navigation Buttons
        setupBottomButtons()

        // Setup events
        btnBookVehicle.setOnClickListener {
            if (vehicle != null && vehicle?.isActive == true && vehicle?.status == "Available") {
                val intent = Intent(this, RentalActivity::class.java)
                intent.putExtra("vehicleId", vehicleId)
                intent.putExtra("vehicle", Gson().toJson(vehicle))
                startActivity(intent)
            } else {
                Toast.makeText(this, "Xe không khả dụng hoặc đang tải thông tin", Toast.LENGTH_SHORT).show()
            }
        }

        // Load vehicle details
        fetchVehicleDetails()
    }

    private fun setupBottomButtons() {
        btnHome.setOnClickListener {
            startActivity(Intent(this, TrangChuActivity::class.java))
            finish()
        }

        btnRentals.setOnClickListener {
            startActivity(Intent(this, RentalHistoryActivity::class.java))
            finish()
        }

        btnNotifications.setOnClickListener {
            Toast.makeText(this, "Chức năng đang phát triển", Toast.LENGTH_SHORT).show()
        }

        btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }

    private fun fetchVehicleDetails() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "http://10.0.2.2:5000/api/vehicles/$vehicleId"
                val client = OkHttpClient()
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                val body = response.body?.string()

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful && body != null) {
                        try {
                            Log.d("VehicleDetailActivity", "Response body: $body")
                            vehicle = Gson().fromJson(body, Vehicle::class.java)
                            if (vehicle != null) {
                                displayVehicle(vehicle!!)
                            } else {
                                Log.e("VehicleDetailActivity", "Parsed vehicle is null")
                                Toast.makeText(this@VehicleDetailActivity, "Lỗi xử lý dữ liệu xe", Toast.LENGTH_SHORT).show()
                                finish()
                            }
                        } catch (e: Exception) {
                            Log.e("VehicleDetailActivity", "Parse error: ${e.message}", e)
                            Toast.makeText(this@VehicleDetailActivity, "Lỗi xử lý dữ liệu: ${e.message}", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    } else {
                        val errorMsg = body ?: "Không tìm thấy thông tin xe (${response.code})"
                        Log.e("VehicleDetailActivity", "API error: $errorMsg")
                        Toast.makeText(this@VehicleDetailActivity, errorMsg, Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
            } catch (e: Exception) {
                Log.e("VehicleDetailActivity", "Network error: ${e.message}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@VehicleDetailActivity, "Lỗi kết nối server: ${e.message}", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }
    }

    private fun displayVehicle(vehicle: Vehicle) {
        try {
            tvVehicleName.text = vehicle.vehicleName
            tvBrandType.text = "${vehicle.brandName} • ${vehicle.typeName}"
            tvBranch.text = "Chi nhánh: ${vehicle.branchName}"
            tvPricePerDay.text = "${vehicle.pricePerDay.toInt()} VNĐ/ngày"
            tvSeats.text = "${vehicle.seats ?: 0} chỗ ngồi"
            tvDescription.text = vehicle.description ?: "Không có mô tả"
            
            val statusText = when {
                vehicle.status == "Available" && (vehicle.isActive == true) -> "Có sẵn"
                vehicle.isActive == false -> "Ngưng hoạt động"
                vehicle.status == "Rented" -> "Đang được thuê"
                else -> vehicle.status ?: "Không xác định"
            }
            tvStatus.text = statusText

            // Load vehicle image with proper error handling
            if (!vehicle.vehicleImage.isNullOrEmpty()) {
                val imageUrl = if (vehicle.vehicleImage.startsWith("http")) {
                    vehicle.vehicleImage
                } else {
                    "http://10.0.2.2:5000${vehicle.vehicleImage}"
                }
                
                Glide.with(this)
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_car_placeholder)
                    .error(R.drawable.ic_car_placeholder)
                    .into(ivVehicleImage)
            } else {
                ivVehicleImage.setImageResource(R.drawable.ic_car_placeholder)
            }

            // Enable/disable book button based on availability
            btnBookVehicle.isEnabled = (vehicle.isActive == true) && vehicle.status == "Available"
            if (!btnBookVehicle.isEnabled) {
                btnBookVehicle.text = "Xe không khả dụng"
                btnBookVehicle.alpha = 0.6f
            } else {
                btnBookVehicle.text = "Đặt xe ngay"
                btnBookVehicle.alpha = 1.0f
            }
        } catch (e: Exception) {
            Log.e("VehicleDetailActivity", "Display vehicle error: ${e.message}", e)
            Toast.makeText(this, "Lỗi hiển thị thông tin xe", Toast.LENGTH_SHORT).show()
        }
    }
}
