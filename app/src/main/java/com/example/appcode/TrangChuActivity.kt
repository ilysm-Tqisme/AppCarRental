package com.example.appcode

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ImageButton
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.appcode.Adapter.VehicleAdapter
import com.example.appcode.Model.Brand
import com.example.appcode.Model.Vehicle
import com.example.appcode.Model.VehicleType
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class TrangChuActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var spinnerBrand: Spinner
    private lateinit var spinnerType: Spinner
    private lateinit var etSearch: TextInputEditText
    private lateinit var btnSearch: ImageButton
    private lateinit var btnHome: Button
    private lateinit var btnRentals: Button
    private lateinit var btnNotifications: Button
    private lateinit var btnProfile: Button
    private lateinit var vehicleAdapter: VehicleAdapter
    private var allVehicles = mutableListOf<Vehicle>()
    private var brands = listOf<Brand>()
    private var types = listOf<VehicleType>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_trang_chu)
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Kiểm tra đăng nhập
        val sharedPref = getSharedPreferences("CarRentalApp", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)
        if (token == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // Initialize views
        recyclerView = findViewById(R.id.recyclerViewVehicles)
        spinnerBrand = findViewById(R.id.spinnerBrand)
        spinnerType = findViewById(R.id.spinnerType)
        etSearch = findViewById(R.id.etSearch)
        btnSearch = findViewById(R.id.btnSearch)
        btnHome = findViewById(R.id.btnHome)
        btnRentals = findViewById(R.id.btnRentals)
        btnNotifications = findViewById(R.id.btnNotifications)
        btnProfile = findViewById(R.id.btnProfile)

        // Setup RecyclerView
        vehicleAdapter = VehicleAdapter(mutableListOf())
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = vehicleAdapter

        // Setup Bottom Navigation Buttons
        setupBottomButtons()

        // Setup Search
        setupSearch()

        // Load data
        fetchBrands()
        fetchTypes()
        fetchVehicles()
    }

    private fun setupBottomButtons() {
        btnHome.setOnClickListener {
            // Already on home page
        }
        btnHome.isSelected = true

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

    private fun setupSearch() {
        btnSearch.setOnClickListener {
            filterVehicles()
        }

        etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                filterVehicles()
                true
            } else {
                false
            }
        }

        spinnerBrand.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                filterVehicles()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerType.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                filterVehicles()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun filterVehicles() {
        val searchText = etSearch.text.toString().lowercase()
        val selectedBrand = if (spinnerBrand.selectedItemPosition > 0)
            brands[spinnerBrand.selectedItemPosition - 1].brandID else null
        val selectedType = if (spinnerType.selectedItemPosition > 0)
            types[spinnerType.selectedItemPosition - 1].typeID else null

        val filtered = allVehicles.filter { vehicle ->
            val matchesSearch = searchText.isEmpty() || 
                vehicle.vehicleName.lowercase().contains(searchText) ||
                vehicle.brandName.lowercase().contains(searchText) ||
                vehicle.typeName.lowercase().contains(searchText) ||
                vehicle.description?.lowercase()?.contains(searchText) == true
            val matchesBrand = selectedBrand == null || vehicle.brandID == selectedBrand
            val matchesType = selectedType == null || vehicle.typeID == selectedType
            
            matchesSearch && matchesBrand && matchesType
        }

        vehicleAdapter.updateVehicles(filtered)
    }

    private fun fetchBrands() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "http://10.0.2.2:5000/api/vehicles/brands"
                val client = OkHttpClient()
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful && body != null) {
                        try {
                            brands = parseBrands(body)
                            setupBrandSpinner()
                        } catch (e: Exception) {
                            Log.e("TrangChuActivity", "Parse brands error: ${e.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("TrangChuActivity", "Lỗi lấy hãng xe: ${e.message}")
            }
        }
    }

    private fun fetchTypes() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "http://10.0.2.2:5000/api/vehicles/types"
                val client = OkHttpClient()
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful && body != null) {
                        try {
                            types = parseTypes(body)
                            setupTypeSpinner()
                        } catch (e: Exception) {
                            Log.e("TrangChuActivity", "Parse types error: ${e.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("TrangChuActivity", "Lỗi lấy loại xe: ${e.message}")
            }
        }
    }

    private fun fetchVehicles() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "http://10.0.2.2:5000/api/vehicles"
                val client = OkHttpClient()
                val request = Request.Builder().url(url).build()
                val response = client.newCall(request).execute()
                val body = response.body?.string()

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful && !body.isNullOrEmpty()) {
                        try {
                            allVehicles.clear()
                            allVehicles.addAll(parseVehicles(body))
                            filterVehicles() // Apply filter immediately
                            Log.d("TrangChuActivity", "Loaded ${allVehicles.size} vehicles")
                        } catch (e: Exception) {
                            Log.e("TrangChuActivity", "Parse vehicles error: ${e.message}")
                            Toast.makeText(this@TrangChuActivity, "Lỗi xử lý dữ liệu", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Log.e("TrangChuActivity", "Failed to fetch vehicles: ${response.code}")
                    }
                }
            } catch (e: Exception) {
                Log.e("TrangChuActivity", "Network error: ${e.message}")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@TrangChuActivity, "Lỗi kết nối server", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun parseBrands(json: String): List<Brand> {
        return try {
            Gson().fromJson(json, Array<Brand>::class.java).toList()
        } catch (e: Exception) {
            Log.e("TrangChuActivity", "Parse brands error: ${e.message}")
            emptyList()
        }
    }

    private fun parseTypes(json: String): List<VehicleType> {
        return try {
            Gson().fromJson(json, Array<VehicleType>::class.java).toList()
        } catch (e: Exception) {
            Log.e("TrangChuActivity", "Parse types error: ${e.message}")
            emptyList()
        }
    }

    private fun parseVehicles(json: String): List<Vehicle> {
        val gson = Gson()
        val type = object : TypeToken<List<Vehicle>>() {}.type
        return try {
            gson.fromJson(json, type)
        } catch (e: Exception) {
            Log.e("TrangChuActivity", "Parse vehicles error: ${e.message}")
            emptyList()
        }
    }

    private fun setupBrandSpinner() {
        val brandNames = mutableListOf("Tất cả hãng xe")
        brandNames.addAll(brands.map { it.brandName })
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, brandNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerBrand.adapter = adapter
    }

    private fun setupTypeSpinner() {
        val typeNames = mutableListOf("Tất cả loại xe")
        typeNames.addAll(types.map { it.typeName })
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, typeNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerType.adapter = adapter
    }
}
