package com.movtery.zalithlauncher.launcher.profile

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.URLDecoder
import java.security.MessageDigest
import java.util.Base64

class GoogleOAuthRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var client: HttpClient

    private class InMemoryTokenStorage : TokenStorage {
        private var stored: String? = null
        override fun read(): String? = stored
        override fun write(payload: String) {
            stored = payload
        }
        override fun clear() {
            stored = null
        }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = HttpClient(OkHttp) {
            expectSuccess = true
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }
    }

    @After
    fun tearDown() {
        client.close()
        server.close()
    }

    @Test
    fun `pkce challenge matches sha256 base64url without padding`() {
        val verifier = GoogleOAuthRepository.generateCodeVerifier()
        val challenge = GoogleOAuthRepository.deriveCodeChallenge(verifier)

        assertTrue(verifier.length >= 43)
        assertFalse(challenge.contains("="))
        assertFalse(challenge.contains("+"))
        assertFalse(challenge.contains("/"))

        val expected = Base64.getUrlEncoder().withoutPadding().encodeToString(
            MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        )
        assertEquals(expected, challenge)
    }

    @Test
    fun `exchanges code, fetches profile, refreshes expired access token, and revokes on sign out`() = runBlocking {
        var nowSeconds = 1_700_000_000L
        val storage = InMemoryTokenStorage()
        val repo = GoogleOAuthRepository(
            clientIdProvider = { "test-client-id" },
            clientSecretProvider = { "test-client-secret" },
            httpClient = client,
            tokenStorage = storage,
            tokenEndpoint = server.url("/token").toString(),
            userInfoEndpoint = server.url("/userinfo").toString(),
            revokeEndpoint = server.url("/revoke").toString(),
            clockSeconds = { nowSeconds }
        )

        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "application/json")
                .body("""{"access_token":"access-1","refresh_token":"refresh-1","expires_in":120,"scope":"openid profile"}""")
                .build()
        )
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "application/json")
                .body("""{"sub":"google-123","name":"Alex Player","email":"alex@example.com","picture":"https://example.com/p.png"}""")
                .build()
        )
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "application/json")
                .body("""{"access_token":"access-2","expires_in":3600,"scope":"openid profile"}""")
                .build()
        )
        server.enqueue(MockResponse.Builder().code(200).body("").build())

        val profile = repo.exchangeAuthorizationCode(
            code = "auth-code-xyz",
            codeVerifier = "verifier-123",
            redirectUri = "http://127.0.0.1:8080/oauth2callback"
        )
        assertEquals("google-123", profile?.subject)
        assertEquals("Alex Player", profile?.displayName)
        assertEquals("https://example.com/p.png", profile?.photoUrl)
        assertTrue(repo.hasStoredSession())

        val tokenReq = server.takeRequest()
        val tokenBody = URLDecoder.decode(tokenReq.body?.utf8().orEmpty(), "UTF-8")
        assertTrue(tokenBody.contains("grant_type=authorization_code"))
        assertTrue(tokenBody.contains("code_verifier=verifier-123"))
        assertTrue(tokenBody.contains("client_secret=test-client-secret"))

        val userReq = server.takeRequest()
        assertEquals("Bearer access-1", userReq.headers["Authorization"])

        // Advance clock past expiry skew (120 - 60 = 60s)
        nowSeconds += 75L
        val refreshedToken = repo.getValidAccessToken()
        assertEquals("access-2", refreshedToken)

        val refreshReq = server.takeRequest()
        val refreshBody = URLDecoder.decode(refreshReq.body?.utf8().orEmpty(), "UTF-8")
        assertTrue(refreshBody.contains("grant_type=refresh_token"))
        assertTrue(refreshBody.contains("refresh_token=refresh-1"))
        assertTrue(refreshBody.contains("client_secret=test-client-secret"))

        repo.signOut()
        assertFalse(repo.hasStoredSession())
        assertNotEquals(null, server.takeRequest().body)
    }
}
