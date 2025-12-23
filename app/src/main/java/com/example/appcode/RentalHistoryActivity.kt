package com.example.appcode

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.appcode.Adapter.RentalAdapter
import com.example.appcode.Model.Rental
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class RentalHistoryActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var btnHome: Button
    private lateinit var btnRentals: Button
    private lateinit var btnNotifications: Button
    private lateinit var btnProfile: Button
    private lateinit var rentalAdapter: RentalAdapter
    private var userId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_rental_history)
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Get userId from intent or SharedPreferences
        userId = intent.getIntExtra("userId", 0)
        if (userId == 0) {
            userId = getUserIdFromTokenOrSharedPref()
        }

        if (userId == 0) {
            Toast.makeText(this, "Vui lòng đăng nhập", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewRentals)
        btnHome = findViewById(R.id.btnHome)
        btnRentals = findViewById(R.id.btnRentals)
        btnNotifications = findViewById(R.id.btnNotifications)
        btnProfile = findViewById(R.id.btnProfile)

        // Setup RecyclerView
        rentalAdapter = RentalAdapter(mutableListOf())
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = rentalAdapter

        // Setup Bottom Navigation Buttons
        setupBottomButtons()

        // Load rental history
        fetchRentalHistory()
    }

    private fun setupBottomButtons() {
        btnHome.setOnClickListener {
            startActivity(Intent(this, TrangChuActivity::class.java))
            finish()
        }

        btnRentals.setOnClickListener {
            // Already on rentals page
        }
        btnRentals.isSelected = true

        btnNotifications.setOnClickListener {
            Toast.makeText(this, "Chức năng đang phát triển", Toast.LENGTH_SHORT).show()
        }

        btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
            finish()
        }
    }

    private fun fetchRentalHistory() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Use the endpoint from RentalsController: GET /api/rentals/my-rentals
                val url = "http://10.0.2.2:5000/api/rentals/my-rentals"
                val client = OkHttpClient()
                val token = getToken()
                
                if (token.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@RentalHistoryActivity, "Phiên đăng nhập đã hết hạn", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this@RentalHistoryActivity, LoginActivity::class.java))
                        finish()
                    }
                    return@launch
                }

                val request = Request.Builder()
                    .url(url)
                    .get()
                    .addHeader("Authorization", "Bearer $token")
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string()

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful && body != null) {
                        try {
                            val rentals = parseRentals(body)
                            rentalAdapter.updateRentals(rentals)
                            if (rentals.isEmpty()) {
                                Toast.makeText(this@RentalHistoryActivity, "Chưa có lịch sử thuê xe", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Log.e("RentalHistoryActivity", "Parse error: ${e.message}")
                            Toast.makeText(this@RentalHistoryActivity, "Lỗi xử lý dữ liệu", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val errorMsg = body ?: "Lỗi tải lịch sử thuê xe"
                        Toast.makeText(this@RentalHistoryActivity, errorMsg, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e("RentalHistoryActivity", "Network error: ${e.message}")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@RentalHistoryActivity, "Lỗi kết nối server: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun parseRentals(json: String): List<Rental> {
        val gson = Gson()
        val type = object : TypeToken<List<Rental>>() {}.type
        return try {
            gson.fromJson(json, type)
        } catch (e: Exception) {
            Log.e("RentalHistoryActivity", "Parse error: ${e.message}")
            emptyList()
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
                Log.e("RentalHistoryActivity", "Token decode error: ${e.message}")
            }
        }
        return 0
    }
}
