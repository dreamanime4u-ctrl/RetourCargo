package com.example.config

/**
 * Central switch for the phone ownership challenge.
 * Keep the existing Firebase Phone Auth UI and callbacks in place for a future re-enable.
 */
object AppFeatureFlags {
    const val REQUIRE_PHONE_VERIFICATION = false
}
