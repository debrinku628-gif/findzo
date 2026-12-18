package com.example.data.auth

import android.content.Context
import com.example.data.model.AppMode
import com.example.data.util.AreaPreset

/**
 * Local persistent session cache backed by SharedPreferences so Findzo always remembers:
 * - Whether the user explicitly signed out (vs staying permanently signed in via Firebase Auth)
 * - The user's chosen account role (CUSTOMER or SHOPKEEPER) per account
 * - The user's last detected GPS / selected location so it displays immediately on every launch
 */
object SessionPrefs {
    private const val PREFS_NAME = "findzo_session_prefs"
    private const val KEY_EXPLICIT_SIGN_OUT = "explicit_sign_out"
    private const val KEY_PENDING_AUTH_ROLE = "pending_auth_role"
    private const val KEY_LAST_UID = "last_uid"
    private const val KEY_LAST_EMAIL = "last_email"
    private const val KEY_ASKED_LOCATION_ONCE = "asked_location_once"

    private fun modeKey(uid: String) = "active_mode_$uid"
    private fun locLabelKey(uid: String) = "loc_label_$uid"
    private fun locLatKey(uid: String) = "loc_lat_$uid"
    private fun locLonKey(uid: String) = "loc_lon_$uid"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasAskedLocationOnce(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ASKED_LOCATION_ONCE, false)

    fun setAskedLocationOnce(context: Context, asked: Boolean) {
        prefs(context).edit().putBoolean(KEY_ASKED_LOCATION_ONCE, asked).apply()
    }

    fun hasExplicitlySignedOut(context: Context): Boolean =
        prefs(context).getBoolean(KEY_EXPLICIT_SIGN_OUT, false)

    fun setExplicitlySignedOut(context: Context, signedOut: Boolean) {
        prefs(context).edit().putBoolean(KEY_EXPLICIT_SIGN_OUT, signedOut).apply()
    }

    fun savePendingAuthRole(context: Context, role: AppMode) {
        prefs(context).edit().putString(KEY_PENDING_AUTH_ROLE, role.name).apply()
    }

    fun loadPendingAuthRole(context: Context): AppMode {
        val raw = prefs(context).getString(KEY_PENDING_AUTH_ROLE, null)
        return AppMode.fromRaw(raw)
    }

    fun saveSignedInUser(context: Context, uid: String, email: String?) {
        prefs(context).edit()
            .putString(KEY_LAST_UID, uid)
            .putString(KEY_LAST_EMAIL, email.orEmpty())
            .putBoolean(KEY_EXPLICIT_SIGN_OUT, false)
            .apply()
    }

    fun saveActiveMode(context: Context, uid: String, mode: AppMode) {
        prefs(context).edit()
            .putString(modeKey(uid), mode.name)
            .putString(KEY_PENDING_AUTH_ROLE, mode.name)
            .apply()
    }

    fun loadActiveMode(context: Context, uid: String, fallback: AppMode? = null): AppMode? {
        val raw = prefs(context).getString(modeKey(uid), null)
        return if (raw != null) AppMode.fromRaw(raw) else fallback
    }

    fun saveLocation(context: Context, uid: String, label: String, lat: Double, lon: Double) {
        if (label.isBlank()) return
        prefs(context).edit()
            .putString(locLabelKey(uid), label.trim().take(120))
            .putString(locLatKey(uid), lat.toString())
            .putString(locLonKey(uid), lon.toString())
            .apply()
    }

    fun loadLocation(context: Context, uid: String): AreaPreset? {
        val p = prefs(context)
        val label = p.getString(locLabelKey(uid), null)?.takeIf { it.isNotBlank() } ?: return null
        val lat = p.getString(locLatKey(uid), null)?.toDoubleOrNull() ?: return null
        val lon = p.getString(locLonKey(uid), null)?.toDoubleOrNull() ?: return null
        return AreaPreset(label = label, latitude = lat, longitude = lon)
    }
}
