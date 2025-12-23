package com.example.appcode

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        val btnTest = findViewById<Button>(R.id.btnTest)
        val tvResult = findViewById<TextView>(R.id.tvResult)

        btnTest.setOnClickListener {
            tvResult.text = "Đang kiểm tra kết nối..."
            testApi(tvResult)
        }

        // Kiểm tra nếu chưa đăng nhập, chuyển về LoginActivity
        val sharedPref = getSharedPreferences("CarRentalApp", Context.MODE_PRIVATE)
        val token = sharedPref.getString("jwt_token", null)
        if (token == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
        Event();
    }
    private fun Event()
    {
        val btnGoLogin = findViewById<Button>(R.id.btnGoLogin)
        // Bắt sự kiện click để chuyển màn hình
        btnGoLogin.setOnClickListener {
            // Intent để chuyển sang LoginActivity
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right)
        }
    }

    private fun testApi(tvResult: TextView) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // ⚠️ Dùng 10.0.2.2 thay cho localhost khi chạy trên emulator
                val url = "http://10.0.2.2:5000/api/test"

                val client = OkHttpClient()
                val request = Request.Builder()
                    .url(url)
                    .build()

                val response = client.newCall(request).execute()
                val body = response.body?.string()

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        tvResult.text = "Thành công!\\nPhản hồi: $body"
                    } else {
                        tvResult.text = "Lỗi HTTP ${response.code}"
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    tvResult.text = "Kết nối thất bại: ${e.message}"
                }
            }
        }
    }

}