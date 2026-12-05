package com.example.data

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.ui.keyboard.util.ImageFormat
import com.example.ui.keyboard.util.ImageFormatDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

object ClipboardImageHelper {

    private const val CLIPBOARD_IMAGES_DIR = "clipboard_images"
    private const val MAX_DOWNLOAD_BYTES = 10L * 1024L * 1024L

    // Tracks URIs recently placed on ClipboardManager by our own app to prevent listener duplication/loops.
    private val recentInternalCopyUris = ConcurrentHashMap<String, Long>()

    fun markInternalCopy(uriString: String) {
        val now = System.currentTimeMillis()
        recentInternalCopyUris[uriString] = now
        // Prune stale entries older than 30 seconds
        val iterator = recentInternalCopyUris.entries.iterator()
        while (iterator.hasNext()) {
            if (now - iterator.next().value > 30_000L) {
                iterator.remove()
            }
        }
    }

    fun wasRecentlyCopiedInternally(uriString: String?, windowMs: Long = 5_000L): Boolean {
        if (uriString.isNullOrBlank()) return false
        val ts = recentInternalCopyUris[uriString] ?: return false
        return (System.currentTimeMillis() - ts) <= windowMs
    }

    /**
     * Resolves a FileProvider URI belonging to this app back to its backing local File path if present.
     */
    fun resolveOwnFileProviderPath(context: Context, uriString: String?): String? {
        if (uriString.isNullOrBlank()) return null
        val authority = "${context.packageName}.fileprovider"
        val parsed = try {
            Uri.parse(uriString)
        } catch (_: Exception) {
            return null
        }
        if (parsed.scheme != "content" || parsed.authority != authority) return null

        val segments = parsed.pathSegments
        if (segments.size < 2) return null
        val rootName = segments[0]
        val relPath = segments.drop(1).joinToString(File.separator)

        val baseDir: File? = when (rootName) {
            "clipboard_images" -> File(context.filesDir, CLIPBOARD_IMAGES_DIR)
            "synced_clips" -> File(context.filesDir, "synced_clips")
            "stickers", "internal_stickers" -> File(context.filesDir, "stickers")
            "gif_stickers" -> File(context.filesDir, "gif_stickers")
            "png_stickers" -> File(context.filesDir, "png_stickers")
            "files" -> context.filesDir
            "gif_cache" -> File(context.cacheDir, "gif_stickers")
            "cache" -> context.cacheDir
            else -> null
        }
        if (baseDir != null) {
            val candidate = File(baseDir, relPath)
            if (candidate.exists() && candidate.isFile && candidate.length() > 0L) {
                return candidate.absolutePath
            }
        }
        return null
    }

    /**
     * Copies any external Uri (content://, file://, http(s)://) or file path into internal
     * app storage so that external content provider permissions never expire and images
     * are never rendered blank or copied as broken links across keyboard sessions.
     *
     * Preserves the real image extension (png, jpg, webp, gif) detected from magic bytes.
     * Returns the persistent absolute file path, or "" if the source cannot be persisted as an image.
     */
    fun persistImageLocally(context: Context, sourceUri: String?): String {
        if (sourceUri.isNullOrBlank()) return ""
        val trimmed = sourceUri.trim()

        try {
            // If this is already our own FileProvider URI, resolve directly instead of duplicating.
            resolveOwnFileProviderPath(context, trimmed)?.let { return it }

            val imagesDir = File(context.filesDir, CLIPBOARD_IMAGES_DIR).apply { mkdirs() }

            // Check if source is already a local file path or file:// URI
            val localCandidate = when {
                trimmed.startsWith("file://") -> Uri.parse(trimmed).path?.let { File(it) }
                trimmed.startsWith("/") -> File(trimmed)
                else -> null
            }

            if (localCandidate != null && localCandidate.exists() && localCandidate.isFile && localCandidate.length() > 0L) {
                val detected = ImageFormatDetector.detectFormat(localCandidate)
                val inClipboardOrSynced = localCandidate.canonicalPath.startsWith(File(context.filesDir, CLIPBOARD_IMAGES_DIR).canonicalPath) ||
                    localCandidate.canonicalPath.startsWith(File(context.filesDir, "synced_clips").canonicalPath)

                if (inClipboardOrSynced) {
                    if (detected == null || extensionMatchesFormat(localCandidate, detected)) {
                        return localCandidate.absolutePath
                    }
                }

                // Copy external local file (or fix mismatched extension) into clipboard_images/
                val ext = detected?.ext ?: localCandidate.extension.lowercase().ifBlank { "png" }
                val targetFile = File(imagesDir, "clip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext")
                localCandidate.inputStream().use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                if (targetFile.exists() && targetFile.length() > 0L) {
                    return targetFile.absolutePath
                }
                return localCandidate.absolutePath
            }

            // Copy from content://, android.resource://, or http(s):// into temp file first
            val tempFile = File(imagesDir, "tmp_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}")
            var mimeHint: String? = null
            var isHttpSource = false

            val stream: InputStream? = try {
                val parsed = Uri.parse(trimmed)
                when {
                    trimmed.startsWith("content://") || trimmed.startsWith("android.resource://") -> {
                        mimeHint = context.contentResolver.getType(parsed)
                        context.contentResolver.openInputStream(parsed)
                    }
                    trimmed.startsWith("http://") || trimmed.startsWith("https://") -> {
                        isHttpSource = true
                        openHttpImageStream(trimmed)?.also { (s, contentType) ->
                            mimeHint = contentType
                            // s is returned below via let/also pattern
                        }?.first
                    }
                    else -> {
                        context.contentResolver.openInputStream(parsed)
                    }
                }
            } catch (_: Exception) {
                null
            }

            if (stream != null) {
                stream.use { input ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var total = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_DOWNLOAD_BYTES) {
                                throw IllegalStateException("Image exceeds max size")
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                }

                if (tempFile.exists() && tempFile.length() > 0L) {
                    val detected = ImageFormatDetector.detectFormat(tempFile)
                    val formatFromMime = mimeHint?.let { ImageFormat.fromMime(it.substringBefore(';').trim()) }
                    val canDecodeBitmap = detected != null || isDecodableBitmapFile(tempFile)

                    if (!isHttpSource || canDecodeBitmap) {
                        val finalExt = detected?.ext ?: formatFromMime?.ext ?: "png"
                        val finalFile = File(
                            imagesDir,
                            "clip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$finalExt"
                        )
                        if (tempFile.renameTo(finalFile)) {
                            return finalFile.absolutePath
                        } else {
                            tempFile.copyTo(finalFile, overwrite = true)
                            tempFile.delete()
                            if (finalFile.exists() && finalFile.length() > 0L) {
                                return finalFile.absolutePath
                            }
                        }
                    }
                }
                tempFile.delete()
            }
        } catch (_: Exception) {}

        // Only return sourceUri if it already points to an existing local file, never a raw external web link
        val fallbackFile = try {
            when {
                trimmed.startsWith("/") -> File(trimmed)
                trimmed.startsWith("file://") -> Uri.parse(trimmed).path?.let { File(it) }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
        return if (fallbackFile != null && fallbackFile.exists() && fallbackFile.length() > 0L) {
            fallbackFile.absolutePath
        } else {
            ""
        }
    }

    /**
     * Resolves a clipboard history image snippet into a FileProvider content:// URI and exact image MIME type,
     * and sets it as the system clipboard primary clip so apps receive the actual image instead of a path or link.
     */
    suspend fun copyImageToClipboardAsync(context: Context, snippet: SnippetEntity): Boolean {
        val rawSource = snippet.imageUri?.takeIf { it.isNotBlank() } ?: snippet.content
        if (rawSource.isBlank()) return false

        val prepared = withContext(Dispatchers.IO) {
            prepareImageClipData(
                context = context,
                rawSource = rawSource,
                label = snippet.title.ifBlank { "Image" },
                mimeHint = snippet.mimeType
            )
        } ?: return false

        return withContext(Dispatchers.Main.immediate) {
            setPrimaryImageClip(context, prepared.first, prepared.second)
        }
    }

    /**
     * Synchronous version for callers already holding a local file or content URI.
     */
    fun copyImageToClipboard(
        context: Context,
        rawSource: String?,
        label: String = "Image",
        mimeHint: String? = null
    ): Boolean {
        if (rawSource.isNullOrBlank()) return false
        val prepared = prepareImageClipData(
            context = context,
            rawSource = rawSource,
            label = label.ifBlank { "Image" },
            mimeHint = mimeHint
        ) ?: return false
        return setPrimaryImageClip(context, prepared.first, prepared.second)
    }

    private fun setPrimaryImageClip(context: Context, contentUri: Uri, clip: ClipData): Boolean {
        return try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
            markInternalCopy(contentUri.toString())
            cm.setPrimaryClip(clip)
            true
        } catch (_: Exception) {
            false
        }
    }

    internal fun prepareImageClipData(
        context: Context,
        rawSource: String,
        label: String,
        mimeHint: String?
    ): Pair<Uri, ClipData>? {
        val localFile = resolveLocalImageFile(context, rawSource) ?: return null
        if (!localFile.exists() || !localFile.isFile || localFile.length() <= 0L) return null

        val detectedFormat = ImageFormatDetector.detectFormat(localFile)
        val hintFormat = mimeHint
            ?.substringBefore(';')
            ?.trim()
            ?.takeIf { it.startsWith("image/") && it != "image/*" }
            ?.let { ImageFormat.fromMime(it) }
        val extFormat = when (localFile.extension.lowercase()) {
            "png" -> ImageFormat.PNG
            "jpg", "jpeg" -> ImageFormat.JPEG
            "webp" -> ImageFormat.WEBP
            "gif" -> ImageFormat.GIF
            else -> null
        }

        val resolvedFormat = detectedFormat ?: extFormat ?: hintFormat ?: ImageFormat.PNG
        val providerFile = ensureFileProviderReadyFile(context, localFile, resolvedFormat) ?: return null

        val authority = "${context.packageName}.fileprovider"
        val contentUri = try {
            FileProvider.getUriForFile(context, authority, providerFile)
        } catch (_: Exception) {
            return null
        }

        val clip = buildImageClipData(context, label, contentUri, resolvedFormat.mime)
        return contentUri to clip
    }

    internal fun buildImageClipData(
        context: Context,
        label: String,
        contentUri: Uri,
        resolvedMime: String
    ): ClipData {
        val safeLabel = label.ifBlank { "Image" }
        val providerMime = try {
            context.contentResolver.getType(contentUri)
        } catch (_: Exception) {
            null
        }

        // Prefer standard ClipData.newUri when FileProvider reports a concrete image/* MIME type;
        // otherwise construct ClipData explicitly so image/* MIME type is always present in ClipDescription.
        return if (!providerMime.isNullOrBlank() && providerMime.startsWith("image/") && providerMime != "image/*") {
            ClipData.newUri(context.contentResolver, safeLabel, contentUri)
        } else {
            ClipData(
                ClipDescription(safeLabel, arrayOf(resolvedMime, ClipDescription.MIMETYPE_TEXT_URILIST)),
                ClipData.Item(contentUri)
            )
        }
    }

    private fun resolveLocalImageFile(context: Context, rawSource: String): File? {
        val trimmed = rawSource.trim()
        if (trimmed.isEmpty()) return null

        resolveOwnFileProviderPath(context, trimmed)?.let { path ->
            return File(path)
        }

        val directFile = when {
            trimmed.startsWith("/") -> File(trimmed)
            trimmed.startsWith("file://") -> Uri.parse(trimmed).path?.let { File(it) }
            else -> null
        }
        if (directFile != null && directFile.exists() && directFile.isFile && directFile.length() > 0L) {
            return directFile
        }

        // Persist content:// or http(s):// sources locally first so we never copy a link
        val persistedPath = persistImageLocally(context, trimmed)
        if (persistedPath.isNotBlank()) {
            val persistedFile = File(persistedPath)
            if (persistedFile.exists() && persistedFile.isFile && persistedFile.length() > 0L) {
                return persistedFile
            }
        }
        return null
    }

    private fun ensureFileProviderReadyFile(
        context: Context,
        sourceFile: File,
        format: ImageFormat
    ): File? {
        val canonicalSrc = try {
            sourceFile.canonicalPath
        } catch (_: Exception) {
            sourceFile.absolutePath
        }
        val filesRoot = try {
            context.filesDir.canonicalPath
        } catch (_: Exception) {
            context.filesDir.absolutePath
        }
        val cacheRoot = try {
            context.cacheDir.canonicalPath
        } catch (_: Exception) {
            context.cacheDir.absolutePath
        }

        val isInsideProviderRoot = canonicalSrc.startsWith(filesRoot) || canonicalSrc.startsWith(cacheRoot)
        if (isInsideProviderRoot && extensionMatchesFormat(sourceFile, format)) {
            return sourceFile
        }

        // Copy into clipboard_images with exact matching extension so FileProvider exposes both the file and image/* MIME type
        val imagesDir = File(context.filesDir, CLIPBOARD_IMAGES_DIR).apply { mkdirs() }
        val baseKey = "${canonicalSrc}_${sourceFile.length()}".hashCode().toUInt().toString(16)
        val stagedFile = File(imagesDir, "share_$baseKey.${format.ext}")
        if (stagedFile.exists() && stagedFile.length() == sourceFile.length()) {
            return stagedFile
        }

        return try {
            sourceFile.inputStream().use { input ->
                stagedFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (stagedFile.exists() && stagedFile.length() > 0L) stagedFile else null
        } catch (_: Exception) {
            null
        }
    }

    private fun extensionMatchesFormat(file: File, format: ImageFormat): Boolean {
        val ext = file.extension.lowercase()
        return when (format) {
            ImageFormat.JPEG -> ext == "jpg" || ext == "jpeg"
            ImageFormat.PNG -> ext == "png"
            ImageFormat.WEBP -> ext == "webp"
            ImageFormat.GIF -> ext == "gif"
        }
    }

    private fun isDecodableBitmapFile(file: File): Boolean {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            opts.outWidth > 0 && opts.outHeight > 0
        } catch (_: Exception) {
            false
        }
    }

    private fun openHttpImageStream(urlString: String): Pair<InputStream, String?>? {
        return try {
            val conn = (URL(urlString).openConnection() as? HttpURLConnection) ?: return null
            conn.connectTimeout = 5000
            conn.readTimeout = 5000
            conn.instanceFollowRedirects = true
            conn.requestMethod = "GET"
            conn.connect()
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return null
            }
            val contentType = conn.contentType
            conn.inputStream to contentType
        } catch (_: Exception) {
            null
        }
    }
}
