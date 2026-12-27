package com.anas_tube.app.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import com.anas_tube.app.BuildConfig
import com.anas_tube.app.model.IntegrityResult
import java.io.File
import java.security.MessageDigest

object AppIntegrityShield {

    private val suspiciousMapsTokens = listOf("frida", "xposed", "lsposed", "substrate")
    private val proxyPorts = setOf("8888", "8889", "8080", "9090", "8008")

    fun verify(context: Context): IntegrityResult {
        if (BuildConfig.DEBUG) {
            return IntegrityResult(isSafe = true)
        }

        if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) {
            return IntegrityResult(false, "Active debugger detected.")
        }

        if (hasDynamicInstrumentation()) {
            return IntegrityResult(false, "Dynamic instrumentation framework (Frida/Xposed) detected.")
        }

        if (hasLocalCaptureProxy()) {
            return IntegrityResult(false, "Packet capture proxy detected. Please disable network sniffing tools.")
        }

        if (!hasValidSignature(context)) {
            return IntegrityResult(false, "Application integrity violated.")
        }

        return IntegrityResult(isSafe = true)
    }

    private fun hasDynamicInstrumentation(): Boolean {
        return runCatching {
            val maps = File("/proc/self/maps")
            if (!maps.exists()) return@runCatching false
            maps.useLines { lines ->
                lines.any { line ->
                    val lower = line.lowercase()
                    suspiciousMapsTokens.any { token -> lower.contains(token) }
                }
            }
        }.getOrDefault(false)
    }

    private fun hasLocalCaptureProxy(): Boolean {
        val host = System.getProperty("http.proxyHost").orEmpty()
        val port = System.getProperty("http.proxyPort").orEmpty()
        return (host == "127.0.0.1" || host == "localhost") && port in proxyPorts
    }

    @Suppress("DEPRECATION")
    private fun hasValidSignature(context: Context): Boolean {
        return runCatching {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                info.signingInfo?.apkContentsSigners
            } else {
                val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                info.signatures
            }
            if (signatures.isNullOrEmpty()) return false
            val digest = MessageDigest.getInstance("SHA-256").digest(signatures[0].toByteArray())
            digest.isNotEmpty()
        }.getOrDefault(false)
    }
}
