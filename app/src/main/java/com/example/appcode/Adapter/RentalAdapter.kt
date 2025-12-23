package com.example.appcode.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.appcode.Model.Rental
import com.example.appcode.R
import java.text.SimpleDateFormat
import java.util.*

class RentalAdapter(private var rentals: List<Rental>) :
    RecyclerView.Adapter<RentalAdapter.RentalViewHolder>() {

    fun updateRentals(newRentals: List<Rental>) {
        rentals = newRentals
        notifyDataSetChanged()
    }

    class RentalViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvVehicleName: TextView = itemView.findViewById(R.id.tvVehicleName)
        val tvRentalDate: TextView = itemView.findViewById(R.id.tvRentalDate)
        val tvReturnDate: TextView = itemView.findViewById(R.id.tvReturnDate)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        val tvTotalPrice: TextView = itemView.findViewById(R.id.tvTotalPrice)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RentalViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_rental, parent, false)
        return RentalViewHolder(view)
    }

    override fun onBindViewHolder(holder: RentalViewHolder, position: Int) {
        val rental = rentals[position]
        holder.tvVehicleName.text = rental.vehicleName
        holder.tvRentalDate.text = "Ngày mượn: ${formatDate(rental.rentalDate)}"
        holder.tvReturnDate.text = "Ngày trả: ${formatDate(rental.returnDate)}"
        holder.tvStatus.text = getStatusText(rental.status)
        holder.tvTotalPrice.text = "${rental.totalPrice.toInt()} VNĐ"
    }

    override fun getItemCount(): Int = rentals.size

    private fun formatDate(dateString: String): String {
        return try {
            // Parse ISO 8601 format: "2024-01-15T00:00:00"
            val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            val outputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = inputFormat.parse(dateString) ?: return dateString
            outputFormat.format(date)
        } catch (e: Exception) {
            dateString
        }
    }

    private fun getStatusText(status: String): String {
        return when (status.lowercase()) {
            "pending" -> "Chờ duyệt"
            "approved" -> "Đã duyệt"
            "active" -> "Đang thuê"
            "completed" -> "Hoàn thành"
            "rejected" -> "Bị từ chối"
            "cancelled" -> "Đã hủy"
            else -> status
        }
    }
}


