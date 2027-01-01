package com.enfiles.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.enfiles.data.security.CryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Collections

/**
 * Stores one small, encrypted logo per account.
 * The file is named after the credential id: icons/<id>.enc
 */
class IconStorage(context: Context) {

    private val resolver = context.applicationContext.contentResolver
    private val dir = File(context.applicationContext.filesDir, "icons").apply { mkdirs() }
    private val cache = LruCache<String, ImageBitmap>(128)
    private val missingIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private fun fileFor(id: String) = File(dir, "$id.enc")

    fun exists(id: String): Boolean = fileFor(id).exists()

    /** Returns the in-memory cached logo synchronously, or null if not cached yet. */
    fun getCached(id: String): ImageBitmap? = cache.get(id)

    /** Decodes the picked image and turns it into a small centered square. */
    private fun makeSquareIcon(uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(resolver, uri)
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            // Avoid loading huge photos at full size.
            val longest = maxOf(info.size.width, info.size.height)
            decoder.setTargetSampleSize((longest / 512).coerceAtLeast(1))
        }

        // Cut the largest centered square, then scale it down.
        val side = minOf(decoded.width, decoded.height)
        val square = Bitmap.createBitmap(
            decoded,
            (decoded.width - side) / 2,
            (decoded.height - side) / 2,
            side,
            side
        )
        return Bitmap.createScaledBitmap(square, ICON_SIZE, ICON_SIZE, true)
    }

    /** Shrinks the picked image to a square and saves it encrypted. Returns false on failure. */
    suspend fun save(id: String, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val bitmap = makeSquareIcon(uri)
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            fileFor(id).writeBytes(CryptoManager.encrypt(out.toByteArray()))
            missingIds.remove(id)
            cache.put(id, bitmap.asImageBitmap())
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Shows how a picked image will look, without saving anything. */
    suspend fun preview(uri: Uri): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            makeSquareIcon(uri).asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

    /** Returns the saved logo, or null if the account has none. */
    suspend fun load(id: String): ImageBitmap? {
        cache.get(id)?.let { return it }
        if (missingIds.contains(id)) return null

        return withContext(Dispatchers.IO) {
            val file = fileFor(id)
            if (!file.exists()) {
                missingIds.add(id)
                return@withContext null
            }
            try {
                val bytes = CryptoManager.decrypt(file.readBytes())
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                if (bitmap != null) {
                    cache.put(id, bitmap)
                }
                bitmap
            } catch (e: Exception) {
                null
            }
        }
    }

    /** The plain PNG bytes of the saved logo (for backups), or null if there is none. */
    suspend fun exportBytes(id: String): ByteArray? = withContext(Dispatchers.IO) {
        val file = fileFor(id)
        if (!file.exists()) return@withContext null
        try {
            CryptoManager.decrypt(file.readBytes())
        } catch (e: Exception) {
            null
        }
    }

    /** Saves a logo from a backup, encrypted again with this phone's key. */
    suspend fun importBytes(id: String, png: ByteArray): Boolean = withContext(Dispatchers.IO) {
        // Only plain ids are allowed, so a bad backup can't write outside the icons folder.
        if (!id.matches(Regex("[A-Za-z0-9-]+"))) return@withContext false
        try {
            val bitmap = BitmapFactory.decodeByteArray(png, 0, png.size) ?: return@withContext false
            fileFor(id).writeBytes(CryptoManager.encrypt(png))
            missingIds.remove(id)
            cache.put(id, bitmap.asImageBitmap())
            true
        } catch (e: Exception) {
            false
        }
    }

    fun delete(id: String) {
        cache.remove(id)
        missingIds.add(id)
        fileFor(id).delete()
    }

    private companion object {
        const val ICON_SIZE = 256
    }
}