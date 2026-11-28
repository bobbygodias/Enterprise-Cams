package org.enterprisecams.app.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import org.enterprisecams.app.data.CameraProvider

enum class AppAvailability { READY, MISSING, UNAVAILABLE }
enum class LaunchResult { OPENED_APP, MISSING, UNAVAILABLE, FAILED }

class OfficialApps(private val context: Context) {
    private val pm: PackageManager get() = context.packageManager

    @Suppress("DEPRECATION")
    fun availability(provider: CameraProvider): AppAvailability = try {
        val info = pm.getApplicationInfo(provider.packageName, 0)
        if (info.enabled && pm.getLaunchIntentForPackage(provider.packageName) != null) AppAvailability.READY
        else AppAvailability.UNAVAILABLE
    } catch (_: PackageManager.NameNotFoundException) {
        AppAvailability.MISSING
    } catch (_: SecurityException) {
        AppAvailability.UNAVAILABLE
    }

    fun open(provider: CameraProvider): LaunchResult {
        // Only a known provider package is opened; scanned or imported data cannot choose an activity.
        return try {
            when (availability(provider)) {
                AppAvailability.MISSING -> LaunchResult.MISSING
                AppAvailability.UNAVAILABLE -> LaunchResult.UNAVAILABLE
                AppAvailability.READY -> {
                    val intent = pm.getLaunchIntentForPackage(provider.packageName)
                        ?: return LaunchResult.UNAVAILABLE
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    LaunchResult.OPENED_APP
                }
            }
        } catch (_: ActivityNotFoundException) { LaunchResult.FAILED }
        catch (_: SecurityException) { LaunchResult.FAILED }
    }
}
