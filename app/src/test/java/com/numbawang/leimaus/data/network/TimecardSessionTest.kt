package com.numbawang.leimaus.data.network

import com.numbawang.leimaus.data.preferences.DEFAULT_URL
import com.numbawang.leimaus.data.preferences.LEGACY_GRAPHQL_URL
import com.squareup.moshi.Moshi
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

class TimecardSessionTest {
    @Test fun `old settings resolve to the current mobile endpoint`() {
        for (setting in listOf("", DEFAULT_URL, LEGACY_GRAPHQL_URL, "$LEGACY_GRAPHQL_URL/")) {
            assertEquals(listOf(DEFAULT_URL), timecardUrls(setting))
        }
    }

    @Test fun `overlapping approval sessions send the token verbatim with the matching cookie`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val logins = AtomicInteger()
        val moshi = Moshi.Builder().build()
        val json = moshi.adapter(Any::class.java)
        server.createContext("/graphql") { exchange ->
            val request = json.fromJson(exchange.requestBody.bufferedReader().use { it.readText() })
            var status = 200
            val body = if (request is Map<*, *> && request["operationName"] == "login") {
                val id = logins.incrementAndGet()
                exchange.responseHeaders.add("Set-Cookie", "session=$id; Path=/graphql; HttpOnly")
                """{"data":{"login":{"success":true,"token":"token-$id"}}}"""
            } else {
                val token = exchange.requestHeaders.getFirst("Authorization")
                val cookie = exchange.requestHeaders.getFirst("Cookie")
                val id = cookie?.removePrefix("session=")
                if (id == null || token != "token-$id") status = 401
                """[{"data":{"tyovuorot":{"jaksot":[]}}}]"""
            }.toByteArray()
            exchange.sendResponseHeaders(status, body.size.toLong())
            exchange.responseBody.use { it.write(body) }
        }
        server.start()
        try {
            val client = OkHttpClient()
            val url = "http://127.0.0.1:${server.address.port}/graphql"
            fun login() = TimecardSession.login(client.forApprovalSession(), moshi, url, "test", "test")
            val first = login()
            val second = login()
            for (session in listOf(first, second)) {
                session.post("""[{"query":"query { tyovuorot { jaksot { jaksoid } } }"}]""").use {
                    assertEquals(200, it.code)
                }
            }
            assertEquals(2, logins.get())
        } finally {
            server.stop(0)
        }
    }
}
