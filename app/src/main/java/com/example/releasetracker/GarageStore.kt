package com.example.releasetracker

import android.app.*; import android.content.Context; import android.os.Build
import androidx.core.app.NotificationCompat; import org.json.*
import java.time.LocalDate; import java.time.format.DateTimeFormatter; import java.time.temporal.ChronoUnit

data class SavedVehicle(val reg: String, val label: String, val motExpiry: String, val taxExpiry: String, val insuranceExpiry: String, val insurer: String)

object GarageStore {
    private const val PREFS = "mot_garage"; private const val KEY = "cars"
    private val fmt = DateTimeFormatter.ISO_LOCAL_DATE

    fun load(ctx: Context): List<SavedVehicle> {
        val raw = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        if (raw.isNullOrBlank()) return listOf(SavedVehicle("NN19 MTR", "Vauxhall Astra SRi", LocalDate.now().plusDays(118).format(fmt), LocalDate.now().plusDays(142).format(fmt), LocalDate.now().plusDays(24).format(fmt), "Admiral"))
        val a = JSONArray(raw)
        return (0 until a.length()).map { i -> val o = a.getJSONObject(i); SavedVehicle(o.optString("reg"), o.optString("label"), o.optString("mot"), o.optString("tax"), o.optString("ins"), o.optString("insurer")) }
    }

    fun save(ctx: Context, list: List<SavedVehicle>) {
        val a = JSONArray(); list.forEach { v -> a.put(JSONObject().apply { put("reg", v.reg); put("label", v.label); put("mot", v.motExpiry); put("tax", v.taxExpiry); put("ins", v.insuranceExpiry); put("insurer", v.insurer) }) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, a.toString()).apply()
    }

    fun daysLeft(iso: String): Long? = runCatching { ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(iso.trim(), fmt)) }.getOrNull()

    fun checkAndNotify(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE); val today = LocalDate.now().toString()
        if (p.getString("alert_day", "") == today) return
        val msgs = mutableListOf<String>()
        load(ctx).forEach { v -> listOf("MOT" to v.motExpiry, "Road Tax" to v.taxExpiry, "Insurance" to v.insuranceExpiry).forEach { (k, dt) -> val d = daysLeft(dt); if (d != null && d <= 30) msgs.add("${v.reg} $k: ${if (d < 0) "OVERDUE" else "${d}d left"}") } }
        if (msgs.isEmpty()) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) nm.createNotificationChannel(NotificationChannel("mot_rem", "Vehicle Reminders", NotificationManager.IMPORTANCE_DEFAULT))
        runCatching { nm.notify(4102, NotificationCompat.Builder(ctx, "mot_rem").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("MotorRepairs Reminder").setContentText(msgs.joinToString(" • ")).setAutoCancel(true).build()) }
        p.edit().putString("alert_day", today).apply()
    }
}
