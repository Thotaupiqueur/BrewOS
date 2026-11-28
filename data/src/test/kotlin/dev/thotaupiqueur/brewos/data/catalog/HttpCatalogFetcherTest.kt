package dev.thotaupiqueur.brewos.data.catalog

import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URI
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * Against a local one-answer server. The https requirement is checked by the repository, not here.
 */
class HttpCatalogFetcherTest {
    private val server = ServerSocket(0, 1, InetAddress.getLoopbackAddress())

    @After
    fun close() = server.close()

    private fun answering(status: String, body: ByteArray): URI {
        thread(isDaemon = true) {
            runCatching {
                server.accept().use { socket ->
                    val input = socket.getInputStream().bufferedReader()
                    while (!input.readLine().isNullOrEmpty()) Unit
                    socket.getOutputStream().apply {
                        write(
                            ("HTTP/1.1 $status\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n")
                                .toByteArray(),
                        )
                        write(body)
                        flush()
                    }
                }
            }
        }
        return URI("http://${server.inetAddress.hostAddress}:${server.localPort}/catalog.json")
    }

    @Test
    fun readsAUtf8Body() {
        val uri = answering("200 OK", "{\"name\": \"pêche\"}".toByteArray())

        assertEquals("{\"name\": \"pêche\"}", HttpCatalogFetcher().fetch(uri))
    }

    @Test
    fun anErrorStatusIsAFailure() {
        val uri = answering("404 Not Found", "absent".toByteArray())

        assertThrows(IOException::class.java) { HttpCatalogFetcher().fetch(uri) }
    }

    @Test
    fun aBodyLargerThanTheLimitIsRefused() {
        val uri = answering("200 OK", ByteArray(11) { 'a'.code.toByte() })

        assertThrows(IOException::class.java) { HttpCatalogFetcher(maxBytes = 10).fetch(uri) }
    }

    @Test
    fun textThatIsNotUtf8IsRefusedRatherThanAltered() {
        val uri = answering("200 OK", byteArrayOf(0x7B, 0xE9.toByte(), 0x7D))

        assertThrows(IOException::class.java) { HttpCatalogFetcher().fetch(uri) }
    }
}
