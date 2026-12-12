package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.keyboard.util.KeyboardPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    fun `allowSplitMode and allowHalfMode toggles do not immediately activate layouts`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = KeyboardPreferences.getInstance(context)
        prefs.setTabletSplitEnabled(false)
        prefs.setTabletHalfSizeEnabled(false)
        prefs.setAllowSplitMode(false)
        prefs.setAllowHalfMode(false)

        prefs.setAllowSplitMode(true)
        assertTrue(prefs.allowSplitMode.value)
        assertFalse(prefs.tabletSplitEnabled.value)
        assertFalse(prefs.tabletHalfSizeEnabled.value)

        prefs.setAllowHalfMode(true)
        assertTrue(prefs.allowHalfMode.value)
        assertFalse(prefs.tabletSplitEnabled.value)
        assertFalse(prefs.tabletHalfSizeEnabled.value)
    }

    @Test
    fun `cycleTabletLayoutStage only visits enabled split and half modes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = KeyboardPreferences.getInstance(context)
        prefs.setTabletSplitEnabled(false)
        prefs.setTabletHalfSizeEnabled(false)

        // Both enabled: standard -> split -> half -> standard
        prefs.setAllowSplitMode(true)
        prefs.setAllowHalfMode(true)
        assertEquals("split", prefs.cycleTabletLayoutStage())
        assertTrue(prefs.tabletSplitEnabled.value)
        assertEquals("half", prefs.cycleTabletLayoutStage())
        assertTrue(prefs.tabletHalfSizeEnabled.value)
        assertEquals("standard", prefs.cycleTabletLayoutStage())
        assertFalse(prefs.tabletSplitEnabled.value)
        assertFalse(prefs.tabletHalfSizeEnabled.value)

        // Only split enabled: standard -> split -> standard
        prefs.setAllowSplitMode(true)
        prefs.setAllowHalfMode(false)
        assertEquals("split", prefs.cycleTabletLayoutStage())
        assertEquals("standard", prefs.cycleTabletLayoutStage())

        // Only half enabled: standard -> half -> standard
        prefs.setAllowSplitMode(false)
        prefs.setAllowHalfMode(true)
        assertEquals("half", prefs.cycleTabletLayoutStage())
        assertEquals("standard", prefs.cycleTabletLayoutStage())

        // Both disabled: stays standard
        prefs.setAllowSplitMode(false)
        prefs.setAllowHalfMode(false)
        assertEquals("standard", prefs.cycleTabletLayoutStage())
        assertFalse(prefs.tabletSplitEnabled.value)
        assertFalse(prefs.tabletHalfSizeEnabled.value)

        // Disabling active mode resets back to standard
        prefs.setAllowSplitMode(true)
        prefs.setTabletSplitEnabled(true)
        prefs.setAllowSplitMode(false)
        assertFalse(prefs.tabletSplitEnabled.value)

        prefs.setAllowHalfMode(true)
        prefs.setTabletHalfSizeEnabled(true)
        prefs.setAllowHalfMode(false)
        assertFalse(prefs.tabletHalfSizeEnabled.value)
    }

    @Test
    fun `importSettingsMap preserves 250 split 33 half and allow mode flags`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = KeyboardPreferences.getInstance(context)

        prefs.importSettingsMap(
            mapOf(
                "splitKeyboardSizePercent" to 250.0,
                "halfKeyboardSizePercent" to 33.0,
                "allowSplitMode" to false,
                "allowHalfMode" to true
            )
        )

        assertEquals(250f, prefs.splitKeyboardSizePercent.value, 0.001f)
        assertEquals(33f, prefs.halfKeyboardSizePercent.value, 0.001f)
        assertFalse(prefs.allowSplitMode.value)
        assertTrue(prefs.allowHalfMode.value)

        val exported = prefs.exportSettingsMap()
        assertEquals(false, exported["allowSplitMode"])
        assertEquals(true, exported["allowHalfMode"])
    }
}
