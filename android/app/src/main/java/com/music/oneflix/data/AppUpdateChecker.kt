package com.music.ONEFLIX.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.music.ONEFLIX.BuildConfig
import com.music.ONEFLIX.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/**
 * ONEFLIX ships as a sideloaded APK off GitHub Releases rather than through
 * a store, so there's nothing to push an update notice on its own — this
 * polls the repo's "latest release" once per launch and compares its tag
 * against the running build.
 *
 * The update itself is also handled here: the release's `.apk` asset is
 * downloaded into the app's cache and handed to the system package installer,
 * so the whole round trip stays inside the app instead of bouncing out to a
 * browser.
 */
object AppUpdateChecker {

    data class UpdateInfo(
        val version: String,
        val releaseUrl: String,
        val apkUrl: String?,
        /** SHA-256 GitHub published for the asset, without the `sha256:` prefix. */
        val apkSha256: String? = null,
        val apkSize: Long? = null,
        /** The release's own Markdown body, shown as this update's "what's new". */
        val notes: String?,
    )

    internal data class UpdateAsset(
        val name: String,
        val url: String,
        val sha256: String?,
        val size: Long?,
    )

    private const val CACHE_SUBDIR = "updates"
    private const val PREFS_NAME = "oneflix_updates"
    private const val KEY_NOTIFIED_VERSION = "notified_version"
    private const val KEY_PERMISSION_ASKED = "notification_permission_asked"
    private const val KEY_WORK_SCHEDULED = "update_work_scheduled"
    private const val PERIODIC_WORK = "oneflix_app_update_check"
    private const val CHANNEL_ID = "app_updates"
    private const val NOTIFICATION_ID = 4102
    private const val EXTRA_OPEN_UPDATE = "com.music.ONEFLIX.extra.OPEN_UPDATE"

    private const val REPO_API_BASE =
        "https://api.github.com/repos/rathod-ramraj/yorwatch"
    private const val LATEST_RELEASE_URL = "$REPO_API_BASE/releases/latest"

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var appContext: Context? = null

    private val _openDialogRequested = MutableStateFlow(false)
    val openDialogRequested = _openDialogRequested.asStateFlow()

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        schedulePeriodicCheckIfAllowed(app)
    }

    fun consumeLaunchIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_UPDATE, false) == true) {
            _openDialogRequested.value = true
            intent.removeExtra(EXTRA_OPEN_UPDATE)
        }
    }

    fun clearOpenDialogRequest() {
        _openDialogRequested.value = false
    }

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.areNotificationsEnabled()
    }

    fun hasAskedNotificationPermission(context: Context): Boolean =
        prefs(context).getBoolean(KEY_PERMISSION_ASKED, false)

    fun markNotificationPermissionAsked(context: Context) {
        prefs(context).edit().putBoolean(KEY_PERMISSION_ASKED, true).apply()
    }

    fun onNotificationPermissionUpdated(context: Context) {
        val app = context.applicationContext
        appContext = app
        schedulePeriodicCheckIfAllowed(app)
        val info = _available.value
        if (info != null && canPostNotifications(app)) {
            maybeNotifyUpdateAvailable(app, info)
        }
    }

    fun schedulePeriodicCheckIfAllowed(context: Context) {
        val app = context.applicationContext
        val p = prefs(app)
        if (!canPostNotifications(app)) {
            if (p.getBoolean(KEY_WORK_SCHEDULED, false)) {
                cancelPeriodicCheck(app)
            }
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<AppUpdateWorker>(
            6,
            TimeUnit.HOURS,
            1,
            TimeUnit.HOURS,
        ).setConstraints(constraints).build()
        WorkManager.getInstance(app).enqueueUniquePeriodicWork(
            PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
        if (!p.getBoolean(KEY_WORK_SCHEDULED, false)) {
            p.edit().putBoolean(KEY_WORK_SCHEDULED, true).apply()
        }
    }

    internal fun cancelPeriodicCheck(context: Context) {
        val app = context.applicationContext
        WorkManager.getInstance(app).cancelUniqueWork(PERIODIC_WORK)
        prefs(app).edit().putBoolean(KEY_WORK_SCHEDULED, false).apply()
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun maybeNotifyUpdateAvailable(context: Context, info: UpdateInfo) {
        if (!canPostNotifications(context)) return
        val p = prefs(context)
        if (p.getString(KEY_NOTIFIED_VERSION, null) == info.version) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "App Updates",
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            putExtra(EXTRA_OPEN_UPDATE, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = launchIntent?.let {
            PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
        val summary = info.notes
            ?.replace("**", "")
            ?.replace("`", "")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: "Tap to view release notes and update."
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_logo)
            .setContentTitle("ONEFLIX v${info.version} Update Available")
            .setContentText(summary.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(summary))
            .setAutoCancel(true)
        if (pendingIntent != null) {
            builder.setContentIntent(pendingIntent)
        }
        runCatching {
            manager.notify(NOTIFICATION_ID, builder.build())
            p.edit().putString(KEY_NOTIFIED_VERSION, info.version).apply()
        }
    }

    private fun cancelUpdateNotification(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }

    sealed interface CheckStatus {
        data object Idle : CheckStatus
        data object Checking : CheckStatus
        data class UpToDate(val latestVersion: String) : CheckStatus
        data class UpdateAvailable(val info: UpdateInfo) : CheckStatus
        data class Failed(val message: String) : CheckStatus
    }

    private val _status = MutableStateFlow<CheckStatus>(CheckStatus.Idle)
    val status = _status.asStateFlow()

    private val _available = MutableStateFlow<UpdateInfo?>(null)
    val available = _available.asStateFlow()

    /** Optional user guidance when Android install permission or installer needs attention. */
    private val _installNotice = MutableStateFlow<String?>(null)
    val installNotice = _installNotice.asStateFlow()

    /** Where this update's APK download currently stands, for the dialog's progress row. */
    sealed interface DownloadState {
        data object Idle : DownloadState
        data class Downloading(val fraction: Float) : DownloadState
        data class Ready(val file: File) : DownloadState
        data class Failed(val message: String) : DownloadState
    }

    private val _download = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val download = _download.asStateFlow()

    /** Set from the UI thread when the user cancels; polled between network reads. */
    @Volatile
    private var downloadCancelled = false

    suspend fun check(force: Boolean = false): CheckStatus = withContext(Dispatchers.IO) {
        if (!force && _status.value is CheckStatus.Checking) return@withContext _status.value
        _status.value = CheckStatus.Checking
        runCatching {
            val body = fetchLatestReleaseJson()
            val release = json.parseToJsonElement(body) as? JsonObject ?: error("Invalid GitHub release payload")
            val tag = release["tag_name"]?.jsonPrimitive?.contentOrNull ?: error("Missing release tag")
            val url = release["html_url"]?.jsonPrimitive?.contentOrNull ?: error("Missing release URL")
            val asset = selectUpdateApk(release, Build.SUPPORTED_ABIS.toList(), BuildConfig.UPDATE_APK_PREFIX)
            val resolvedSha256 = asset?.let { selected ->
                selected.sha256 ?: fetchChecksumFromRelease(release, selected.name)
            }
            val rawNotes = release["body"]?.jsonPrimitive?.contentOrNull
            val latest = tag.removePrefix("v")
            if (isNewer(latest, BuildConfig.VERSION_NAME)) {
                val commitSha = extractCommitSha(release)
                val commitTitle = commitSha?.let(::fetchCommitTitle)
                val notes = formatReleaseNotes(rawNotes, commitTitle, commitSha)
                val info = UpdateInfo(
                    version = latest,
                    releaseUrl = url,
                    apkUrl = asset?.url,
                    apkSha256 = resolvedSha256,
                    apkSize = asset?.size,
                    notes = notes,
                )
                _available.value = info
                appContext?.let { maybeNotifyUpdateAvailable(it, info) }
                CheckStatus.UpdateAvailable(info)
            } else {
                _available.value = null
                _download.value = DownloadState.Idle
                _installNotice.value = null
                appContext?.let(::cancelUpdateNotification)
                CheckStatus.UpToDate(latest)
            }
        }.getOrElse { err ->
            CheckStatus.Failed(err.message ?: "Could not check for updates")
        }.also { result ->
            _status.value = result
        }
    }

    private fun fetchLatestReleaseJson(): String = fetchGitHubJson(LATEST_RELEASE_URL)

    private fun fetchGitHubJson(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "ONEFLIX-Android/${BuildConfig.VERSION_NAME}")
            .build()
        return Http.client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "GitHub release check failed (HTTP ${response.code})" }
            response.body?.string() ?: error("Empty response from GitHub")
        }
    }

    internal fun extractCommitSha(release: JsonObject): String? {
        val shaRegex = Regex("^[0-9a-fA-F]{7,40}$")
        val target = release["target_commitish"]?.jsonPrimitive?.contentOrNull?.trim()
        if (target != null && shaRegex.matches(target)) return target
        val body = release["body"]?.jsonPrimitive?.contentOrNull ?: return null
        val bodyRegex = Regex("""\bcommit\s+`?([0-9a-fA-F]{7,40})`?""", RegexOption.IGNORE_CASE)
        return bodyRegex.find(body)?.groupValues?.getOrNull(1)
    }

    private fun fetchCommitTitle(sha: String): String? = runCatching {
        val body = fetchGitHubJson("$REPO_API_BASE/commits/$sha")
        val commitObj = json.parseToJsonElement(body) as? JsonObject ?: return null
        val message = (commitObj["commit"] as? JsonObject)
            ?.get("message")
            ?.jsonPrimitive
            ?.contentOrNull
            ?: return null
        message.lineSequence().firstOrNull { it.isNotBlank() }?.trim()
    }.getOrNull()

    internal fun formatReleaseNotes(
        rawNotes: String?,
        commitTitle: String?,
        commitSha: String? = null,
    ): String? {
        val title = commitTitle?.trim()?.takeIf { it.isNotEmpty() }
        val shortSha = commitSha?.trim()?.takeIf { it.isNotEmpty() }?.take(7)
        val summary = summarizeReleaseBody(rawNotes, title)
        val header = when {
            title != null && shortSha != null -> "**$title** (`$shortSha`)"
            title != null -> "**$title**"
            shortSha != null -> "Commit `$shortSha`"
            else -> null
        }
        return when {
            header != null && summary != null -> "$header\n\n$summary"
            header != null -> header
            else -> summary
        }
    }

    private fun summarizeReleaseBody(rawNotes: String?, commitTitle: String?): String? {
        val lines = rawNotes?.lineSequence()
            ?.map { it.trim() }
            ?.filter { line ->
                line.isNotEmpty() &&
                    !line.startsWith("Android production APKs built from commit", ignoreCase = true) &&
                    !line.startsWith("Includes phone and Android TV", ignoreCase = true) &&
                    !line.startsWith("**Full Changelog**", ignoreCase = true) &&
                    !line.startsWith("Full Changelog:", ignoreCase = true) &&
                    !line.equals("## What's Changed", ignoreCase = true) &&
                    !Regex("""^Commit\s+`?[0-9a-fA-F]{7,40}`?$""", RegexOption.IGNORE_CASE).matches(line) &&
                    (commitTitle == null || !line.replace("**", "").contains(commitTitle, ignoreCase = true))
            }
            ?.take(2)
            ?.toList()
            .orEmpty()
        if (lines.isEmpty()) return null
        val joined = lines.joinToString("\n")
        return if (joined.length <= 140) joined else joined.take(137).trimEnd() + "…"
    }

    private fun fetchChecksumFromRelease(release: JsonObject, assetName: String): String? {
        val manifestUrl = selectChecksumManifestUrl(release) ?: return null
        val text = runCatching {
            val req = Request.Builder()
                .url(manifestUrl)
                .header("User-Agent", "ONEFLIX-Android/${BuildConfig.VERSION_NAME}")
                .build()
            Http.client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        }.getOrNull() ?: return null
        return parseSha256FromManifest(text, assetName)
    }

    internal fun selectChecksumManifestUrl(release: JsonObject): String? =
        release["assets"]?.jsonArray
            ?.mapNotNull { it as? JsonObject }
            ?.firstOrNull { asset ->
                val name = asset["name"]?.jsonPrimitive?.contentOrNull ?: return@firstOrNull false
                name.equals("SHA256SUMS.txt", ignoreCase = true) ||
                    name.equals("SHA256SUMS", ignoreCase = true)
            }
            ?.get("browser_download_url")
            ?.jsonPrimitive
            ?.contentOrNull

    internal fun parseSha256FromManifest(manifest: String, assetName: String): String? {
        val regex = Regex("""^([0-9a-fA-F]{64})\s+\*?(.+)$""")
        return manifest.lineSequence()
            .mapNotNull { line -> regex.matchEntire(line.trim()) }
            .firstOrNull { match ->
                val file = match.groupValues[2].trim().substringAfterLast('/')
                file.equals(assetName, ignoreCase = true)
            }
            ?.groupValues
            ?.get(1)
            ?.lowercase(java.util.Locale.ROOT)
    }

    /**
     * Wipes any APK left over from a previous run. Called once at cold start
     * so a downloaded update is only ever "Install Now" for the session that
     * downloaded it — the next launch starts clean rather than trying to work
     * out whether a leftover file is still good.
     */
    suspend fun clearCache(context: Context) = withContext(Dispatchers.IO) {
        File(context.cacheDir, CACHE_SUBDIR).listFiles()?.forEach { it.delete() }
    }

    /**
     * One release carries the phone app and the TV app, each as a universal
     * APK plus per-ABI splits:
     *
     *     ONEFLIX-v1.8.apk     ONEFLIX-v1.8_arm64-v8a.apk     ...
     *     ONEFLIXTV-v1.8.apk   ONEFLIXTV-v1.8_arm64-v8a.apk   ...
     *
     * so this app's APKs are the ones named with its own
     * [BuildConfig.UPDATE_APK_PREFIX] — "ONEFLIX-" never matches a TV file,
     * since the prefix ends at the hyphen. The universal build (no `_ABI`
     * suffix) is taken first, as it installs anywhere; failing that, the split
     * for this device's ABI. A release with neither leaves
     * [UpdateInfo.apkUrl] null and the UI falls back to opening the releases
     * page.
     */
    /**
     * Pick this device's APK: its own ABI split first, then the universal file.
     * Every asset's published digest and size travel with it so the download
     * can be verified before the installer sees it.
     */
    internal fun selectUpdateApk(
        release: JsonObject,
        supportedAbis: List<String>,
        prefix: String,
    ): UpdateAsset? {
        val apks = release["assets"]?.jsonArray
            ?.mapNotNull { it as? JsonObject }
            ?.mapNotNull { asset ->
                val name = asset["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val url = asset["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val ours = name.startsWith(prefix, ignoreCase = true) &&
                    name.endsWith(".apk", ignoreCase = true) &&
                    asset["state"]?.jsonPrimitive?.contentOrNull == "uploaded"
                if (!ours) return@mapNotNull null
                val digest = asset["digest"]?.jsonPrimitive?.contentOrNull
                    ?.removePrefix("sha256:")
                    ?.takeIf { it.length == 64 }
                val size = asset["size"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                UpdateAsset(name, url, digest, size)
            }
            .orEmpty()

        supportedAbis.forEach { abi ->
            apks.firstOrNull { it.name.substringBeforeLast('.').endsWith("_$abi", ignoreCase = true) }
                ?.let { return it }
        }
        return apks.firstOrNull { asset ->
            asset.name.substringBeforeLast('.').substringAfter(prefix).none { it == '_' }
        }
    }

    /**
     * Streams the current update's APK into the app cache, reporting progress
     * through [download]. A finished file survives a cancelled dialog: until
     * the state is reset, "Install Now" comes straight back without a second
     * download.
     */
    suspend fun downloadApk(context: Context): Unit = withContext(Dispatchers.IO) {
        val info = _available.value ?: return@withContext
        if (!isNewer(info.version, BuildConfig.VERSION_NAME)) {
            _available.value = null
            _download.value = DownloadState.Idle
            _installNotice.value = null
            _status.value = CheckStatus.UpToDate(info.version)
            return@withContext
        }
        val url = info.apkUrl ?: return@withContext
        downloadCancelled = false
        _installNotice.value = null

        val dir = File(context.cacheDir, CACHE_SUBDIR).apply { mkdirs() }
        val target = File(dir, "ONEFLIX-${info.version}.apk")
        if (target.exists() && isVerifiedLocalApk(context, target, info)) {
            _download.value = DownloadState.Ready(target)
            return@withContext
        }

        _download.value = DownloadState.Downloading(0f)

        runCatching {
            // Drop anything left over from an earlier attempt or older version.
            dir.listFiles()?.forEach { it.delete() }

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "ONEFLIX-Android/${BuildConfig.VERSION_NAME}")
                .build()
            val digest = MessageDigest.getInstance("SHA-256")
            var readTotal = 0L
            Http.client.newCall(request).execute().use { response ->
                check(response.isSuccessful) { "Download failed: HTTP ${response.code}" }
                val body = response.body ?: error("Empty download body")
                val total = body.contentLength().takeIf { it > 0 } ?: info.apkSize

                body.byteStream().use { input ->
                    target.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            if (downloadCancelled) {
                                target.delete()
                                _download.value = DownloadState.Idle
                                return@withContext
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            readTotal += read
                            total?.let {
                                _download.value =
                                    DownloadState.Downloading((readTotal.toFloat() / it).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
            val expectedSize = info.apkSize
            val failure = when {
                expectedSize != null && readTotal != expectedSize -> "Downloaded APK size does not match the release"
                info.apkSha256 != null && !info.apkSha256.equals(actual, ignoreCase = true) ->
                    "Downloaded APK failed its SHA-256 check"
                else -> null
            }
            if (failure != null) {
                // Never leave a file that failed verification where a later
                // install could pick it up.
                target.delete()
                error(failure)
            }
            _download.value = DownloadState.Ready(target)
        }.onFailure { error ->
            _download.value = if (downloadCancelled) {
                DownloadState.Idle
            } else {
                DownloadState.Failed(error.message ?: "Download failed")
            }
        }
    }

    private fun isVerifiedLocalApk(context: Context, file: File, info: UpdateInfo): Boolean {
        if (!file.isFile) return false
        if (info.apkSize != null && file.length() != info.apkSize) return false
        if (info.apkSha256 != null && !sha256Hex(file).equals(info.apkSha256, ignoreCase = true)) return false
        val archive = runCatching { context.packageManager.getPackageArchiveInfo(file.absolutePath, 0) }.getOrNull()
        return isExpectedPackage(archive?.packageName, context.packageName)
    }

    internal fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }
    }

    /** Stops an in-flight download; the next read loop sees this and bails. */
    fun cancelDownload() {
        downloadCancelled = true
    }

    /** Back to square one after a failure, so the dialog offers Download again. */
    fun resetDownload() {
        _installNotice.value = null
        _download.value = DownloadState.Idle
    }

    fun clearInstallNotice() {
        _installNotice.value = null
    }

    /**
     * Hands a downloaded APK to the system installer.
     *
     * Sideloaded apps need the user's blessing per app ("install unknown apps");
     * without it the installer intent silently does nothing on most ROMs, so
     * the user is sent to that one switch first and taps Install again after.
     * Some TV builds have no such settings screen; there the installer is
     * launched anyway and shows its own "not allowed" prompt with a way in.
     */
    fun installApk(context: Context, file: File): Boolean {
        if (!file.exists()) {
            _installNotice.value = null
            _download.value = DownloadState.Failed("Downloaded APK is missing. Please download again.")
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val opened = runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES)
                        .setData(Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }.isSuccess
            if (opened) {
                _installNotice.value = "Enable \"Install unknown apps\" for ONEFLIX, then tap Install Now."
                return false
            }
        }
        // Digest and size are checked before this point; also refuse an APK
        // that is a different package, which would otherwise hand the user a
        // silent failed install after a 100 MB download.
        //
        // Reported through the download state, never thrown: both the phone
        // and TV dialogs call this straight from a click handler, so an
        // exception here would crash the app (e.g. a dev build offered the
        // release package).
        val archive = runCatching { context.packageManager.getPackageArchiveInfo(file.absolutePath, 0) }.getOrNull()
        if (!isExpectedPackage(archive?.packageName, context.packageName)) {
            file.delete()
            _installNotice.value = null
            _download.value = DownloadState.Failed("Downloaded APK is not ${context.packageName}")
            return false
        }
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrElse { err ->
            _installNotice.value = null
            _download.value = DownloadState.Failed(err.message ?: "Unable to share APK with package installer")
            return false
        }
        val launched = runCatching {
            context.startActivity(
                Intent(Intent.ACTION_INSTALL_PACKAGE)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                    .putExtra(Intent.EXTRA_RETURN_RESULT, true)
                    .addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_ACTIVITY_NEW_TASK,
                    ),
            )
        }.recoverCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            Intent.FLAG_ACTIVITY_NEW_TASK,
                    ),
            )
        }
        return launched.fold(
            onSuccess = {
                _installNotice.value = null
                true
            },
            onFailure = { err ->
                _installNotice.value = null
                _download.value = DownloadState.Failed(err.message ?: "Unable to open Android package installer")
                false
            },
        )
    }

    /** Whether a downloaded APK's package is the one installed; an unreadable archive is not. */
    internal fun isExpectedPackage(archivePackage: String?, ownPackage: String): Boolean =
        archivePackage != null && archivePackage == ownPackage

    /** A version split into its numeric dotted parts and whether it carries a "-suffix" (e.g. "-beta2"). */
    private data class ParsedVersion(val parts: List<Int>, val isPreRelease: Boolean)

    private fun parseVersion(raw: String): ParsedVersion {
        val dash = raw.indexOf('-')
        val base = if (dash >= 0) raw.substring(0, dash) else raw
        return ParsedVersion(base.split(".").map { it.toIntOrNull() ?: 0 }, dash >= 0)
    }

    /**
     * Numeric, dot-separated comparison — "1.10" outranks "1.9" — with one
     * extra rule: a "-betaN" build (see the debug build type's
     * `versionNameSuffix` in app/build.gradle.kts) is treated as older than a
     * plain release of the same numbers, since the beta by definition predates
     * the tag it was testing toward. Without this, a beta and the release it
     * matches compare equal and testers never get nudged onto the real build.
     */
    internal fun isNewer(latest: String, current: String): Boolean {
        val l = parseVersion(latest)
        val c = parseVersion(current)
        for (i in 0 until maxOf(l.parts.size, c.parts.size)) {
            val a = l.parts.getOrElse(i) { 0 }
            val b = c.parts.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return c.isPreRelease && !l.isPreRelease
    }
}

class AppUpdateWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!AppUpdateChecker.canPostNotifications(applicationContext)) {
            AppUpdateChecker.cancelPeriodicCheck(applicationContext)
            return Result.success()
        }
        AppUpdateChecker.init(applicationContext)
        AppUpdateChecker.check(force = true)
        return Result.success()
    }
}
