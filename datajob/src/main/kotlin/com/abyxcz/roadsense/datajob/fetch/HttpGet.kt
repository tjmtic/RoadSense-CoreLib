package com.abyxcz.roadsense.datajob.fetch

import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/** Fetches a URL's body as text. Tests pass canned pages; the job uses [JdkHttpGet]. */
fun interface HttpGet {
    /** The body of a 200 response; throws [IOException] for anything else. */
    fun get(url: String): String
}

/** [HttpGet] over the JDK's HTTP client, with a timeout per request and no retries. */
class JdkHttpGet(private val timeout: Duration = Duration.ofSeconds(DEFAULT_TIMEOUT_S)) : HttpGet {
    private val client = HttpClient.newBuilder().connectTimeout(timeout).build()

    override fun get(url: String): String {
        val request =
            HttpRequest.newBuilder(URI.create(url))
                .timeout(timeout)
                .header("Accept", "application/json")
                .header("User-Agent", "RoadSense-datajob")
                .GET()
                .build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != OK) throw IOException("HTTP ${response.statusCode()} for $url")
        return response.body()
    }

    private companion object {
        const val DEFAULT_TIMEOUT_S = 120L
        const val OK = 200
    }
}
