package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.portalDataStore by preferencesDataStore(name = "droplet_portal_prefs")

enum class PortalMode {
    CHOOSER,
    CUSTOMER,
    DELIVERY_BOY,
    ADMIN
}

data class SavedCustomerSession(
    val name: String = "",
    val phone: String = ""
)

/**
 * Stores device-local role portal state and a salted SHA-256 hash of the admin-chosen passcode.
 * Never embeds or stores any hardcoded or plaintext password.
 */
class AdminPasscodeStore(private val context: Context) {
    private val adminHashKey = stringPreferencesKey("admin_passcode_hash")
    private val adminSaltKey = stringPreferencesKey("admin_passcode_salt")
    private val portalModeKey = stringPreferencesKey("portal_mode")
    private val customerNameKey = stringPreferencesKey("customer_session_name")
    private val customerPhoneKey = stringPreferencesKey("customer_session_phone")
    private val activeStaffIdKey = stringPreferencesKey("active_delivery_staff_id")

    val hasAdminPasscode: Flow<Boolean> = context.portalDataStore.data.map { prefs ->
        !prefs[adminHashKey].isNullOrBlank() && !prefs[adminSaltKey].isNullOrBlank()
    }

    val portalMode: Flow<PortalMode> = context.portalDataStore.data.map { prefs ->
        when (prefs[portalModeKey]) {
            PortalMode.CUSTOMER.name -> PortalMode.CUSTOMER
            PortalMode.DELIVERY_BOY.name -> PortalMode.DELIVERY_BOY
            PortalMode.ADMIN.name -> PortalMode.ADMIN
            else -> PortalMode.CHOOSER
        }
    }

    val activeStaffId: Flow<String> = context.portalDataStore.data.map { prefs ->
        prefs[activeStaffIdKey].orEmpty()
    }

    val savedCustomer: Flow<SavedCustomerSession> = context.portalDataStore.data.map { prefs ->
        SavedCustomerSession(
            name = prefs[customerNameKey].orEmpty(),
            phone = prefs[customerPhoneKey].orEmpty()
        )
    }

    suspend fun setPortalMode(mode: PortalMode) {
        context.portalDataStore.edit { prefs ->
            prefs[portalModeKey] = mode.name
        }
    }

    suspend fun saveCustomerSession(name: String, phone: String) {
        context.portalDataStore.edit { prefs ->
            prefs[customerNameKey] = name.trim().take(100)
            prefs[customerPhoneKey] = phone.trim().take(15)
            prefs[portalModeKey] = PortalMode.CUSTOMER.name
        }
    }

    suspend fun saveDeliveryBoySession(staffId: String) {
        context.portalDataStore.edit { prefs ->
            prefs[activeStaffIdKey] = staffId.trim().take(128)
            prefs[portalModeKey] = PortalMode.DELIVERY_BOY.name
        }
    }

    suspend fun setupAdminPasscode(rawPasscode: String): Result<Unit> {
        val cleaned = rawPasscode.trim()
        if (cleaned.length < 4) {
            return Result.failure(IllegalArgumentException("एडमिन पासवर्ड कम से कम 4 अक्षर/अंक का होना चाहिए।"))
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = deriveHash(cleaned, salt)
        context.portalDataStore.edit { prefs ->
            prefs[adminSaltKey] = Base64.encodeToString(salt, Base64.NO_WRAP)
            prefs[adminHashKey] = Base64.encodeToString(hash, Base64.NO_WRAP)
            prefs[portalModeKey] = PortalMode.ADMIN.name
        }
        return Result.success(Unit)
    }

    suspend fun verifyAdminPasscode(rawPasscode: String): Boolean {
        val prefs = context.portalDataStore.data.first()
        val storedSaltB64 = prefs[adminSaltKey] ?: return false
        val storedHashB64 = prefs[adminHashKey] ?: return false
        val salt = try { Base64.decode(storedSaltB64, Base64.NO_WRAP) } catch (_: Exception) { return false }
        val expected = try { Base64.decode(storedHashB64, Base64.NO_WRAP) } catch (_: Exception) { return false }
        val actual = deriveHash(rawPasscode.trim(), salt)
        return MessageDigest.isEqual(expected, actual)
    }

    suspend fun changeAdminPasscode(oldPass: String, newPass: String): Result<Unit> {
        val cleanedOld = oldPass.trim()
        val cleanedNew = newPass.trim()
        if (cleanedOld.isEmpty()) {
            return Result.failure(IllegalArgumentException("कृपया वर्तमान पासवर्ड दर्ज करें।"))
        }
        if (!verifyAdminPasscode(cleanedOld)) {
            return Result.failure(IllegalArgumentException("वर्तमान पासवर्ड गलत है।"))
        }
        if (cleanedNew.length < 4) {
            return Result.failure(IllegalArgumentException("नया पासवर्ड कम से कम 4 अक्षर/अंक का होना चाहिए।"))
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = deriveHash(cleanedNew, salt)
        context.portalDataStore.edit { prefs ->
            prefs[adminSaltKey] = Base64.encodeToString(salt, Base64.NO_WRAP)
            prefs[adminHashKey] = Base64.encodeToString(hash, Base64.NO_WRAP)
        }
        return Result.success(Unit)
    }

    private fun deriveHash(secret: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(secret.toByteArray(Charsets.UTF_8))
        var result = digest.digest()
        // Stretch lightly for brute-force resistance on device
        repeat(1000) {
            digest.reset()
            digest.update(salt)
            result = digest.digest(result)
        }
        return result
    }
}
