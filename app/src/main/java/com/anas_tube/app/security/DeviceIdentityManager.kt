package com.anas_tube.app.security

import com.anas_tube.app.data.prefs.SecurePreferences
import java.security.SecureRandom
import java.util.UUID

data class DeviceProfile(
    val model: String,
    val brand: String,
    val osVersion: String,
    val buildId: String
)

data class DeviceIdentity(
    val deviceId: String,
    val gaid: String,
    val profile: DeviceProfile,
    val spoofedIp: String
)

class DeviceIdentityManager(private val prefs: SecurePreferences) {

    private val random = SecureRandom()

    private val profiles = listOf(
        DeviceProfile("M2007J20CG", "Redmi", "10", "QP1A.191005.007.A3"),
        DeviceProfile("2201117TY", "Redmi", "12", "S1B.220414.015"),
        DeviceProfile("23078RKD5C", "Redmi", "13", "TQ2A.230405.003"),
        DeviceProfile("M2012K11AG", "POCO", "11", "RP1A.200720.011"),
        DeviceProfile("22101316G", "Redmi", "13", "TP1A.220624.014"),
        DeviceProfile("21121210G", "POCO", "12", "SKQ1.211006.001")
    )

    private val ipPrefixes = listOf(
        "49.36", "157.48", "182.70", "103.58", "103.241",
        "117.195", "106.198", "122.162", "157.32", "27.60", "59.90"
    )

    @Volatile
    private var currentIdentity: DeviceIdentity? = null

    fun getOrCreateIdentity(): DeviceIdentity {
        currentIdentity?.let { return it }
        val vault = prefs.deviceVault
        val savedId = vault.getString(KEY_DEVICE_ID, null)
        val savedGaid = vault.getString(KEY_GAID, null)
        val savedModel = vault.getString(KEY_MODEL, null)
        val savedBrand = vault.getString(KEY_BRAND, null)
        val savedOs = vault.getString(KEY_OS, null)
        val savedBuild = vault.getString(KEY_BUILD, null)
        val savedIp = vault.getString(KEY_IP, null)

        val identity = if (
            !savedId.isNullOrBlank() && !savedGaid.isNullOrBlank() &&
            !savedModel.isNullOrBlank() && !savedBrand.isNullOrBlank() &&
            !savedOs.isNullOrBlank() && !savedBuild.isNullOrBlank() && !savedIp.isNullOrBlank()
        ) {
            DeviceIdentity(
                deviceId = savedId,
                gaid = savedGaid,
                profile = DeviceProfile(savedModel, savedBrand, savedOs, savedBuild),
                spoofedIp = savedIp
            )
        } else {
            generateAndSaveIdentity()
        }
        currentIdentity = identity
        return identity
    }

    fun rotateIdentity(): DeviceIdentity {
        val fresh = generateAndSaveIdentity()
        currentIdentity = fresh
        return fresh
    }

    private fun generateAndSaveIdentity(): DeviceIdentity {
        val profile = profiles[random.nextInt(profiles.size)]
        val prefix = ipPrefixes[random.nextInt(ipPrefixes.size)]
        val octet3 = random.nextInt(250) + 1
        val octet4 = random.nextInt(250) + 1
        val ip = "$prefix.$octet3.$octet4"
        val hexId = buildString {
            val chars = "0123456789abcdef"
            repeat(16) { append(chars[random.nextInt(chars.length)]) }
        }
        val gaid = UUID.randomUUID().toString()

        prefs.deviceVault.edit()
            .putString(KEY_DEVICE_ID, hexId)
            .putString(KEY_GAID, gaid)
            .putString(KEY_MODEL, profile.model)
            .putString(KEY_BRAND, profile.brand)
            .putString(KEY_OS, profile.osVersion)
            .putString(KEY_BUILD, profile.buildId)
            .putString(KEY_IP, ip)
            .apply()

        return DeviceIdentity(hexId, gaid, profile, ip)
    }

    companion object {
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_GAID = "gaid"
        private const val KEY_MODEL = "model"
        private const val KEY_BRAND = "brand"
        private const val KEY_OS = "os_version"
        private const val KEY_BUILD = "build_id"
        private const val KEY_IP = "spoofed_ip"
    }
}
