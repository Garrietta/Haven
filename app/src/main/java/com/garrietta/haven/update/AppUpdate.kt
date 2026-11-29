package com.garrietta.haven.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/*
 * Where Haven's updates come from. CI replaces one pre-release, tagged
 * test-build, after every signed build: it carries the APK and a
 * "Build: <run number>" line in its notes. This app knows its own run
 * number (BuildConfig.BUILD_NUMBER), so a higher number is newer. The
 * repository is public, so no sign-in is needed to read it.
 *
 * GitHub's API allows 60 unsigned requests an hour for each network
 * address, shared by everything on the home's connection. When it refuses
 * (403 or 429), the release's asset list is read from github.com instead,
 * which is not counted against that allowance; the APK's file name
 * (haven-build-<run number>.apk) says which build it is.
 */

const val TEST_BUILD_TAG = "test-build"

/** The newest test build, as the release describes it. */
data class AppUpdate(
    val build: Int,
    val title: String,
    /** What the build says about itself, without its "Build:" line. */
    val notes: String,
    val apkUrl: String,
    val apkSize: Long,
    val pageUrl: String,
    val publishedAt: String,
)

sealed class UpdateCheck {
    data class Available(val update: AppUpdate) : UpdateCheck()
    data class Current(val update: AppUpdate) : UpdateCheck()
    data object NoBuilds : UpdateCheck()
    data class Failed(val message: String) : UpdateCheck()
}

/** The build number in a test-build release: "Build: 175" in its notes, or "Test build 175" as its name. */
fun testBuildNumber(notes: String, name: String): Int? =
    Regex("""(?im)^\s*Build:\s*(\d+)\s*$""").find(notes)?.groupValues?.get(1)?.toIntOrNull()
        ?: Regex("""(?i)test build\s+(\d+)""").find(name)?.groupValues?.get(1)?.toIntOrNull()

/** Reads a GitHub release into an [AppUpdate]; null when it has no build number or no APK. */
fun parseTestBuild(release: JSONObject): AppUpdate? {
    val name = release.optString("name")
    val body = release.optString("body")
    val build = testBuildNumber(body, name) ?: return null
    val assets = release.optJSONArray("assets") ?: return null
    val apk = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }
        .firstOrNull { it.optString("name").endsWith(".apk") } ?: return null
    return AppUpdate(
        build = build,
        title = name.ifEmpty { "Test build $build" },
        notes = body.lines().filterNot { it.trim().startsWith("Build:", ignoreCase = true) }.joinToString("\n").trim(),
        apkUrl = apk.optString("browser_download_url"),
        apkSize = apk.optLong("size", 0L),
        pageUrl = release.optString("html_url"),
        publishedAt = release.optString("published_at"),
    )
}

/**
 * The test build from the release's asset list on github.com (the page
 * the release shows its files on): the APK named haven-build-<number>.apk.
 * Null when the page lists no such file.
 */
fun parseTestBuildAssets(html: String, repo: String): AppUpdate? {
    val match = Regex("""/${Regex.escape(repo)}/releases/download/${Regex.escape(TEST_BUILD_TAG)}/([^"/]*?(\d+)[^"/]*\.apk)""").find(html) ?: return null
    val build = match.groupValues[2].toIntOrNull() ?: return null
    return AppUpdate(
        build = build,
        title = "Test build $build",
        notes = "",
        apkUrl = "https://github.com" + match.value,
        apkSize = 0L,
        pageUrl = "https://github.com/$repo/releases/tag/$TEST_BUILD_TAG",
        publishedAt = "",
    )
}

/** Whether [update] is newer than the build installed. A local build (0) is never offered its own number. */
fun isNewer(update: AppUpdate, installedBuild: Int): Boolean = update.build > installedBuild

private val client = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build()

/** Asks GitHub for the newest test build of [repo] and compares it with [installedBuild]. */
suspend fun checkForUpdate(repo: String, installedBuild: Int): UpdateCheck = withContext(Dispatchers.IO) {
    try {
        val request = Request.Builder()
            .url("https://api.github.com/repos/$repo/releases/tags/$TEST_BUILD_TAG")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "Haven-Android")
            .build()
        client.newCall(request).execute().use { response ->
            when (response.code) {
                200 -> {
                    val update = response.body?.string()?.let { parseTestBuild(JSONObject(it)) }
                        ?: return@use UpdateCheck.Failed("The test build does not say which build it is.")
                    if (isNewer(update, installedBuild)) UpdateCheck.Available(update) else UpdateCheck.Current(update)
                }
                404 -> UpdateCheck.NoBuilds
                // The API's hourly allowance for this network is used up: read the release's page instead.
                403, 429 -> checkFromReleasePage(repo, installedBuild)
                else -> UpdateCheck.Failed("GitHub answered ${response.code}.")
            }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        UpdateCheck.Failed(e.message ?: "Could not reach GitHub.")
    }
}

private fun checkFromReleasePage(repo: String, installedBuild: Int): UpdateCheck {
    val request = Request.Builder()
        .url("https://github.com/$repo/releases/expanded_assets/$TEST_BUILD_TAG")
        .header("User-Agent", "Haven-Android")
        .build()
    return client.newCall(request).execute().use { response ->
        when (response.code) {
            200 -> {
                val update = response.body?.string()?.let { parseTestBuildAssets(it, repo) }
                    ?: return@use UpdateCheck.NoBuilds
                if (isNewer(update, installedBuild)) UpdateCheck.Available(update) else UpdateCheck.Current(update)
            }
            404 -> UpdateCheck.NoBuilds
            else -> UpdateCheck.Failed("GitHub is limiting requests from this network right now. Try again in a few minutes.")
        }
    }
}
