package justpressok.tv

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.content.pm.PackageManager

data class InstalledApp(val packageName: String, val label: String)

object Apps {
    fun launchIntent(context: Context, packageName: String): Intent? = with(context.packageManager) {
        getLeanbackLaunchIntentForPackage(packageName) ?: getLaunchIntentForPackage(packageName)
    }

    fun icon(context: Context, packageName: String): Drawable? = try {
        context.packageManager.getApplicationIcon(packageName)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    /** The wide picture for TV home screens: of the TV launch activity, else of the application. */
    fun banner(context: Context, packageName: String): Drawable? = with(context.packageManager) {
        try {
            getLeanbackLaunchIntentForPackage(packageName)?.component?.let { getActivityBanner(it) }
                ?: getApplicationBanner(packageName)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    fun installed(context: Context): List<InstalledApp> {
        val pm = context.packageManager
        return listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
            .flatMap { pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(it), 0) }
            .map { it.activityInfo.applicationInfo }
            .filter { it.packageName != context.packageName }
            .distinctBy { it.packageName }
            .map { InstalledApp(it.packageName, pm.getApplicationLabel(it).toString()) }
            .sortedBy { it.label.lowercase() }
    }
}
