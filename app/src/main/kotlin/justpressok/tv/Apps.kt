package justpressok.tv

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.content.pm.PackageManager

data class InstalledApp(val packageName: String, val label: String)

object Apps {
    /** About 16 MB. A usual banner has less than a hundredth of that. */
    private const val MAX_PIXELS = 4_000_000

    fun launchIntent(context: Context, packageName: String): Intent? = with(context.packageManager) {
        getLeanbackLaunchIntentForPackage(packageName) ?: getLaunchIntentForPackage(packageName)
    }

    fun icon(context: Context, packageName: String): Drawable? =
        picture { context.packageManager.getApplicationIcon(packageName) }

    /** The wide picture for TV home screens: of the TV launch activity, else of the application. */
    fun banner(context: Context, packageName: String): Drawable? = with(context.packageManager) {
        picture {
            getLeanbackLaunchIntentForPackage(packageName)?.component?.let { getActivityBanner(it) }
                ?: getApplicationBanner(packageName)
        }
    }

    /**
     * Null if the picture is missing or far too large. Android ends an app that draws a huge picture,
     * and another app must not be able to take the home screen down with its own.
     */
    private fun picture(load: () -> Drawable?): Drawable? = try {
        load()?.takeIf { fits(it.intrinsicWidth, it.intrinsicHeight) }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }

    internal fun fits(width: Int, height: Int) = width.toLong() * height <= MAX_PIXELS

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
