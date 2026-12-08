package dev.aliarslan.musvedde.data.file

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class TextCodecTest {
    private val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    @Test
    fun plainUtf8RoundTrips() {
        val bytes = "{\n  \"şehir\": \"İzmir\"\n}\n".toByteArray()
        val (text, format) = TextCodec.decode(bytes)

        assertThat(text).isEqualTo("{\n  \"şehir\": \"İzmir\"\n}\n")
        assertThat(format).isEqualTo(TextFormat(bom = false, crlf = false))
        assertThat(TextCodec.encode(text, format)).isEqualTo(bytes)
    }

    @Test
    fun bomIsKeptAndHidden() {
        val bytes = bom + "a=1\n".toByteArray()
        val (text, format) = TextCodec.decode(bytes)

        assertThat(text).isEqualTo("a=1\n")
        assertThat(format.bom).isTrue()
        assertThat(TextCodec.encode("a=2\n", format)).isEqualTo(bom + "a=2\n".toByteArray())
    }

    @Test
    fun crlfBecomesLfAndComesBack() {
        val (text, format) = TextCodec.decode("a\r\nb\r\n".toByteArray())

        assertThat(text).isEqualTo("a\nb\n")
        assertThat(format.crlf).isTrue()
        assertThat(TextCodec.encode("a\nc\nd\n", format)).isEqualTo("a\r\nc\r\nd\r\n".toByteArray())
    }

    @Test
    fun trailingNewlinePresenceIsKept() {
        val (text, format) = TextCodec.decode("no newline".toByteArray())

        assertThat(text).isEqualTo("no newline")
        assertThat(TextCodec.encode(text, format)).isEqualTo("no newline".toByteArray())
    }

    @Test
    fun invalidUtf8IsRejected() {
        assertThrows(NotPlainTextException::class.java) {
            TextCodec.decode(byteArrayOf(0xC3.toByte(), 0x28))
        }
    }

    @Test
    fun nulBytesAreRejected() {
        assertThrows(NotPlainTextException::class.java) {
            TextCodec.decode(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00, 0x00))
        }
    }

    @Test
    fun tooLargeIsRejected() {
        assertThrows(FileTooLargeException::class.java) {
            TextCodec.decode(ByteArray(TextCodec.MAX_BYTES + 1) { 'a'.code.toByte() })
        }
    }

    @Test
    fun emptyFileRoundTripsToZeroBytes() {
        val (text, format) = TextCodec.decode(ByteArray(0))

        assertThat(text).isEmpty()
        assertThat(TextCodec.encode(text, format)).isEmpty()
    }
}
