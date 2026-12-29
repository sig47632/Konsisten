package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.local.AppUsageMetaDao
import com.example.data.local.AppUsageMetaEntity
import com.example.data.local.HiddenAppDao
import com.example.data.local.HiddenAppEntity
import com.example.data.local.PreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class InstalledApp(
    val packageName: String,
    val label: String,
    val installTime: Long,
    val launchCount: Int = 0,
    val lastLaunchedAt: Long = 0L
)

enum class AppSortOrder(val label: String) {
    ALPHABETICAL("A–Z"),
    FREQUENT("Sering Dipakai"),
    RECENT("Terbaru")
}

class AppsRepository(
    private val context: Context,
    private val hiddenAppDao: HiddenAppDao,
    private val appUsageMetaDao: AppUsageMetaDao,
    private val prefs: PreferencesManager
) {
    private val iconCache = LruCache<String, ImageBitmap>(120)

    val hiddenPackages: Flow<Set<String>> = hiddenAppDao.observeAll()
        .map { list -> list.map { it.packageName }.toSet() }

    val usageMetaMap: Flow<Map<String, AppUsageMetaEntity>> = appUsageMetaDao.observeAll()
        .map { list -> list.associateBy { it.packageName } }

    suspend fun loadLaunchableApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = pm.queryIntentActivities(intent, 0)
        val seen = HashSet<String>()
        val result = mutableListOf<InstalledApp>()

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || !seen.add(pkg)) continue
            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            val installTime = runCatching {
                pm.getPackageInfo(pkg, 0).firstInstallTime
            }.getOrDefault(0L)
            result.add(
                InstalledApp(
                    packageName = pkg,
                    label = label.ifBlank { pkg },
                    installTime = installTime
                )
            )
        }
        val sorted = result.sortedBy { it.label.lowercase() }
        initializeDefaultDockIfNeeded(sorted)
        sorted
    }

    private fun initializeDefaultDockIfNeeded(apps: List<InstalledApp>) {
        if (prefs.hasInitializedDock() || apps.isEmpty()) return
        val preferredKeywords = listOf("phone", "dialer", "telecom", "messaging", "mms", "sms", "browser", "chrome", "camera", "whatsapp")
        val picked = mutableListOf<String>()
        for (kw in preferredKeywords) {
            val match = apps.firstOrNull {
                !picked.contains(it.packageName) &&
                    (it.packageName.lowercase().contains(kw) || it.label.lowercase().contains(kw))
            }
            if (match != null) {
                picked.add(match.packageName)
            }
            if (picked.size == PreferencesManager.MAX_DOCK_SLOTS) break
        }
        for (app in apps) {
            if (picked.size == PreferencesManager.MAX_DOCK_SLOTS) break
            if (!picked.contains(app.packageName)) picked.add(app.packageName)
        }
        prefs.setDockPackages(picked)
        prefs.markDockInitialized()
    }

    suspend fun getAppIcon(packageName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache.get(packageName)?.let { return@withContext it }
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bitmap = drawableToBitmap(drawable, 128)
            val imageBitmap = bitmap.asImageBitmap()
            iconCache.put(packageName, imageBitmap)
            imageBitmap
        }.getOrNull()
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    suspend fun launchApp(packageName: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
        if (launched) {
            withContext(Dispatchers.IO) {
                val existing = appUsageMetaDao.getByPackage(packageName)
                appUsageMetaDao.upsert(
                    AppUsageMetaEntity(
                        packageName = packageName,
                        launchCount = (existing?.launchCount ?: 0) + 1,
                        lastLaunchedAt = System.currentTimeMillis()
                    )
                )
            }
        }
        return launched
    }

    suspend fun hideApp(packageName: String) {
        hiddenAppDao.hide(HiddenAppEntity(packageName))
        val currentDock = prefs.dockPackages.value
        if (currentDock.contains(packageName)) {
            prefs.setDockPackages(currentDock.filterNot { it == packageName })
        }
    }

    suspend fun unhideApp(packageName: String) {
        hiddenAppDao.unhide(packageName)
    }

    fun getAppLabel(packageName: String): String {
        return runCatching {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        }.getOrDefault(packageName)
    }
}
