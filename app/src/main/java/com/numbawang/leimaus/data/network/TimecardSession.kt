package com.numbawang.leimaus.data.network

import com.numbawang.leimaus.data.preferences.DEFAULT_URL
import com.numbawang.leimaus.data.preferences.LEGACY_GRAPHQL_URL
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.IOException
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

internal fun timecardUrls(configuredUrl: String): List<String> {
    val clean = configuredUrl.trim().trimEnd('/')
    val url = if ("://" in clean) clean else "https://$clean"
    return if ("graphql" in url && url != DEFAULT_URL && url != LEGACY_GRAPHQL_URL) {
        listOf(url, DEFAULT_URL)
    } else listOf(DEFAULT_URL)
}

internal class SessionCookies : CookieJar {
    private val cookies = mutableListOf<Cookie>()

    @Synchronized override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        for (cookie in cookies) {
            this.cookies.removeAll { it.name == cookie.name && it.domain == cookie.domain && it.path == cookie.path }
            if (cookie.expiresAt > System.currentTimeMillis()) this.cookies.add(cookie)
        }
    }

    @Synchronized override fun loadForRequest(url: HttpUrl): List<Cookie> =
        cookies.filter { it.expiresAt > System.currentTimeMillis() && it.matches(url) }
}

internal fun OkHttpClient.forApprovalSession(): OkHttpClient =
    newBuilder().cookieJar(SessionCookies()).retryOnConnectionFailure(false)
        .followRedirects(false).followSslRedirects(false).build()

internal class TimecardSession private constructor(
    private val client: OkHttpClient, private val url: HttpUrl, val token: String,
) {
    fun post(payload: String): Response {
        val request = Request.Builder().url(url).addHeaders(token)
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType())).build()
        return client.newCall(request).execute()
    }

    companion object {
        fun login(
            client: OkHttpClient, moshi: Moshi, serverUrl: String, username: String, password: String,
        ): TimecardSession {
            val payload = GraphQLQueries.buildLoginPayload(username, password)
            val urls = timecardUrls(serverUrl)
            for ((index, url) in urls.withIndex()) {
                val request = Request.Builder().url(url).addHeaders()
                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType())).build()
                try {
                    client.newCall(request).execute().use { response ->
                        if (response.code == 404 && index < urls.lastIndex) return@use
                        check(response.isSuccessful) { "Kirjautuminen epäonnistui (HTTP ${response.code})." }
                        val result = moshi.parseGraphQLResponse(response.body?.string().orEmpty())
                        val login = result?.data?.login
                        check(login?.success == true) {
                            (login?.errors.orEmpty() + result?.errors.orEmpty()).joinToString("; ") { it.message }
                                .ifBlank { "Kirjautuminen epäonnistui." }
                        }
                        val token = login.token
                        check(!token.isNullOrBlank()) { "Palvelin ei palauttanut kirjautumistunnistetta." }
                        return TimecardSession(client, response.request.url, token)
                    }
                } catch (e: IOException) {
                    if (index == urls.lastIndex) throw e
                }
            }
            error("Kirjautumisosoite puuttuu.")
        }
    }
}

internal fun Request.Builder.addHeaders(token: String = ""): Request.Builder {
    header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
    header("Content-Type", "application/json")
    header("Accept", "application/json")
    header("Origin", "https://app.tuntivelho.com")
    if (token.isNotBlank()) {
        header("Authorization", token)
    }
    return this
}

internal fun Moshi.parseGraphQLResponse(jsonString: String): GraphQLResponse? {
    return try {
        val trimmed = jsonString.trim()
        if (trimmed.startsWith("[")) {
            val listType = Types.newParameterizedType(List::class.java, GraphQLResponse::class.java)
            val list = adapter<List<GraphQLResponse>>(listType).fromJson(trimmed)
            list?.firstOrNull()
        } else {
            adapter(GraphQLResponse::class.java).fromJson(trimmed)
        }
    } catch (e: Exception) {
        null
    }
}
