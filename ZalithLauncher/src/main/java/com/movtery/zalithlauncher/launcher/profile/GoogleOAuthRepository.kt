/*
 * Apex Launcher (derivative of Zalith Launcher 2)
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.launcher.profile

import com.movtery.zalithlauncher.BuildKeys
import com.movtery.zalithlauncher.path.GLOBAL_CLIENT
import com.movtery.zalithlauncher.path.GLOBAL_JSON
import com.movtery.zalithlauncher.utils.logging.Logger
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.Parameters
import io.ktor.http.URLBuilder
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * Handles Google OAuth 2.0 PKCE loopback authentication, token refresh, and profile fetching.
 */
class GoogleOAuthRepository(
    private val clientIdProvider: () -> String = { BuildKeys.GOOGLE_OAUTH_CLIENT_ID },
    private val clientSecretProvider: () -> String = { BuildKeys.GOOGLE_OAUTH_CLIENT_SECRET },
    private val httpClient: HttpClient = GLOBAL_CLIENT,
    private val tokenStorage: TokenStorage = SecureTokenCipher(),
    private val authorizationEndpoint: String = GOOGLE_AUTH_ENDPOINT,
    private val tokenEndpoint: String = GOOGLE_TOKEN_ENDPOINT,
    private val userInfoEndpoint: String = GOOGLE_USERINFO_ENDPOINT,
    private val revokeEndpoint: String = GOOGLE_REVOKE_ENDPOINT,
    private val clockSeconds: () -> Long = { System.currentTimeMillis() / 1000L }
) {
    private val refreshMutex = Mutex()
    private val json = GLOBAL_JSON

    @Serializable
    internal data class StoredTokens(
        val accessToken: String,
        val refreshToken: String? = null,
        val expiresAtEpochSeconds: Long,
        val scope: String = ""
    )

    @Serializable
    internal data class TokenResponseDto(
        @SerialName("access_token") val accessToken: String,
        @SerialName("refresh_token") val refreshToken: String? = null,
        @SerialName("expires_in") val expiresIn: Long = 3600L,
        @SerialName("scope") val scope: String = ""
    )

    @Serializable
    internal data class UserInfoDto(
        @SerialName("sub") val subject: String,
        @SerialName("name") val name: String? = null,
        @SerialName("email") val email: String? = null,
        @SerialName("picture") val picture: String? = null
    ) {
        fun toDomain(): GoogleProfile = GoogleProfile(
            subject = subject,
            displayName = name?.takeIf { it.isNotBlank() }
                ?: email?.substringBefore('@')
                ?: subject,
            email = email,
            photoUrl = picture
        )
    }

    /**
     * Builds the Google authorization URL with PKCE S256 challenge.
     */
    fun buildAuthorizationUrl(
        clientId: String,
        redirectUri: String,
        codeChallenge: String,
        state: String,
        scopes: List<String> = DEFAULT_SCOPES
    ): String {
        val builder = URLBuilder(authorizationEndpoint)
        builder.parameters.apply {
            append("client_id", clientId)
            append("redirect_uri", redirectUri)
            append("response_type", "code")
            append("scope", scopes.joinToString(" "))
            append("code_challenge", codeChallenge)
            append("code_challenge_method", "S256")
            append("state", state)
            append("access_type", "offline")
            append("prompt", "consent")
        }
        return builder.buildString()
    }

    /**
     * Runs an interactive OAuth 2.0 PKCE loopback sign-in flow and returns the linked [GoogleProfile].
     */
    suspend fun signInInteractive(
        scopes: List<String> = DEFAULT_SCOPES,
        openBrowser: suspend (authUrl: String) -> Unit
    ): GoogleProfile = withContext(Dispatchers.IO) {
        val clientId = clientIdProvider().trim()
        require(clientId.isNotEmpty()) {
            "Google OAuth client ID is not configured (GOOGLE_OAUTH_CLIENT_ID)."
        }

        val codeVerifier = generateCodeVerifier()
        val codeChallenge = deriveCodeChallenge(codeVerifier)
        val expectedState = generateState()
        val authCodeDeferred = CompletableDeferred<String>()

        val server = embeddedServer(CIO, host = "127.0.0.1", port = 0) {
            routing {
                get("/oauth2callback") {
                    val error = call.request.queryParameters["error"]
                    val state = call.request.queryParameters["state"]
                    val code = call.request.queryParameters["code"]

                    when {
                        error != null -> {
                            call.respondText(
                                text = callbackHtml("Sign-in cancelled or rejected ($error). You can return to Apex Launcher."),
                                contentType = ContentType.Text.Html,
                                status = HttpStatusCode.BadRequest
                            )
                            authCodeDeferred.completeExceptionally(
                                IllegalStateException("Google OAuth failed: $error")
                            )
                        }
                        state != expectedState -> {
                            call.respondText(
                                text = callbackHtml("OAuth state mismatch. Please retry from Apex Launcher."),
                                contentType = ContentType.Text.Html,
                                status = HttpStatusCode.BadRequest
                            )
                            authCodeDeferred.completeExceptionally(
                                SecurityException("OAuth state verification failed")
                            )
                        }
                        code.isNullOrBlank() -> {
                            call.respondText(
                                text = callbackHtml("Missing authorization code."),
                                contentType = ContentType.Text.Html,
                                status = HttpStatusCode.BadRequest
                            )
                            authCodeDeferred.completeExceptionally(
                                IllegalStateException("Missing OAuth authorization code")
                            )
                        }
                        else -> {
                            call.respondText(
                                text = callbackHtml("Google account linked. You may now return to Apex Launcher."),
                                contentType = ContentType.Text.Html,
                                status = HttpStatusCode.OK
                            )
                            authCodeDeferred.complete(code)
                        }
                    }
                }
            }
        }

        server.start(wait = false)
        try {
            val port = server.engine.resolvedConnectors().firstOrNull()?.port
                ?: error("Unable to bind loopback OAuth port")
            val redirectUri = "http://127.0.0.1:$port/oauth2callback"
            val authUrl = buildAuthorizationUrl(
                clientId = clientId,
                redirectUri = redirectUri,
                codeChallenge = codeChallenge,
                state = expectedState,
                scopes = scopes
            )
            withContext(Dispatchers.Main) {
                openBrowser(authUrl)
            }
            val code = withTimeout(SIGN_IN_TIMEOUT_MS) {
                authCodeDeferred.await()
            }
            exchangeAuthorizationCode(
                code = code,
                codeVerifier = codeVerifier,
                redirectUri = redirectUri,
                clientId = clientId
            )
            fetchUserProfile()
        } finally {
            runCatching { server.stop(gracePeriodMillis = 250, timeoutMillis = 1000) }
        }
    }

    /**
     * Exchanges an authorization [code] + PKCE [codeVerifier] for OAuth tokens and persists them encrypted.
     */
    suspend fun exchangeAuthorizationCode(
        code: String,
        codeVerifier: String,
        redirectUri: String,
        clientId: String = clientIdProvider().trim()
    ): GoogleProfile? = withContext(Dispatchers.IO) {
        val clientSecret = clientSecretProvider().trim()
        val responseText = httpClient.post(tokenEndpoint) {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("grant_type", "authorization_code")
                        append("code", code)
                        append("client_id", clientId)
                        if (clientSecret.isNotEmpty()) {
                            append("client_secret", clientSecret)
                        }
                        append("redirect_uri", redirectUri)
                        append("code_verifier", codeVerifier)
                    }
                )
            )
        }.body<String>()

        val dto = json.decodeFromString<TokenResponseDto>(responseText)
        val tokens = StoredTokens(
            accessToken = dto.accessToken,
            refreshToken = dto.refreshToken,
            expiresAtEpochSeconds = clockSeconds() + dto.expiresIn,
            scope = dto.scope
        )
        persistTokens(tokens)
        runCatching { fetchUserProfile() }.getOrNull()
    }

    /**
     * Fetches the currently authenticated Google user's profile via OpenID Connect userinfo.
     */
    suspend fun fetchUserProfile(): GoogleProfile = withContext(Dispatchers.IO) {
        val token = getValidAccessToken()
            ?: error("Not signed into Google")
        val responseText = httpClient.get(userInfoEndpoint) {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body<String>()
        json.decodeFromString<UserInfoDto>(responseText).toDomain()
    }

    /**
     * Returns a non-expired access token, refreshing it automatically when needed.
     */
    suspend fun getValidAccessToken(): String? = refreshMutex.withLock {
        val stored = readStoredTokens() ?: return@withLock null
        val now = clockSeconds()
        if (stored.expiresAtEpochSeconds - EXPIRY_SKEW_SECONDS > now) {
            return@withLock stored.accessToken
        }

        val refreshToken = stored.refreshToken?.takeIf { it.isNotBlank() } ?: return@withLock null
        val clientId = clientIdProvider().trim()
        if (clientId.isEmpty()) return@withLock null

        val refreshed = refreshAccessToken(clientId, refreshToken, stored.scope)
        persistTokens(refreshed)
        refreshed.accessToken
    }

    /**
     * Returns true when a valid refresh or non-expired access token exists locally.
     */
    fun hasStoredSession(): Boolean {
        val stored = readStoredTokens() ?: return false
        return !stored.refreshToken.isNullOrBlank() ||
            stored.expiresAtEpochSeconds > clockSeconds()
    }

    /**
     * Revokes tokens cleanly (best-effort network call) and removes encrypted credentials.
     */
    suspend fun signOut() = withContext(Dispatchers.IO) {
        refreshMutex.withLock {
            val stored = readStoredTokens()
            val tokenToRevoke = stored?.refreshToken ?: stored?.accessToken
            tokenStorage.clear()
            if (!tokenToRevoke.isNullOrBlank()) {
                runCatching {
                    httpClient.post(revokeEndpoint) {
                        setBody(
                            FormDataContent(
                                Parameters.build {
                                    append("token", tokenToRevoke)
                                }
                            )
                        )
                    }
                }.onFailure { th ->
                    Logger.warning(TAG, "Best-effort Google token revocation failed: ${th.message}")
                }
            }
        }
    }

    private suspend fun refreshAccessToken(
        clientId: String,
        refreshToken: String,
        previousScope: String
    ): StoredTokens {
        val clientSecret = clientSecretProvider().trim()
        val responseText = httpClient.post(tokenEndpoint) {
            setBody(
                FormDataContent(
                    Parameters.build {
                        append("grant_type", "refresh_token")
                        append("refresh_token", refreshToken)
                        append("client_id", clientId)
                        if (clientSecret.isNotEmpty()) {
                            append("client_secret", clientSecret)
                        }
                    }
                )
            )
        }.body<String>()

        val dto = json.decodeFromString<TokenResponseDto>(responseText)
        return StoredTokens(
            accessToken = dto.accessToken,
            refreshToken = dto.refreshToken ?: refreshToken,
            expiresAtEpochSeconds = clockSeconds() + dto.expiresIn,
            scope = dto.scope.ifBlank { previousScope }
        )
    }

    private fun readStoredTokens(): StoredTokens? {
        val raw = tokenStorage.read() ?: return null
        return runCatching { json.decodeFromString<StoredTokens>(raw) }
            .onFailure { tokenStorage.clear() }
            .getOrNull()
    }

    private fun persistTokens(tokens: StoredTokens) {
        tokenStorage.write(json.encodeToString(tokens))
    }

    private fun callbackHtml(message: String): String =
        "<!doctype html><html><body style=\"font-family:sans-serif;padding:24px;background:#18181B;color:#F4F4F5\"><h2>Apex Launcher</h2><p>$message</p></body></html>"

    companion object {
        private const val TAG = "GoogleOAuthRepository"
        const val GOOGLE_AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
        const val GOOGLE_TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token"
        const val GOOGLE_USERINFO_ENDPOINT = "https://openidconnect.googleapis.com/v1/userinfo"
        const val GOOGLE_REVOKE_ENDPOINT = "https://oauth2.googleapis.com/revoke"
        const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"
        private const val EXPIRY_SKEW_SECONDS = 60L
        private const val SIGN_IN_TIMEOUT_MS = 180_000L

        val DEFAULT_SCOPES = listOf(
            "openid",
            "email",
            "profile",
            SCOPE_DRIVE_FILE
        )

        fun generateCodeVerifier(): String {
            val bytes = ByteArray(64)
            SecureRandom().nextBytes(bytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }

        fun deriveCodeChallenge(codeVerifier: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(codeVerifier.toByteArray(Charsets.US_ASCII))
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
        }

        fun generateState(): String {
            val bytes = ByteArray(24)
            SecureRandom().nextBytes(bytes)
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        }
    }
}
