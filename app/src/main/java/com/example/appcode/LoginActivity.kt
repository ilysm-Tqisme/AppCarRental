package com.example.appcode

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Base64
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class LoginActivity : AppCompatActivity() {
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val tvSignUpLink = findViewById<TextView>(R.id.tvSignUpLink)

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập email và mật khẩu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            login(email, password)
        }

        tvSignUpLink.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }
    }
    private fun login(email: String, password: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val url = "http://10.0.2.2:5000/api/auth/login" // Thay bằng URL thực tế nếu khác
                val client = OkHttpClient()
                val json = """
                    {
                        "email": "$email",
                        "password": "$password"
                    }
                """.trimIndent()
                val requestBody = json.toRequestBody("application/json".toMediaType())
                val request = Request.Builder()
                    .url(url)
                    .post(requestBody)
                    .build()
                val response = client.newCall(request).execute()
                val body = response.body?.string()

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful && body != null) {
                        val jsonObject = JSONObject(body)
                        val token = jsonObject.getString("token")
                        // Lưu token vào SharedPreferences
                        saveToken(token)
                        // Decode JWT để lấy userId
                        val userId = decodeUserIdFromToken(token)
                        if (userId != null) {
                            saveUserId(userId)
                        }
                        Toast.makeText(this@LoginActivity, "Đăng nhập thành công!", Toast.LENGTH_SHORT).show()
                        // Chuyển sang MainActivity
                        val intent = Intent(this@LoginActivity, TrangChuActivity::class.java)
                        startActivity(intent)
                        finish()
                    } else {
                        val errorMessage = body ?: "Lỗi không xác định"
                        Toast.makeText(this@LoginActivity, "Đăng nhập thất bại: $errorMessage", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@LoginActivity, "Kết nối thất bại: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun saveToken(token: String) {
        val sharedPref = getSharedPreferences("CarRentalApp", Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            putString("jwt_token", token)
            apply()
        }
    }

    private fun saveUserId(userId: Int) {
        val sharedPref = getSharedPreferences("CarRentalApp", Context.MODE_PRIVATE)
        with(sharedPref.edit()) {
            putInt("user_id", userId)
            apply()
        }
    }

    private fun decodeUserIdFromToken(token: String): Int? {
        try {
            val parts = token.split(".")
            if (parts.size != 3) return null

            val payload = parts[1]
            val decodedBytes = Base64.decode(payload, Base64.URL_SAFE)
            val decodedString = String(decodedBytes)
            val jsonObject = JSONObject(decodedString)

            // JWT claim có tên là "http://schemas.xmlsoap.org/ws/2005/05/identity/claims/nameidentifier" hoặc "nameid"
            val userIdString = jsonObject.optString("http://schemas.xmlsoap.org/ws/2005/05/identity/claims/nameidentifier", "")
                .takeIf { it.isNotEmpty() }
                ?: jsonObject.optString("nameid", "")

            return userIdString.takeIf { it.isNotEmpty() }?.toIntOrNull()
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}