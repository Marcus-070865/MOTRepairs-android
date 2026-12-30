package com.beacon.motorrepairs

import java.time.LocalDate
import kotlin.math.abs

data class RepairEstimate(
    val id: String,
    val category: String,
    val title: String,
    val indyLowGbp: Int,
    val indyHighGbp: Int,
    val dealerLowGbp: Int,
    val dealerHighGbp: Int,
    val labourHours: String,
    val urgency: String,
    val motFailRisk: Boolean,
    val notes: String
)

data class BreakdownContact(
    val name: String,
    val phone: String,
    val subtitle: String,
    val isEmergency: Boolean = false
)

class MotRepository {

    fun lookupUkVrm(rawVrm: String): VehicleRecord {
        val clean = rawVrm.uppercase().replace("[^A-Z0-9]".toRegex(), "")
        val formatted = if (clean.length == 7) {
            "${clean.substring(0, 4)} ${clean.substring(4)}"
        } else {
            rawVrm.uppercase().trim()
        }

        val presets = mapOf(
            "AB19XYZ" to VehicleRecord(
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
                    "Nearside Front Brake pad(s) wearing thin",
                    "Offside Rear Tyre slightly damaged/cracking or perishing"
                )
            ),
            "LD21MOT" to VehicleRecord(
                vrm = "LD21 MOT",
                makeModel = "Volkswagen Golf 1.5 TSI Life",
                year = 2021,
                fuelType = "Petrol",
                colour = "Pure White",
                mileage = 31900,
                motExpiry = LocalDate.now().plusDays(142).toString(),
                taxDueDate = LocalDate.now().plusDays(19).toString(),
                insuranceRenewal = LocalDate.now().plusDays(85).toString(),
                lastAdvisories = listOf("Windscreen wiper blade defective (minor)")
            ),
            "W11SOS" to VehicleRecord(
                vrm = "W11 SOS",
                makeModel = "Vauxhall Corsa 1.2 Design",
                year = 2018,
                fuelType = "Petrol",
                colour = "Quantum Grey",
                mileage = 62400,
                motExpiry = LocalDate.now().minusDays(4).toString(),
                taxDueDate = LocalDate.now().plusDays(45).toString(),
                insuranceRenewal = LocalDate.now().plusDays(15).toString(),
                motStatus = "Expired",
                lastAdvisories = listOf(
                    "Offside Front Coil spring corroded",
                    "Exhaust emits slight blue smoke under acceleration"
                )
            )
        )

        presets[clean]?.let { return it }

        val hash = abs(clean.hashCode())
        val models = listOf(
            Triple("Ford Fiesta 1.0T Titanium", "Petrol", "Frozen White"),
            Triple("Nissan Qashqai 1.3 DiG-T", "Petrol", "Pearl Black"),
            Triple("BMW 320d M Sport", "Diesel", "Mineral Grey"),
            Triple("Toyota Yaris 1.5 Hybrid", "Hybrid", "Decuma Grey"),
            Triple("Kia Sportage 1.6 CRDi", "Diesel", "Infra Red"),
            Triple("Hyundai Ioniq 5 73kWh", "Electric", "Cyber Grey")
        )
        val picked = models[hash % models.size]
        val inferredYear = inferYearFromUkPlate(clean) ?: (2016 + (hash % 9))

        return VehicleRecord(
            vrm = formatted.ifBlank { "YK20 UKR" },
            makeModel = picked.first,
            year = inferredYear,
            fuelType = picked.second,
            colour = picked.third,
            mileage = 24000 + (hash % 58000),
            motExpiry = LocalDate.now().plusDays((12 + (hash % 320)).toLong()).toString(),
            taxDueDate = LocalDate.now().plusDays((18 + ((hash / 7) % 300)).toLong()).toString(),
            insuranceRenewal = LocalDate.now().plusDays((25 + ((hash / 13) % 330)).toLong()).toString(),
            lastAdvisories = listOf(
                "Nearside Front Tyre worn close to legal limit/worn on edge (5.2.3 (e))",
                "Front Brake disc worn, pitted or scored, but not seriously weakened (1.1.14 (a) (ii))"
            )
        )
    }

    private fun inferYearFromUkPlate(clean: String): Int? {
        if (clean.length < 4) return null
        val ageCode = clean.substring(2, 4).toIntOrNull() ?: return null
        return when {
            ageCode in 1..49 -> 2000 + ageCode
            ageCode in 51..99 -> 2000 + (ageCode - 50)
            else -> null
        }
    }

    fun getRepairEstimates(): List<RepairEstimate> = listOf(
        RepairEstimate("mot_test", "MOT & Servicing", "Class 4 MOT Test (Statutory Max £54.85)", 35, 55, 50, 55, "0.8 hrs", "Routine", true, "DVSA statutory max fee is £54.85. Many UK independents offer £35–£45 with free retest."),
        RepairEstimate("full_service", "MOT & Servicing", "Full Annual Service (Oil, Air, Cabin & Plugs)", 180, 290, 320, 490, "2.0 hrs", "Routine", false, "Recommended every 12 months or 10,000–12,000 miles."),
        RepairEstimate("front_pads_discs", "Brakes", "Front Brake Pads & Discs (Pair)", 190, 310, 340, 520, "1.5 hrs", "Immediate", true, "Pads below 1.5mm or scored discs are an instant MOT failure."),
        RepairEstimate("rear_pads", "Brakes", "Rear Brake Pads (Electric Parking Brake)", 115, 185, 195, 290, "1.0 hr", "Soon", true, "Requires OBD diagnostic wind-back tool on electronic handbrakes."),
        RepairEstimate("clutch_kit", "Clutch & Gearbox", "3-Piece Clutch Kit Replacement", 450, 750, 850, 1350, "4.5 hrs", "Immediate", false, "Add £300–£550 if Dual-Mass Flywheel (DMF) is also worn."),
        RepairEstimate("cambelt_waterpump", "Engine", "Timing Belt (Cambelt) & Water Pump Kit", 390, 620, 680, 1050, "3.5 hrs", "Soon", false, "Replace every 5 years / 60k–80k miles to prevent engine failure."),
        RepairEstimate("coil_spring", "Suspension & Steering", "Front or Rear Coil Spring (Single Corner)", 120, 195, 210, 320, "1.2 hrs", "Immediate", true, "Snapped or corroded coil springs are a top UK pothole MOT failure."),
        RepairEstimate("wishbone_arm", "Suspension & Steering", "Front Lower Suspension Wishbone / Control Arm", 145, 240, 260, 410, "1.5 hrs", "Soon", true, "Includes ball joint & bushes; recommend 4-wheel alignment afterwards."),
        RepairEstimate("dpf_clean", "Exhaust & Emissions", "DPF Forced Regen & Sensor / Deep Clean", 160, 340, 350, 650, "2.0 hrs", "Soon", true, "Blocked DPF or visible smoke fails the UK diesel MOT smoke test."),
        RepairEstimate("battery_agm", "Electrical", "Stop/Start AGM / EFB Car Battery + Coding", 135, 215, 220, 330, "0.5 hrs", "Immediate", false, "Requires BMS battery registration via diagnostic tool."),
        RepairEstimate("tyre_midrange", "Tyres", "Mid-Range Tyre Fitted & Balanced (Per Corner)", 75, 135, 110, 185, "0.4 hrs", "Immediate", true, "UK legal minimum tread depth is 1.6mm across central three-quarters.")
    )

    fun decodeAdvisory(advisoryText: String): Pair<String, RepairEstimate?> {
        val lower = advisoryText.lowercase()
        val all = getRepairEstimates()
        return when {
            "brake pad" in lower || "brake disc" in lower ->
                "High Priority — Book brake inspection within 500 miles" to all.find { it.id == "front_pads_discs" }
            "tyre" in lower ->
                "High Priority — Check tread depth (>1.6mm legal min) & sidewalls" to all.find { it.id == "tyre_midrange" }
            "coil spring" in lower || "shock" in lower ->
                "Immediate — Corroded/cracked springs can snap over potholes" to all.find { it.id == "coil_spring" }
            "wishbone" in lower || "suspension arm" in lower || "ball joint" in lower || "bush" in lower ->
                "Moderate — Monitor knocking over bumps; alignment needed after repair" to all.find { it.id == "wishbone_arm" }
            "smoke" in lower || "dpf" in lower || "emissions" in lower || "exhaust" in lower ->
                "Moderate — Risk of MOT emissions failure if ignored" to all.find { it.id == "dpf_clean" }
            else ->
                "Monitor — Keep an eye on this item before your next MOT" to all.find { it.id == "full_service" }
        }
    }

    fun getBreakdownContacts(): List<BreakdownContact> = listOf(
        BreakdownContact("999 Emergency Services", "999", "Hard shoulder / live lane danger or injury", isEmergency = true),
        BreakdownContact("National Highways", "03001235000", "Stranded on a UK Smart Motorway / A-road", isEmergency = true),
        BreakdownContact("AA Breakdown UK", "03330046044", "24/7 UK Roadside Assistance"),
        BreakdownContact("RAC Breakdown UK", "03332000999", "24/7 UK Roadside Rescue"),
        BreakdownContact("Green Flag Breakdown", "03452461557", "24/7 UK Recovery Network"),
        BreakdownContact("Start Rescue UK", "01206655000", "24/7 Breakdown Assistance")
    )
}
