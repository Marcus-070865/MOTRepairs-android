package com.beacon.motorrepairs

import android.content.Context
import java.util.concurrent.TimeUnit

data class TrialStatus(
    val isPro: Boolean,
    val isTrialActive: Boolean,
    val daysRemaining: Int
) {
    val hasFullAccess: Boolean get() = isPro || isTrialActive
}

class TrialManager(context: Context) {
    private val prefs = context.getSharedPreferences("motorrepairs_trial_prefs", Context.MODE_PRIVATE)

    init {
        if (!prefs.contains(KEY_FIRST_LAUNCH)) {
            prefs.edit().putLong(KEY_FIRST_LAUNCH, System.currentTimeMillis()).apply()
        }
    }

    fun getStatus(): TrialStatus {
        val isPro = prefs.getBoolean(KEY_IS_PRO, false)
        val firstLaunch = prefs.getLong(KEY_FIRST_LAUNCH, System.currentTimeMillis())
        val elapsedMillis = (System.currentTimeMillis() - firstLaunch).coerceAtLeast(0L)
        val elapsedDays = TimeUnit.MILLISECONDS.toDays(elapsedMillis).toInt()
        val remaining = (TRIAL_DAYS - elapsedDays).coerceAtLeast(0)
        return TrialStatus(
            isPro = isPro,
            isTrialActive = remaining > 0,
            daysRemaining = remaining
        )
    }

    fun unlockPro() {
        prefs.edit().putBoolean(KEY_IS_PRO, true).apply()
    }

    companion object {
        private const val KEY_FIRST_LAUNCH = "first_launch_ms"
        private const val KEY_IS_PRO = "is_pro_unlocked"
        private const val TRIAL_DAYS = 7
    }
}
