package dev.aliarslan.musvedde.data.file

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

data class TextFormat(val bom: Boolean, val crlf: Boolean)

class NotPlainTextException : Exception("Not a UTF-8 text file")

class FileTooLargeException : Exception("File is larger than ${TextCodec.MAX_BYTES} bytes")

object TextCodec {
    const val MAX_BYTES = 2 * 1024 * 1024

    private val BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    fun decode(bytes: ByteArray): Pair<String, TextFormat> {
        if (bytes.size > MAX_BYTES) throw FileTooLargeException()
        val bom = bytes.size >= BOM.size && bytes.copyOfRange(0, BOM.size).contentEquals(BOM)
        val content = if (bom) bytes.copyOfRange(BOM.size, bytes.size) else bytes
        val text = try {
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(content))
                .toString()
        } catch (_: CharacterCodingException) {
            throw NotPlainTextException()
        }
        if ('\u0000' in text) throw NotPlainTextException()
        val crlf = "\r\n" in text
        return (if (crlf) text.replace("\r\n", "\n") else text) to TextFormat(bom, crlf)
    }

    fun encode(text: String, format: TextFormat): ByteArray {
        val body = (if (format.crlf) text.replace("\r\n", "\n").replace("\n", "\r\n") else text).toByteArray()
        return if (format.bom) BOM + body else body
    }
}
