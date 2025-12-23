package com.example.appcode.Adapter

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.appcode.Model.Vehicle
import com.example.appcode.R
import com.example.appcode.VehicleDetailActivity

class VehicleAdapter(private var vehicles: List<Vehicle>) :
    RecyclerView.Adapter<VehicleAdapter.VehicleViewHolder>() {

    var onItemClick: ((Vehicle) -> Unit)? = null

    fun updateVehicles(newVehicles: List<Vehicle>) {
        vehicles = newVehicles
        notifyDataSetChanged()
    }

    class VehicleViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivVehicleImage: ImageView = itemView.findViewById(R.id.ivVehicleImage)
        val tvVehicleName: TextView = itemView.findViewById(R.id.tvVehicleName)
        val tvBrandType: TextView = itemView.findViewById(R.id.tvBrandType)
        val tvPricePerDay: TextView = itemView.findViewById(R.id.tvPricePerDay)
        val tvSeats: TextView = itemView.findViewById(R.id.tvSeats)
        val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VehicleViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_vehicle, parent, false)
        return VehicleViewHolder(view)
    }

    override fun onBindViewHolder(holder: VehicleViewHolder, position: Int) {
        val vehicle = vehicles[position]
        holder.tvVehicleName.text = vehicle.vehicleName
        holder.tvBrandType.text = "${vehicle.brandName} • ${vehicle.typeName}"
        holder.tvPricePerDay.text = "${vehicle.pricePerDay.toInt()} VNĐ/ngày"
        holder.tvSeats.text = "${vehicle.seats ?: 0} chỗ"
        holder.tvDescription.text = vehicle.description ?: "Không có mô tả"
        holder.tvStatus.text = when {
            vehicle.status == "Available" && (vehicle.isActive == true) -> "Có sẵn"
            vehicle.isActive == false -> "Ngưng hoạt động"
            else -> vehicle.status ?: "Không xác định"
        }

        Glide.with(holder.itemView.context)
            .load(getImageUrl(vehicle.vehicleImage))
            .placeholder(R.drawable.ic_car_placeholder)
            .error(R.drawable.ic_car_placeholder)
            .into(holder.ivVehicleImage)

        // Set click listener
        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, VehicleDetailActivity::class.java)
            intent.putExtra("vehicleId", vehicle.vehicleID)
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = vehicles.size

    private fun getImageUrl(imagePath: String?): String {
        if (imagePath.isNullOrEmpty()) {
            return ""
        }
        return if (imagePath.startsWith("http")) {
            imagePath
        } else {
            "http://10.0.2.2:5000${imagePath}"
        }
    }
}
