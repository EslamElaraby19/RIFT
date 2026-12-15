package com.pixelbytes.riftcoach.data.remote

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Minimal blocking HTTP GET for public HTML pages. Call it from Dispatchers.IO. */
object Http {
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14)"

    fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", USER_AGENT)
        c.connectTimeout = 15_000
        c.readTimeout = 20_000
        try {
            if (c.responseCode !in 200..299) throw IOException("HTTP ${c.responseCode} for $url")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
