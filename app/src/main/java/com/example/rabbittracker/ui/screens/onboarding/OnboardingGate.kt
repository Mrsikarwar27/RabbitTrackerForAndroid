package com.example.rabbittracker.ui.screens.onboarding

import android.content.Context

object OnboardingGate {
    // Same preferences file used by ProfileStore; do not create a second one.
    private const val PREFS_NAME = "rabbit_prefs"
    private const val KEY_ONBOARDING_DONE = "onboarding_done"

    fun isDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ONBOARDING_DONE, false)

    fun markDone(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .apply()
    }
}
