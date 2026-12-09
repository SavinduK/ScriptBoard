package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.keyboard.util.KeyboardPreferences
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TabletLayoutPreferencesTest {

    @Test
    fun `split keyboard size percent supports up to 250 percent`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = KeyboardPreferences.getInstance(context)

        prefs.setSplitKeyboardSizePercent(250f)
        assertEquals(250f, prefs.splitKeyboardSizePercent.value, 0.001f)

        prefs.setSplitKeyboardSizePercent(300f)
        assertEquals(250f, prefs.splitKeyboardSizePercent.value, 0.001f)

        prefs.setSplitKeyboardSizePercent(20f)
        assertEquals(40f, prefs.splitKeyboardSizePercent.value, 0.001f)
    }

    @Test
    fun `half keyboard size percent supports 33 percent floor`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = KeyboardPreferences.getInstance(context)

        prefs.setHalfKeyboardSizePercent(33f)
        assertEquals(33f, prefs.halfKeyboardSizePercent.value, 0.001f)

        prefs.setHalfKeyboardSizePercent(10f)
        assertEquals(33f, prefs.halfKeyboardSizePercent.value, 0.001f)

        prefs.setHalfKeyboardSizePercent(95f)
        assertEquals(90f, prefs.halfKeyboardSizePercent.value, 0.001f)
    }

    @Test
    fun `importSettingsMap preserves 250 split and 33 half bounds`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = KeyboardPreferences.getInstance(context)

        prefs.importSettingsMap(
            mapOf(
                "splitKeyboardSizePercent" to 250.0,
                "halfKeyboardSizePercent" to 33.0
            )
        )

        assertEquals(250f, prefs.splitKeyboardSizePercent.value, 0.001f)
        assertEquals(33f, prefs.halfKeyboardSizePercent.value, 0.001f)
    }
}
