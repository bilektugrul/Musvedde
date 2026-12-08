package dev.aliarslan.musvedde.data.file

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.aliarslan.musvedde.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.InputStream
import javax.inject.Inject

data class OpenedFile(val name: String, val text: String, val format: TextFormat)

class NoWritePermissionException(cause: Throwable) : Exception(cause)

class TextFileStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val io: CoroutineDispatcher,
) {
    suspend fun open(uri: Uri): OpenedFile = withContext(io) {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readAtMost(TextCodec.MAX_BYTES + 1) }
            ?: throw FileNotFoundException(uri.toString())
        val (text, format) = TextCodec.decode(bytes)
        OpenedFile(name(uri), text, format)
    }

    suspend fun write(uri: Uri, text: String, format: TextFormat) = withContext(io) {
        val bytes = TextCodec.encode(text, format)
        val out = try {
            context.contentResolver.openOutputStream(uri, "wt")
        } catch (e: SecurityException) {
            throw NoWritePermissionException(e)
        } catch (e: FileNotFoundException) {
            throw NoWritePermissionException(e)
        } ?: throw NoWritePermissionException(FileNotFoundException(uri.toString()))
        out.use { it.write(bytes) }
    }

    fun name(uri: Uri): String =
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: uri.toString()

    private fun InputStream.readAtMost(limit: Int): ByteArray {
        val buffer = ByteArray(limit)
        var read = 0
        while (read < limit) {
            val n = read(buffer, read, limit - read)
            if (n < 0) break
            read += n
        }
        return buffer.copyOf(read)
    }
}
