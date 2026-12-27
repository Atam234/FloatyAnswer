package com.floaty.gemini

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/**
 * A one-tap shortcut to another installed app (by default Loklok, found by its name), so the
 * bubble can be used on top of it, for example to translate subtitles.
 */
object QuickLaunch {

    data class AppEntry(val label: String, val packageName: String)

    private const val DEFAULT_NAME_HINT = "loklok"

    /** All apps that have a launcher icon, sorted by name. */
    fun launchableApps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        return activities
            .map { AppEntry(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    /** The chosen app if it is still installed, otherwise an installed app named like Loklok. */
    fun target(context: Context, settings: SettingsStore): AppEntry? {
        val pm = context.packageManager
        val chosen = settings.quickLaunchPackage
        if (chosen.isNotBlank() && pm.getLaunchIntentForPackage(chosen) != null) {
            val label = try {
                pm.getApplicationLabel(pm.getApplicationInfo(chosen, 0)).toString()
            } catch (e: PackageManager.NameNotFoundException) {
                chosen
            }
            return AppEntry(label, chosen)
        }
        return launchableApps(context).firstOrNull {
            it.label.contains(DEFAULT_NAME_HINT, ignoreCase = true) ||
                it.packageName.contains(DEFAULT_NAME_HINT, ignoreCase = true)
        }
    }

    fun launchIntent(context: Context, packageName: String): Intent? =
        context.packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
