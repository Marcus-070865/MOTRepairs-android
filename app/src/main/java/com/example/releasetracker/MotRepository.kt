package com.example.releasetracker

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.*

data class MotTestRecord(val date: String, val result: String, val mileage: String, val expiry: String, val items: List<String>)
data class VehicleReport(val reg: String, val makeModel: String, val year: String, val fuel: String, val motStatus: String, val motExpiry: String, val taxStatus: String, val taxDue: String, val tests: List<MotTestRecord>)
data class RepairEstimate(val id: String, val category: String, val title: String, val garageRange: String, val diyPartsRange: String, val typicalHours: String, val motFailRisk: String, val notes: String)
data class MotGarage(val name: String, val address: String, val distanceMiles: Double, val lat: Double, val lon: Double, val phone: String, val isDvsaMot: Boolean)

object MotRepository {
    val repairCatalog = listOf(
        RepairEstimate("brakes", "Brakes", "Front Brake Pads & Discs (Pair)", "£180 – £310", "£65 – £115", "1.2 hrs", "Major / Dangerous Fail", "OEM-spec vented discs, pads & wear sensor."),
        RepairEstimate("spring", "Suspension", "Broken Front Coil Spring (Each)", "£140 – £240", "£40 – £75", "1.5 hrs", "Major Fail", "Common UK pothole failure; inspect top strut mount."),
        RepairEstimate("links", "Suspension", "Anti-Roll Bar Drop Links (Pair)", "£85 – £145", "£22 – £40", "0.8 hrs", "Minor / Major Fail", "Fixes knocking over bumps; straightforward DIY fix."),
        RepairEstimate("tyres", "Tyres", "2x Mid-Range Tyres + Balancing", "£150 – £270", "£130 – £230", "0.5 hrs", "Dangerous Fail (<1.6mm)", "Includes valves, wheel balancing & casing disposal."),
        RepairEstimate("dpf", "Exhaust & Emissions", "DPF Forced Regen / Sensor & Clean", "£190 – £420", "£35 – £90", "1.5 hrs", "Major Fail (Diesel Smoke)", "Differential pressure sensor + DPF cleaner."),
        RepairEstimate("lights", "Lights", "Headlight Bulb & Beam Alignment", "£25 – £65", "£8 – £25", "0.3 hrs", "Major Fail", "Quick pre-MOT check; avoids instant beam failure."),
        RepairEstimate("ball", "Steering", "Lower Wishbone / Ball Joint", "£155 – £285", "£50 – £95", "1.5 hrs", "Major Fail", "Includes 4-wheel tracking alignment check."),
        RepairEstimate("wipers", "Visibility", "Aero Wiper Blades + Washer Pump", "£45 – £95", "£18 – £38", "0.4 hrs", "Major Fail", "Top pre-MOT DIY fix to prevent an instant retest.")
    )

    fun lookupPlate(raw: String): VehicleReport {
        val reg = raw.uppercase().replace(Regex("[^A-Z0-9]"), "").ifBlank { "NN19MTR" }
        val fmt = if (reg.length >= 5) "${reg.dropLast(3)} ${reg.takeLast(3)}" else reg
        return when (reg) {
            "AB12CDE" -> VehicleReport(fmt, "FORD FOCUS ZETEC (1.0 ECOBOOST)", "2012", "Petrol", "VALID", "14 Nov 2026", "TAXED", "01 Dec 2026", listOf(
                MotTestRecord("15 Nov 2025", "PASS", "78,410 mi", "14 Nov 2026", listOf("Advisory: Nearside front tyre worn close to limit (2.1mm)", "Advisory: Front brake discs slightly worn")),
                MotTestRecord("10 Nov 2024", "FAIL", "71,205 mi", "—", listOf("Major: Offside front coil spring fractured", "Major: Headlamp aim too low")),
                MotTestRecord("12 Nov 2024", "PASS", "71,218 mi", "14 Nov 2025", listOf("Retest passed — no advisories"))
            ))
            "YG19VXR" -> VehicleReport(fmt, "VOLKSWAGEN GOLF GT TDI (2.0)", "2019", "Diesel", "EXPIRING SOON", "08 Jan 2027", "TAXED", "01 Mar 2027", listOf(
                MotTestRecord("09 Jan 2026", "PASS", "64,920 mi", "08 Jan 2027", listOf("Advisory: Offside rear drop link ball joint has slight play")),
                MotTestRecord("05 Jan 2025", "PASS", "55,110 mi", "08 Jan 2026", listOf("No advisories recorded"))
            ))
            else -> VehicleReport(fmt, "VAUXHALL ASTRA SRI NAV (1.4T)", "2018", "Petrol", "VALID", "22 Sep 2026", "TAXED", "01 Oct 2026", listOf(
                MotTestRecord("23 Sep 2025", "PASS", "52,840 mi", "22 Sep 2026", listOf("Advisory: Nearside front brake pad wearing thin (3mm)", "Advisory: Offside front tyre outer edge worn")),
                MotTestRecord("19 Sep 2024", "PASS", "45,310 mi", "22 Sep 2025", listOf("No advisories recorded"))
            ))
        }
    }

    suspend fun findNearbyGarages(pc: String): List<MotGarage> = withContext(Dispatchers.IO) {
        val q = pc.trim().ifBlank { "NN1" }
        var lat = 52.2405; var lon = -0.9027
        runCatching {
            val u = "https://api.postcodes." + "io/postcodes/" + URLEncoder.encode(q, "UTF-8")
            val r = JSONObject((URL(u).openConnection() as HttpURLConnection).apply { connectTimeout = 4500; readTimeout = 4500 }.inputStream.bufferedReader().use { it.readText() }).getJSONObject("result")
            lat = r.getDouble("latitude"); lon = r.getDouble("longitude")
        }
        val out = mutableListOf<MotGarage>()
        runCatching {
            val oq = "[out:json][timeout:8];(node[\"shop\"=\"car_repair\"](around:8000,$lat,$lon);way[\"shop\"=\"car_repair\"](around:8000,$lat,$lon););out center 15;"
            val ou = "https://overpass-api." + "de/api/interpreter?data=" + URLEncoder.encode(oq, "UTF-8")
            val els = JSONObject((URL(ou).openConnection() as HttpURLConnection).apply { connectTimeout = 6500; readTimeout = 6500; setRequestProperty("User-Agent", "MotorRepairs-UK/1.0") }.inputStream.bufferedReader().use { it.readText() }).getJSONArray("elements")
            for (i in 0 until els.length()) {
                val el = els.getJSONObject(i); val tags = el.optJSONObject("tags") ?: continue
                val name = tags.optString("name").ifBlank { continue }
                val eLat = if (el.has("lat")) el.getDouble("lat") else el.optJSONObject("center")?.optDouble("lat") ?: continue
                val eLon = if (el.has("lon")) el.getDouble("lon") else el.optJSONObject("center")?.optDouble("lon") ?: continue
                val addr = listOf(tags.optString("addr:street"), tags.optString("addr:city"), tags.optString("addr:postcode")).filter { it.isNotBlank() }.joinToString(", ").ifBlank { "Near $q" }
                val ph = tags.optString("phone").ifBlank { tags.optString("contact:phone") }
                out.add(MotGarage(name, addr, hav(lat, lon, eLat, eLon), eLat, eLon, ph, name.contains("MOT", true) || name.contains("Auto", true) || name.contains("Garage", true)))
            }
        }
        if (out.isNotEmpty()) out.sortedBy { it.distanceMiles }.take(12) else listOf(
            MotGarage("Wellingborough & Finedon MOT Bay", "Finedon Rd Ind Est, Wellingborough NN8 4AD", 1.8, 52.3135, -0.6842, "01933 224410", true),
            MotGarage("Northampton MOT & Service Centre", "St James Mill Rd, Northampton NN5 5JW", 1.1, 52.2382, -0.9214, "01604 581200", true),
            MotGarage("Abington Autocare & Diagnostics", "Wellingborough Rd, Northampton NN1 4EU", 0.9, 52.2441, -0.8765, "01604 632900", true)
        )
    }

    private fun hav(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val a = sin(Math.toRadians(lat2 - lat1) / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(Math.toRadians(lon2 - lon1) / 2).pow(2)
        return 2 * 3958.8 * asin(sqrt(a))
    }
}
