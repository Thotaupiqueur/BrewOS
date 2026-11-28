package dev.thotaupiqueur.brewos.data.catalog

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/**
 * Downloads a text file. Error messages are in French, they are shown to the user. The size limit
 * protects the memory of the device; the bundled catalogue is far smaller.
 */
class HttpCatalogFetcher(
    private val maxBytes: Int = MAX_BYTES,
    private val timeoutMillis: Int = TIMEOUT_MILLIS,
    private val acceptedStatuses: Set<Int> = setOf(HttpURLConnection.HTTP_OK),
) {

    /** Blocking. Redirections that change the protocol are not followed. */
    fun fetch(uri: URI): String {
        val connection = uri.toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = timeoutMillis
            connection.readTimeout = timeoutMillis
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json")
            val status = connection.responseCode
            if (status !in acceptedStatuses) throw IOException("réponse HTTP $status du serveur.")
            return decode(connection.inputStream.use { readLimited(it) })
        } finally {
            connection.disconnect()
        }
    }

    private fun readLimited(input: java.io.InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) return output.toByteArray()
            if (output.size() + count > maxBytes) {
                throw IOException("fichier trop volumineux (plus de $maxBytes octets).")
            }
            output.write(buffer, 0, count)
        }
    }

    private fun decode(bytes: ByteArray): String = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (error: java.nio.charset.CharacterCodingException) {
        throw IOException("le fichier n'est pas un texte UTF-8.", error)
    }

    private companion object {
        const val MAX_BYTES = 2 * 1024 * 1024
        const val TIMEOUT_MILLIS = 15_000
    }
}
