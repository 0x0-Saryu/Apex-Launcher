package com.movtery.zalithlauncher.game.version.saves.cloud

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GoogleDriveBackupRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var client: HttpClient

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
        server.shutdown()
    }

    @Test
    fun `resumable chunked upload creates folder and completes final chunk`() = runBlocking {
        val archive = tempFolder.newFile("world.zip")
        val payload = ByteArray(16) { (it + 1).toByte() }
        archive.writeBytes(payload)

        val repo = GoogleDriveBackupRepository(
            httpClient = client,
            tokenProvider = { "drive-token" },
            filesEndpoint = server.url("/drive/v3/files").toString(),
            uploadEndpoint = server.url("/upload/drive/v3/files").toString(),
            chunkSizeBytes = 10
        )

        // 1. Folder query returns empty
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"files":[]}""")
                .build()
        )
        // 2. Folder creation
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"id":"folder-1","name":"ApexLauncherBackups"}""")
                .build()
        )
        // 3. Resumable upload init returns Location header
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Location", server.url("/upload/session/abc").toString())
                .body("")
                .build()
        )
        // 4. First chunk -> 308 Resume Incomplete
        server.enqueue(MockResponse.Builder().code(308).body("").build())
        // 5. Final chunk -> 200 File metadata
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"id":"file-99","name":"world.zip","size":"16","modifiedTime":"2026-12-08T10:00:00Z","appProperties":{"apex_mc_version":"1.21.4"}}""")
                .build()
        )

        val result = repo.uploadWorldArchive(
            archiveFile = archive,
            remoteFileName = "world.zip",
            minecraftVersion = "1.21.4"
        )

        assertEquals("file-99", result.fileId)
        assertEquals(16L, result.sizeBytes)
        assertEquals("1.21.4", result.versionTag)

        server.takeRequest() // folder search
        server.takeRequest() // folder create
        val initReq = server.takeRequest()
        assertEquals("Bearer drive-token", initReq.headers["Authorization"])
        assertEquals("16", initReq.headers["X-Upload-Content-Length"])

        val chunk1 = server.takeRequest()
        assertEquals("bytes 0-9/16", chunk1.headers["Content-Range"])

        val chunk2 = server.takeRequest()
        assertEquals("bytes 10-15/16", chunk2.headers["Content-Range"])
    }

    @Test
    fun `lists downloads and deletes cloud backups`() = runBlocking {
        val repo = GoogleDriveBackupRepository(
            httpClient = client,
            tokenProvider = { "drive-token" },
            filesEndpoint = server.url("/drive/v3/files").toString(),
            uploadEndpoint = server.url("/upload/drive/v3/files").toString()
        )

        server.enqueue(MockResponse.Builder().code(200).body("""{"files":[{"id":"folder-1","name":"ApexLauncherBackups"}]}""").build())
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"files":[{"id":"b1","name":"Survival_1.21.4.zip","size":"4096","modifiedTime":"2026-12-08T11:00:00Z","appProperties":{"apex_mc_version":"1.21.4"}}]}""")
                .build()
        )
        val binary = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body(Buffer().write(binary))
                .build()
        )
        server.enqueue(MockResponse.Builder().code(204).body("").build())

        val list = repo.listBackups()
        assertEquals(1, list.size)
        assertEquals("Survival_1.21.4.zip", list.first().fileName)

        val dest = tempFolder.newFile("restored.zip")
        repo.downloadBackup("b1", dest)
        assertArrayEquals(binary, dest.readBytes())

        repo.deleteBackup("b1")
        server.takeRequest()
        server.takeRequest()
        server.takeRequest()
        val deleteReq = server.takeRequest()
        assertEquals("DELETE", deleteReq.method)
        assertEquals("/drive/v3/files/b1", deleteReq.url.encodedPath)
    }
}
