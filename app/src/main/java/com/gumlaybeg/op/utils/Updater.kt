package com.gumlaybeg.op.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Updater {
    var lastCheckTime = -1L
        private set

    suspend fun getLatestVersionName(): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val connection = (URL("https://api.github.com/repos/Arturo254/OpenTune/releases/latest")
                    .openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                }
                try {
                    val response = connection.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(response)
                    val versionName = json.getString("name")
                    lastCheckTime = System.currentTimeMillis()
                    versionName
                } finally {
                    connection.disconnect()
                }
            }
        }
}
