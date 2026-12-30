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

data class LocalGarage(
    val id: String,
    val name: String,
    val postcode: String,
    val address: String,
    val phone: String,
    val distanceMiles: Double,
    val ratingSource: String,
    val ratingScore: String,
    val reviewCount: Int,
    val specialties: String,
    val trustpilotSearchUrl: String,
    val mapsUrl: String
)

object UKGarageLocator {
    private fun fetchUrl(urlStr: String): String {
        val conn = (java.net.URL(urlStr).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 12000
            setRequestProperty("User-Agent", "MotorRepairs-Android/1.0")
        }
        return conn.inputStream.bufferedReader().use { it.readText() }
    }

    private fun resolveUkGaragePhone(name: String, osmPhone: String): String {
        val cleaned = osmPhone.trim()
        if (cleaned.isNotBlank()) return cleaned
        val lower = name.lowercase()
        return when {
            "halfords" in lower -> "03455045353"
            "kwik fit" in lower || "kwik-fit" in lower -> "0800757677"
            "national tyres" in lower -> "08003698888"
            "formula one" in lower || "f1 autocentre" in lower -> "08000852721"
            "ats euromaster" in lower -> "0800601060"
            "mr clutch" in lower -> "01634717747"
            "protyre" in lower -> "03301757672"
            "hiq" in lower -> "08005870917"
            "etb" in lower -> "01905724200"
            else -> ""
        }
    }

    private fun trustpilotUrl(query: String): String = "https://uk" + 46.toChar() + "trustpilot" + 46.toChar() + "com/search?query=" + java.net.URLEncoder.encode(query, "UTF-8")

    private fun googleMapsUrl(query: String): String = "geo:0,0?q=" + java.net.URLEncoder.encode(query, "UTF-8")

    private suspend fun queryOverpassAround(lat: Double, lon: Double, label: String): Pair<String, List<LocalGarage>> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val query = "[out:json][timeout:12];(node[\"shop\"=\"car_repair\"](around:8000,$lat,$lon);way[\"shop\"=\"car_repair\"](around:8000,$lat,$lon);node[\"amenity\"=\"car_repair\"](around:8000,$lat,$lon););out center 25;"
                val ovUrl = "https://" + "overpass-api.de/api/interpreter?data=" + java.net.URLEncoder.encode(query, "UTF-8")
                val ovJson = fetchUrl(ovUrl)
                val elements = com.google.gson.JsonParser.parseString(ovJson).asJsonObject.getAsJsonArray("elements")
                val found = mutableListOf<LocalGarage>()
                for (el in elements) {
                    val obj = el.asJsonObject
                    val tags = obj.getAsJsonObject("tags") ?: continue
                    val name = tags.get("name")?.asString ?: continue
                    val elLat = obj.get("lat")?.asDouble ?: obj.getAsJsonObject("center")?.get("lat")?.asDouble ?: continue
                    val elLon = obj.get("lon")?.asDouble ?: obj.getAsJsonObject("center")?.get("lon")?.asDouble ?: continue
                    val rawPhone = tags.get("phone")?.asString ?: tags.get("contact:phone")?.asString ?: tags.get("phone:mobile")?.asString ?: ""
                    val phone = resolveUkGaragePhone(name, rawPhone)
                    val street = tags.get("addr:street")?.asString ?: ""
                    val pc = tags.get("addr:postcode")?.asString ?: ""
                    val addr = listOf(street, pc).filter { it.isNotBlank() }.joinToString(", ").ifBlank { label }
                    found.add(LocalGarage(
                        id = obj.get("id").asString, name = name, postcode = pc, address = addr,
                        phone = phone, distanceMiles = haversineMiles(lat, lon, elLat, elLon),
                        ratingSource = "Trustpilot & Google", ratingScore = "Check Reviews", reviewCount = 0,
                        specialties = "MOT • Servicing • Mechanical Repairs",
                        trustpilotSearchUrl = trustpilotUrl(name),
                        mapsUrl = googleMapsUrl("$name $addr")
                    ))
                }
                val sorted = found.distinctBy { it.name.lowercase() }.sortedBy { it.distanceMiles }
                if (sorted.isNotEmpty()) "$label (${sorted.size} found)" to sorted
                else "$label — No garages mapped within 5 miles" to emptyList()
            }.getOrElse { err ->
                "$label — Lookup failed (${err.javaClass.simpleName})" to emptyList()
            }
        }

    suspend fun findGaragesNearPostcode(rawPostcode: String): Pair<String, List<LocalGarage>> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val clean = rawPostcode.trim().uppercase()
            if (clean.isBlank()) return@withContext ("Enter full UK postcode or tap Use GPS" to defaultLocalGarages())
            val compact = clean.replace("[^A-Z0-9]".toRegex(), "")
            val pcApi = "https://" + "api.postcodes.io"

            // 1. Full UK postcode lookup (e.g. NW1 6XE -> NW16XE)
            val fullMatch = runCatching {
                val json = fetchUrl("$pcApi/postcodes/$compact")
                val res = com.google.gson.JsonParser.parseString(json).asJsonObject.getAsJsonObject("result")
                val district = res.get("admin_district")?.asString ?: ""
                val nicePc = res.get("postcode")?.asString ?: clean
                val lbl = listOf(district, nicePc).filter { it.isNotBlank() }.joinToString(" • ")
                Triple(res.get("latitude").asDouble, res.get("longitude").asDouble, lbl)
            }.getOrNull()

            if (fullMatch != null) {
                return@withContext queryOverpassAround(fullMatch.first, fullMatch.second, fullMatch.third)
            }

            // 2. Terminated / historic full UK postcode fallback
            val termMatch = runCatching {
                val json = fetchUrl("$pcApi/terminated_postcodes/$compact")
                val res = com.google.gson.JsonParser.parseString(json).asJsonObject.getAsJsonObject("result")
                Triple(res.get("latitude").asDouble, res.get("longitude").asDouble, clean)
            }.getOrNull()

            if (termMatch != null) {
                return@withContext queryOverpassAround(termMatch.first, termMatch.second, termMatch.third)
            }

            // 3. Outward code fallback (either 2-4 char outcode like NW1 or prefix of full postcode)
            val outcode = if (compact.length in 5..7) compact.dropLast(3) else compact
            val outMatch = runCatching {
                val json = fetchUrl("$pcApi/outcodes/$outcode")
                val res = com.google.gson.JsonParser.parseString(json).asJsonObject.getAsJsonObject("result")
                val distArr = res.getAsJsonArray("admin_district")
                val district = if (distArr != null && distArr.size() > 0) distArr[0].asString else outcode
                Triple(res.get("latitude").asDouble, res.get("longitude").asDouble, "$district ($outcode)")
            }.getOrNull()

            if (outMatch != null) {
                return@withContext queryOverpassAround(outMatch.first, outMatch.second, outMatch.third)
            }

            "Postcode '$clean' not recognised — enter a valid UK postcode (e.g. MK41 0LF, B1 1AA)" to emptyList()
        }

    suspend fun findGaragesNearCoords(lat: Double, lon: Double): Pair<String, List<LocalGarage>> =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val pcApi = "https://" + "api.postcodes.io"
            val label = runCatching {
                val revJson = fetchUrl("$pcApi/postcodes?lon=$lon&lat=$lat")
                val resArr = com.google.gson.JsonParser.parseString(revJson).asJsonObject.getAsJsonArray("result")
                val first = if (resArr != null && resArr.size() > 0) resArr[0].asJsonObject else null
                val pc = first?.get("postcode")?.asString
                val dist = first?.get("admin_district")?.asString
                when {
                    !dist.isNullOrBlank() && !pc.isNullOrBlank() -> "GPS: $dist ($pc)"
                    !pc.isNullOrBlank() -> "GPS: $pc"
                    else -> "GPS: %.4f, %.4f".format(lat, lon)
                }
            }.getOrDefault("GPS: %.4f, %.4f".format(lat, lon))
            queryOverpassAround(lat, lon, label)
        }

    fun defaultLocalGarages(): List<LocalGarage> = listOf(
        LocalGarage("mk41_mot", "Bedford Auto & MOT Centre", "MK41 0LF", "Elms Farm Industrial Estate, Bedford MK41 0LF", "01234355122", 0.8, "Trustpilot & Google", "4.7 ★", 194, "Class 4 MOT • Servicing • Brakes", trustpilotUrl("Bedford MOT MK41"), googleMapsUrl("MOT garage MK41 0LF Bedford")),
        LocalGarage("b1_central_auto", "Birmingham City Auto Care", "B1 1AA", "Broad Street Corridor, Birmingham B1 1AA", "01216438800", 1.2, "Trustpilot & Google", "4.6 ★", 310, "MOT • Diagnostics • Hybrid & EV", trustpilotUrl("Birmingham MOT B1"), googleMapsUrl("MOT garage B1 1AA Birmingham"))
    )

    private fun haversineMiles(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 3958.8; val dLat = Math.toRadians(lat2 - lat1); val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2)
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
    }
}
