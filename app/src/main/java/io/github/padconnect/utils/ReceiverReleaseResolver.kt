/*
 * Copyright (C) 2026 Ishan
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation, version 3 only.
 *
 * This program is distributed without any warranty. See the GNU General Public License for more details.
 */

package io.github.padconnect.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

object ReceiverReleaseResolver {
    private const val RELEASES_API =
        "https://api.github.com/repos/PadConnectApp/PadConnectReceiver/releases"
    const val FALLBACK_URL =
        "https://github.com/PadConnectApp/PadConnectReceiver/releases/latest"

    suspend fun getCompatibleReceiverUrl(appVersion: String): String = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                connectTimeout = 5_000
                readTimeout = 5_000
            }

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                return@withContext FALLBACK_URL
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val releases = JSONArray(body)

            for (i in 0 until releases.length()) {
                val release = releases.getJSONObject(i)
                if (release.optBoolean("draft", false) || release.optBoolean("prerelease", false)) {
                    continue
                }

                val releaseNotes = release.optString("body", "")
                val htmlUrl = release.optString("html_url", "")

                if (htmlUrl.isNotBlank() && isReleaseCompatible(releaseNotes, appVersion)) {
                    return@withContext htmlUrl
                }
            }
            FALLBACK_URL
        } catch (_: Exception) {
            FALLBACK_URL
        }
    }

    internal fun isReleaseCompatible(releaseNotes: String, appVersion: String): Boolean {
        val compatRegex = Regex(
            pattern = """COMPATIBILITY[\s\S]*?PadConnect\s+v?(\d+(?:\.\d+)*)(\+|(?:\s*-\s*v?(\d+(?:\.\d+)*)))?""",
            option = RegexOption.IGNORE_CASE
        )
        val match = compatRegex.find(releaseNotes) ?: return false

        val minVersion = match.groupValues[1]
        val modifier = match.groupValues[2]
        val maxVersion = match.groupValues[3]

        return when {
            modifier.startsWith("+") -> compareSemVer(appVersion, minVersion) >= 0
            maxVersion.isNotBlank() -> {
                compareSemVer(appVersion, minVersion) >= 0 &&
                        compareSemVer(appVersion, maxVersion) <= 0
            }
            else -> compareSemVer(appVersion, minVersion) == 0
        }
    }

    private fun compareSemVer(v1: String, v2: String): Int {
        val parts1 = v1.removePrefix("v").substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
        val parts2 = v2.removePrefix("v").substringBefore("-").split(".").map { it.toIntOrNull() ?: 0 }
        val maxLen = maxOf(parts1.size, parts2.size)

        for (i in 0 until maxLen) {
            val p1 = parts1.getOrElse(i) { 0 }
            val p2 = parts2.getOrElse(i) { 0 }
            if (p1 != p2) return p1.compareTo(p2)
        }
        return 0
    }
}
