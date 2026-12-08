package com.movtery.zalithlauncher.components.jre

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.runBlocking
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.security.MessageDigest

class JreRuntimeDownloaderTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val servers = mutableListOf<MockWebServer>()

    @After
    fun tearDown() {
        servers.forEach { runCatching { it.close() } }
        servers.clear()
    }

    @Test
    fun mapsMajorVersionToExpectedJre() {
        assertEquals(Jre.JRE_8, Jre.fromMajorVersion(8))
        assertEquals(Jre.JRE_17, Jre.fromMajorVersion(16))
        assertEquals(Jre.JRE_17, Jre.fromMajorVersion(17))
        assertEquals(Jre.JRE_21, Jre.fromMajorVersion(21))
        assertEquals(Jre.JRE_25, Jre.fromMajorVersion(22))
        assertEquals(Jre.JRE_25, Jre.fromMajorVersion(25))
    }

    @Test
    fun parsesRemoteManifestAndDropsInvalidEntries() = runBlocking {
        val jsonPayload = """
            {
              "schemaVersion": 1,
              "runtimes": [
                {
                  "id": "jre-21",
                  "jreName": "Internal-21",
                  "majorVersion": 21,
                  "version": "21.0.5",
                  "universal": {
                    "url": "https://example.com/jre-21-universal.tar.xz",
                    "sha256": "ABCDEF012345",
                    "sizeBytes": 30000000
                  },
                  "archBins": {
                    "arm64": {
                      "url": "https://example.com/jre-21-bin-arm64.tar.xz",
                      "sha256": "9999AA",
                      "sizeBytes": 5000000
                    }
                  }
                },
                {
                  "id": "",
                  "jreName": "broken",
                  "majorVersion": 0,
                  "version": "0",
                  "universal": { "url": "", "sha256": "" }
                }
              ]
            }
        """.trimIndent()

        val server = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse =
                    MockResponse.Builder()
                        .code(200)
                        .addHeader("Content-Type", "application/json")
                        .body(Buffer().writeUtf8(jsonPayload))
                        .build()
            }
            start()
        }.also { servers.add(it) }

        val entries = JreRuntimeDownloader.fetchManifest(
            manifestUrl = server.url("/runtimes-manifest.json").toString(),
            client = HttpClient(OkHttp),
            forceRefresh = true,
        )
        assertEquals(1, entries.size)
        assertEquals("Internal-21", entries[0].jreName)
        assertEquals("abcdef012345", entries[0].universal.sha256)
        assertTrue(entries[0].archBins.containsKey("arm64"))
    }

    @Test
    fun verifySha256DetectsMatchAndMismatch() {
        val file = tempFolder.newFile("sample.tar.xz")
        val content = "apex-jre-bytes".toByteArray()
        file.writeBytes(content)
        val expected = MessageDigest.getInstance("SHA-256")
            .digest(content)
            .joinToString("") { "%02x".format(it) }

        assertTrue(JreRuntimeDownloader.verifySha256(file, expected))
        assertFalse(JreRuntimeDownloader.verifySha256(file, "0000000000000000"))
    }
}
