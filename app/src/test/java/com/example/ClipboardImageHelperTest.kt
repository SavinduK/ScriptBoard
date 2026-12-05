package com.example

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.example.data.ClipboardImageHelper
import com.example.data.SnippetEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ClipboardImageHelperTest {

    @Test
    fun `clipboard image helper copies actual image content uri with image mime type instead of link`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val imagesDir = File(context.filesDir, "clipboard_images").apply { mkdirs() }
        val testImageFile = File(imagesDir, "test_clip_sample.png")
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        testImageFile.outputStream().use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }

        val snippet = SnippetEntity(
            id = 42L,
            title = "Screenshot",
            content = testImageFile.absolutePath,
            isPinned = false,
            category = "Images",
            imageUri = testImageFile.absolutePath,
            isImage = true,
            mimeType = "image/png"
        )

        val copied = ClipboardImageHelper.copyImageToClipboardAsync(context, snippet)
        assertTrue("Copying a valid clipboard image must succeed", copied)

        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip
        assertNotNull("Primary clip must be populated", clip)
        assertTrue("Clip description must advertise image/* MIME type", clip!!.description.hasMimeType("image/*"))

        val item = clip.getItemAt(0)
        assertNull("Image clip must not place a plain-text path or link into ClipData item text", item.text)
        assertNotNull("Image clip must expose a content URI", item.uri)
        assertEquals("URI scheme must be content:// from FileProvider", "content", item.uri.scheme)
        assertEquals("URI authority must belong to app FileProvider", "${context.packageName}.fileprovider", item.uri.authority)
        assertTrue(
            "Copied internal URI must be flagged to prevent duplicate re-capture",
            ClipboardImageHelper.wasRecentlyCopiedInternally(item.uri.toString())
        )
        assertEquals(
            "Own FileProvider URI must resolve back to local clipboard file",
            testImageFile.absolutePath,
            ClipboardImageHelper.resolveOwnFileProviderPath(context, item.uri.toString())
        )

        testImageFile.delete()

        // Also verify a JPEG file previously saved with a mismatched .png extension stages cleanly as .jpg / image/jpeg
        val mismatchedFile = File(imagesDir, "legacy_mismatched_clip.png")
        val jpgBmp = Bitmap.createBitmap(12, 12, Bitmap.Config.RGB_565)
        mismatchedFile.outputStream().use { out ->
            val ok = jpgBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            assertTrue("Test JPEG compression should succeed", ok)
        }
        assertTrue("Test JPEG file must be non-empty", mismatchedFile.length() > 12L)

        val jpgSnippet = SnippetEntity(
            id = 43L,
            title = "Photo",
            content = mismatchedFile.absolutePath,
            isPinned = false,
            category = "Images",
            imageUri = mismatchedFile.absolutePath,
            isImage = true,
            mimeType = "image/*"
        )

        val copiedJpg = ClipboardImageHelper.copyImageToClipboardAsync(context, jpgSnippet)
        assertTrue("Copying JPEG saved with legacy extension must succeed", copiedJpg)

        val jpgClip = cm.primaryClip!!
        assertTrue("Clip description must report image/jpeg", jpgClip.description.hasMimeType("image/jpeg"))
        val jpgUri = jpgClip.getItemAt(0).uri!!
        assertEquals("content", jpgUri.scheme)
        assertTrue("FileProvider URI should use .jpg extension", jpgUri.toString().endsWith(".jpg"))

        mismatchedFile.delete()
        ClipboardImageHelper.resolveOwnFileProviderPath(context, jpgUri.toString())?.let {
            File(it).delete()
        }
        Unit
    }
}
