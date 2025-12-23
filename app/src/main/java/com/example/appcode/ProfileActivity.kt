package com.example.appcode

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.bumptech.glide.Glide
import com.example.appcode.Model.UserProfile
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.Gson
import de.hdodenhof.circleimageview.CircleImageView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class ProfileActivity : AppCompatActivity() {
    private lateinit var ivAvatar: CircleImageView
    private lateinit var etFullName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPhone: TextInputEditText
    private lateinit var etAddress: TextInputEditText
    private lateinit var etOldPassword: TextInputEditText
    private lateinit var etNewPassword: TextInputEditText
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var btnUpdateProfile: Button
    private lateinit var btnChangePassword: Button
    private lateinit var btnChangeAvatar: Button
    private lateinit var btnViewRentalHistory: Button
    private lateinit var btnLogout: Button
    private lateinit var btnHome: Button
    private lateinit var btnRentals: Button
    private lateinit var btnNotifications: Button
    private lateinit var btnProfile: Button

    private var userId: Int = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_profile)
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize views
        try {
            ivAvatar = findViewById(R.id.ivAvatar)
            etFullName = findViewById(R.id.etFullName)
            etEmail = findViewById(R.id.etEmail)
            etPhone = findViewById(R.id.etPhone)
            etAddress = findViewById(R.id.etAddress)
            etOldPassword = findViewById(R.id.etOldPassword)
            etNewPassword = findViewById(R.id.etNewPassword)
            etConfirmPassword = findViewById(R.id.etConfirmPassword)
            btnUpdateProfile = findViewById(R.id.btnUpdateProfile)
            btnChangePassword = findViewById(R.id.btnChangePassword)
            btnChangeAvatar = findViewById(R.id.btnChangeAvatar)
            btnViewRentalHistory = findViewById(R.id.btnViewRentalHistory)
            btnLogout = findViewById(R.id.btnLogout)
            btnHome = findViewById(R.id.btnHome)
            btnRentals = findViewById(R.id.btnRentals)
            btnNotifications = findViewById(R.id.btnNotifications)
            btnProfile = findViewById(R.id.btnProfile)
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Error initializing views: ${e.message}")
            Toast.makeText(this, "Lỗi khởi tạo giao diện", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Get userId from SharedPreferences or decode from token
        userId = getUserIdFromTokenOrSharedPref()
        if (userId == 0) {
            Toast.makeText(this, "Không tìm thấy thông tin người dùng. Vui lòng đăng nhập lại.", Toast.LENGTH_SHORT).show()
            logout()
            return
        }

        // Setup Bottom Navigation Buttons
        setupBottomButtons()

        // Setup events
        setupEvents()

        // Load profile data
        fetchProfile()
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
            // Already on profile page
        }
        btnProfile.isSelected = true
    }

    private fun setupEvents() {
        btnUpdateProfile.setOnClickListener { updateProfile() }
        btnChangePassword.setOnClickListener { changePassword() }
        btnChangeAvatar.setOnClickListener { pickImage() }
        btnViewRentalHistory.setOnClickListener { viewRentalHistory() }
        btnLogout.setOnClickListener { logout() }
    }

    private fun fetchProfile() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "http://10.0.2.2:5000/api/profile/$userId"
                val client = OkHttpClient()
                val token = getToken()
                
                if (token.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@ProfileActivity, "Phiên đăng nhập đã hết hạn", Toast.LENGTH_SHORT).show()
                        logout()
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
                            val profile = Gson().fromJson(body, UserProfile::class.java)
                            displayProfile(profile)
                        } catch (e: Exception) {
                            Log.e("ProfileActivity", "Parse error: ${e.message}")
                            Toast.makeText(this@ProfileActivity, "Lỗi xử lý dữ liệu", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val errorMsg = body ?: "Lỗi tải thông tin"
                        Toast.makeText(this@ProfileActivity, errorMsg, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e("ProfileActivity", "Network error: ${e.message}")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ProfileActivity, "Lỗi kết nối server: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun displayProfile(profile: UserProfile) {
        etFullName.setText(profile.fullName)
        etEmail.setText(profile.email)
        etPhone.setText(profile.phone ?: "")
        etAddress.setText(profile.address ?: "")

        // Load avatar image
        if (!profile.profileImage.isNullOrEmpty()) {
            Glide.with(this)
                .load("http://10.0.2.2:5000${profile.profileImage}")
                .placeholder(R.drawable.ic_car_placeholder)
                .error(R.drawable.ic_car_placeholder)
                .into(ivAvatar)
        }
    }

    private fun updateProfile() {
        val fullName = etFullName.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        val address = etAddress.text.toString().trim()

        if (fullName.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập họ và tên", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "http://10.0.2.2:5000/api/profile/$userId"
                val client = OkHttpClient()

                // API backend requires [FromForm], so use MultipartBody
                val requestBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart("fullName", fullName)
                    .addFormDataPart("phone", phone)
                    .addFormDataPart("address", address)
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .put(requestBody)
                    .addHeader("Authorization", "Bearer ${getToken()}")
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string()

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@ProfileActivity, "Cập nhật thành công", Toast.LENGTH_SHORT).show()
                        fetchProfile() // Reload profile after update
                    } else {
                        val errorMessage = body ?: "Cập nhật thất bại"
                        Toast.makeText(this@ProfileActivity, errorMessage, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e("ProfileActivity", "Update error: ${e.message}")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ProfileActivity, "Lỗi kết nối server", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun changePassword() {
        val oldPassword = etOldPassword.text.toString()
        val newPassword = etNewPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        if (oldPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            Toast.makeText(this, "Vui lòng điền đầy đủ thông tin", Toast.LENGTH_SHORT).show()
            return
        }

        if (newPassword.length < 8 || newPassword.length > 16) {
            Toast.makeText(this, "Mật khẩu phải từ 8 - 16 ký tự", Toast.LENGTH_SHORT).show()
            return
        }

        if (newPassword != confirmPassword) {
            Toast.makeText(this, "Mật khẩu mới không khớp", Toast.LENGTH_SHORT).show()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "http://10.0.2.2:5000/api/auth/change-password"
                val client = OkHttpClient()

                val json = """
                    {
                        "oldPassword": "$oldPassword",
                        "newPassword": "$newPassword",
                        "confirmNewPassword": "$confirmPassword"
                    }
                """.trimIndent()

                val request = Request.Builder()
                    .url(url)
                    .post(json.toRequestBody("application/json".toMediaType()))
                    .addHeader("Authorization", "Bearer ${getToken()}")
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string()

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@ProfileActivity, "Đổi mật khẩu thành công", Toast.LENGTH_SHORT).show()
                        etOldPassword.text?.clear()
                        etNewPassword.text?.clear()
                        etConfirmPassword.text?.clear()
                    } else {
                        val errorMsg = try {
                            JSONObject(body ?: "").getString("message")
                        } catch (e: Exception) {
                            body ?: "Đổi mật khẩu thất bại"
                        }
                        Toast.makeText(this@ProfileActivity, errorMsg, Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e("ProfileActivity", "Change password error: ${e.message}")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ProfileActivity, "Lỗi kết nối server", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun pickImage() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
        }
        startActivityForResult(intent, PICK_IMAGE_REQUEST)
    }

    private fun uploadAvatar(imageUri: Uri) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val file = createFileFromUri(imageUri)
                val url = "http://10.0.2.2:5000/api/profile/$userId/avatar"
                val client = OkHttpClient()

                val requestBody = MultipartBody.Builder()
                    .setType(MultipartBody.FORM)
                    .addFormDataPart(
                        "avatar",
                        file.name,
                        file.asRequestBody("image/*".toMediaType())
                    )
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .put(requestBody)
                    .addHeader("Authorization", "Bearer ${getToken()}")
                    .build()

                val response = client.newCall(request).execute()

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@ProfileActivity, "Cập nhật ảnh thành công", Toast.LENGTH_SHORT).show()
                        fetchProfile() // Reload profile
                    } else {
                        Toast.makeText(this@ProfileActivity, "Cập nhật ảnh thất bại", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e("ProfileActivity", "Upload avatar error: ${e.message}")
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ProfileActivity, "Lỗi kết nối server", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun createFileFromUri(uri: Uri): File {
        val contentResolver = contentResolver
        val inputStream = contentResolver.openInputStream(uri) ?: throw Exception("Không thể mở file")
        val fileName = getFileName(uri) ?: "avatar_${System.currentTimeMillis()}.jpg"
        val file = File(cacheDir, fileName)
        FileOutputStream(file).use { output ->
            inputStream.copyTo(output)
        }
        return file
    }

    private fun getFileName(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    result = cursor.getString(nameIndex)
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != -1 && cut != null) result = result?.substring(cut + 1)
        }
        return result
    }

    private fun viewRentalHistory() {
        val intent = Intent(this, RentalHistoryActivity::class.java)
        intent.putExtra("userId", userId)
        startActivity(intent)
    }

    private fun logout() {
        getSharedPreferences("CarRentalApp", Context.MODE_PRIVATE).edit().clear().apply()
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finishAffinity()
    }

    private fun getToken(): String {
        return getSharedPreferences("CarRentalApp", Context.MODE_PRIVATE)
            .getString("jwt_token", "") ?: ""
    }

    private fun getUserIdFromTokenOrSharedPref(): Int {
        val sharedPref = getSharedPreferences("CarRentalApp", Context.MODE_PRIVATE)
        // Try to get from SharedPreferences first
        val userId = sharedPref.getInt("user_id", 0)
        if (userId != 0) return userId

        // If not found, decode from token
        val token = getToken()
        if (token.isNotEmpty()) {
            val decodedUserId = decodeUserIdFromToken(token)
            if (decodedUserId != null) {
                // Save back to SharedPreferences
                sharedPref.edit().putInt("user_id", decodedUserId).apply()
                return decodedUserId
            }
        }

        return 0
    }

    private fun decodeUserIdFromToken(token: String): Int? {
        try {
            val parts = token.split(".")
            if (parts.size != 3) return null

            val payload = parts[1]
            val decodedBytes = Base64.decode(payload, Base64.URL_SAFE)
            val decodedString = String(decodedBytes)
            val jsonObject = JSONObject(decodedString)

            // JWT claim name is "http://schemas.xmlsoap.org/ws/2005/05/identity/claims/nameidentifier"
            val userIdString = jsonObject.optString("http://schemas.xmlsoap.org/ws/2005/05/identity/claims/nameidentifier", "")
                .takeIf { it.isNotEmpty() }
                ?: jsonObject.optString("nameid", "")

            return userIdString.takeIf { it.isNotEmpty() }?.toIntOrNull()
        } catch (e: Exception) {
            Log.e("ProfileActivity", "Token decode error: ${e.message}")
            return null
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            data.data?.let { uri -> uploadAvatar(uri) }
        }
    }

    companion object {
        private const val PICK_IMAGE_REQUEST = 1
    }
}
