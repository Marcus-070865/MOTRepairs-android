package com.beacon.motorrepairs

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class VehicleRecord(
    val id: String = java.util.UUID.randomUUID().toString(),
    val vrm: String,
    val makeModel: String,
    val year: Int,
    val fuelType: String,
    val colour: String,
    val mileage: Int,
    val motExpiry: String,
    val taxDueDate: String,
    val insuranceRenewal: String,
    val taxStatus: String = "Taxed",
    val motStatus: String = "Valid",
    val lastAdvisories: List<String> = emptyList(),
    val breakdownProvider: String = "",
    val breakdownPolicyNumber: String = "",
    val insurancePolicyNumber: String = ""
)

class GarageStore(context: Context) {
    private val prefs = context.getSharedPreferences("motorrepairs_garage", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun loadVehicles(): List<VehicleRecord> {
        val raw = prefs.getString(KEY_VEHICLES, null)
        if (raw.isNullOrBlank()) {
            val defaults = listOf(
                VehicleRecord(
                    vrm = "AB19 XYZ",
                    makeModel = "Ford Focus 1.0 EcoBoost",
                    year = 2019,
                    fuelType = "Petrol",
                    colour = "Magnetic Grey",
                    mileage = 48250,
                    motExpiry = LocalDate.now().plusDays(24).toString(),
                    taxDueDate = LocalDate.now().plusDays(68).toString(),
                    insuranceRenewal = LocalDate.now().plusDays(112).toString(),
                    lastAdvisories = listOf(
                        "Nearside Front Brake pad(s) wearing thin (1.1.13 (a) (ii))",
                        "Offside Rear Tyre slightly damaged/cracking or perishing (5.2.3 (d) (ii))"
                    ),
                    breakdownProvider = "AA",
                    breakdownPolicyNumber = "AA-UK-849201"
                )
            )
            saveVehicles(defaults)
            return defaults
        }
        return runCatching {
            val type = object : TypeToken<List<VehicleRecord>>() {}.type
            gson.fromJson<List<VehicleRecord>>(raw, type) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun saveVehicles(list: List<VehicleRecord>) {
        prefs.edit().putString(KEY_VEHICLES, gson.toJson(list)).apply()
    }

    fun upsertVehicle(vehicle: VehicleRecord): List<VehicleRecord> {
        val current = loadVehicles().toMutableList()
        val idx = current.indexOfFirst { it.id == vehicle.id || it.vrm.equals(vehicle.vrm, ignoreCase = true) }
        if (idx >= 0) {
            current[idx] = vehicle.copy(id = current[idx].id)
        } else {
            current.add(0, vehicle)
        }
        saveVehicles(current)
        return current
    }

    fun deleteVehicle(id: String): List<VehicleRecord> {
        val updated = loadVehicles().filterNot { it.id == id }
        saveVehicles(updated)
        return updated
    }

    companion object {
        private const val KEY_VEHICLES = "saved_vehicles_v1"

        fun daysUntil(isoDate: String): Long? {
            return runCatching {
                val target = LocalDate.parse(isoDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
                ChronoUnit.DAYS.between(LocalDate.now(), target)
            }.getOrNull()
        }

        fun formatUkDate(isoDate: String): String {
            return runCatching {
                val d = LocalDate.parse(isoDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
                d.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
            }.getOrDefault(isoDate)
        }
    }
}
