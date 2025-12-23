package com.example.appcode

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.appcode.Model.Vehicle
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class RentalActivity : AppCompatActivity() {
    private lateinit var tvVehicleName: TextView
    private lateinit var tvVehicleInfo: TextView
    private lateinit var tvPricePerDay: TextView
    private lateinit var tvRentalDate: TextView
    private lateinit var tvReturnDate: TextView
    private lateinit var tvTotalDays: TextView
    private lateinit var tvTotalPrice: TextView
    private lateinit var btnSelectRentalDate: Button
    private lateinit var btnSelectReturnDate: Button
    private lateinit var btnBook: Button
    private lateinit var btnHome: Button
    private lateinit var btnRentals: Button
    private lateinit var btnNotifications: Button
    private lateinit var btnProfile: Button

    private var vehicle: Vehicle? = null
    private var rentalDate: Long? = null
    private var returnDate: Long? = null
    private var userId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_rental)
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Get vehicle from intent
        val vehicleJson = intent.getStringExtra("vehicle")
        val vehicleId = intent.getIntExtra("vehicleId", 0)
        
        if (vehicleJson != null) {
            vehicle = Gson().fromJson(vehicleJson, Vehicle::class.java)
        } else if (vehicleId != 0) {
            fetchVehicleDetails(vehicleId)
        } else {
            Toast.makeText(this, "Không tìm thấy thông tin xe", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Get userId
        userId = getUserIdFromTokenOrSharedPref()
        if (userId == 0) {
            Toast.makeText(this, "Vui lòng đăng nhập", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // Initialize views
        tvVehicleName = findViewById(R.id.tvVehicleName)
        tvVehicleInfo = findViewById(R.id.tvVehicleInfo)
        tvPricePerDay = findViewById(R.id.tvPricePerDay)
        tvRentalDate = findViewById(R.id.tvRentalDate)
        tvReturnDate = findViewById(R.id.tvReturnDate)
        tvTotalDays = findViewById(R.id.tvTotalDays)
        tvTotalPrice = findViewById(R.id.tvTotalPrice)
        btnSelectRentalDate = findViewById(R.id.btnSelectRentalDate)
        btnSelectReturnDate = findViewById(R.id.btnSelectReturnDate)
        btnBook = findViewById(R.id.btnBook)
        btnHome = findViewById(R.id.btnHome)
        btnRentals = findViewById(R.id.btnRentals)
        btnNotifications = findViewById(R.id.btnNotifications)
        btnProfile = findViewById(R.id.btnProfile)

        // Setup Bottom Navigation Buttons
        setupBottomButtons()

        // Setup events
        setupEvents()

        // Display vehicle info
        vehicle?.let { displayVehicle(it) }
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

    private fun setupEvents() {
        btnSelectRentalDate.setOnClickListener {
            showDatePicker(true)
        }

        btnSelectReturnDate.setOnClickListener {
            showDatePicker(false)
        }

        btnBook.setOnClickListener {
            if (validateDates()) {
                createRental()
            }
        }
    }

    private fun displayVehicle(vehicle: Vehicle) {
        tvVehicleName.text = vehicle.vehicleName
        tvVehicleInfo.text = "${vehicle.brandName} • ${vehicle.typeName} • ${vehicle.seats ?: 0} chỗ"
        tvPricePerDay.text = "${vehicle.pricePerDay.toInt()} VNĐ/ngày"
    }

    private fun showDatePicker(isRentalDate: Boolean) {
        val today = MaterialDatePicker.todayInUtcMilliseconds()
        val builder = MaterialDatePicker.Builder.datePicker()
            .setTitleText(if (isRentalDate) "Chọn ngày mượn" else "Chọn ngày trả")
            .setSelection(today)

        // Set minimum date for return date picker
        if (!isRentalDate && rentalDate != null) {
            builder.setSelection(rentalDate!!)
        }

        val datePicker = builder.build()
        datePicker.addOnPositiveButtonClickListener { selection ->
            if (isRentalDate) {
                rentalDate = selection
                tvRentalDate.text = formatDate(selection)
                // Reset return date if rental date is after return date
                if (returnDate != null && returnDate!! <= selection) {
                    returnDate = null
                    tvReturnDate.text = "Chưa chọn"
                }
            } else {
                returnDate = selection
                tvReturnDate.text = formatDate(selection)
            }
            calculateTotal()
        }
        datePicker.show(supportFragmentManager, "DATE_PICKER")
    }

    private fun formatDate(timestamp: Long): String {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.timeInMillis = timestamp
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        return sdf.format(calendar.time)
    }

    private fun calculateTotal() {
        if (rentalDate != null && returnDate != null && vehicle != null) {
            val days = ((returnDate!! - rentalDate!!) / (1000 * 60 * 60 * 24)).toInt() + 1
            if (days > 0) {
                val totalPrice = days * vehicle!!.pricePerDay
                tvTotalDays.text = "$days ngày"
                tvTotalPrice.text = "${totalPrice.toInt()} VNĐ"
            } else {
                tvTotalDays.text = "0 ngày"
                tvTotalPrice.text = "0 VNĐ"
            }
        }
    }

    private fun validateDates(): Boolean {
        if (rentalDate == null) {
            Toast.makeText(this, "Vui lòng chọn ngày mượn", Toast.LENGTH_SHORT).show()
            return false
        }
        if (returnDate == null) {
            Toast.makeText(this, "Vui lòng chọn ngày trả", Toast.LENGTH_SHORT).show()
            return false
        }
        if (returnDate!! <= rentalDate!!) {
            Toast.makeText(this, "Ngày trả phải sau ngày mượn", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun createRental() {
        val vehicleId = vehicle?.vehicleID ?: return
        val days = ((returnDate!! - rentalDate!!) / (1000 * 60 * 60 * 24)).toInt() + 1
        val totalPrice = days * (vehicle?.pricePerDay ?: 0.0)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "http://10.0.2.2:5000/api/rentals/create"
                
                // Convert timestamps to ISO format
                val rentalDateStr = formatDateForAPI(rentalDate!!)
                val returnDateStr = formatDateForAPI(returnDate!!)

                val json = """
                    {
                        "vehicleId": $vehicleId,
                        "rentalDate": "$rentalDateStr",
                        "returnDate": "$returnDateStr",
                        "notes": ""
                    }
                """.trimIndent()

                val client = OkHttpClient()
                val request = Request.Builder()
                    .url(url)
                    .post(json.toRequestBody("application/json".toMediaType()))
                    .addHeader("Authorization", "Bearer ${getToken()}")
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string()

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@RentalActivity, "Đặt xe thành công!", Toast.LENGTH_SHORT).show()
                        // Go to rentals list
                        startActivity(Intent(this@RentalActivity, RentalHistoryActivity::class.java))
                        finish()
                    } else {
                        val errorMsg = try {
                            JSONObject(body ?: "").getString("error") ?: "Đặt xe thất bại"
                        } catch (e: Exception) {
                            body ?: "Đặt xe thất bại"
                        }
                        Toast.makeText(this@RentalActivity, errorMsg, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e("RentalActivity", "Create rental error: ${e.message}")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RentalActivity, "Lỗi kết nối server", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun formatDateForAPI(timestamp: Long): String {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendar.timeInMillis = timestamp
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(calendar.time)
    }

    private fun fetchVehicleDetails(vehicleId: Int) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "http://10.0.2.2:5000/api/vehicles/$vehicleId"
                val client = OkHttpClient()
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                val body = response.body?.string()

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful && body != null) {
                        vehicle = Gson().fromJson(body, Vehicle::class.java)
                        vehicle?.let { displayVehicle(it) }
                    }
                }
            } catch (e: Exception) {
                Log.e("RentalActivity", "Fetch vehicle error: ${e.message}")
            }
        }
    }

    private fun getToken(): String {
        return getSharedPreferences("CarRentalApp", Context.MODE_PRIVATE)
            .getString("jwt_token", "") ?: ""
    }

    private fun getUserIdFromTokenOrSharedPref(): Int {
        val sharedPref = getSharedPreferences("CarRentalApp", Context.MODE_PRIVATE)
        val userId = sharedPref.getInt("user_id", 0)
        if (userId != 0) return userId

        val token = getToken()
        if (token.isNotEmpty()) {
            try {
                val parts = token.split(".")
                if (parts.size == 3) {
                    val payload = parts[1]
                    val decodedBytes = android.util.Base64.decode(payload, android.util.Base64.URL_SAFE)
                    val decodedString = String(decodedBytes)
                    val jsonObject = JSONObject(decodedString)
                    val userIdString = jsonObject.optString("http://schemas.xmlsoap.org/ws/2005/05/identity/claims/nameidentifier", "")
                        .takeIf { it.isNotEmpty() }
                        ?: jsonObject.optString("nameid", "")
                    val decodedUserId = userIdString.takeIf { it.isNotEmpty() }?.toIntOrNull()
                    if (decodedUserId != null) {
                        sharedPref.edit().putInt("user_id", decodedUserId).apply()
                        return decodedUserId
                    }
                }
            } catch (e: Exception) {
                Log.e("RentalActivity", "Token decode error: ${e.message}")
            }
        }
        return 0
    }
}
