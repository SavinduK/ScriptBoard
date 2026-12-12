package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppDatabase
import com.example.data.WordSuggestionManager
import com.example.ui.keyboard.components.RgbCustomThemeDialog
import com.example.ui.keyboard.model.KeyboardColors
import com.example.ui.keyboard.model.KeyboardThemeType
import com.example.ui.keyboard.model.KeyboardThemes
import kotlinx.coroutines.launch

private enum class SettingsSubScreen {
    THEMES_AND_CUSTOMIZATION
}

@Composable
fun SettingsPageView(
    colors: KeyboardColors,
    currentThemeType: KeyboardThemeType,
    customColors: KeyboardColors,
    isSoundEnabled: Boolean,
    isHapticEnabled: Boolean,
    isLaptopBarEnabled: Boolean,
    isHoldForSymbolsEnabled: Boolean,
    isAutoSuggestEnabled: Boolean = true,
    isAutoCapitalizationEnabled: Boolean = true,
    keyFontSize: Float = 24f,
    altKeyFontSize: Float = 14f,
    tabletKeyboardScale: Float = 1.0f,
    isHideOnPhysicalKeyboardEnabled: Boolean = true,
    onBack: () -> Unit,
    onThemeSelected: (KeyboardThemeType) -> Unit,
    onKeyFontSizeChanged: (Float) -> Unit = {},
    onAltKeyFontSizeChanged: (Float) -> Unit = {},
    onTabletKeyboardScaleChanged: (Float) -> Unit = {},
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onToggleLaptopBar: (Boolean) -> Unit,
    onToggleHoldForSymbols: (Boolean) -> Unit,
    onToggleAutoSuggest: (Boolean) -> Unit = {},
    onToggleAutoCapitalization: (Boolean) -> Unit = {},
    onToggleHideOnPhysicalKeyboard: (Boolean) -> Unit = {},
    currentUserEmail: String? = null,
    onSaveSettingsToCloud: () -> Unit = {},
    onLoadSettingsFromCloud: () -> Unit = {},
    onSignInWithGoogle: () -> Unit = {},
    onCustomColorsChanged: (bg: Int, keyBg: Int, text: Int, accent: Int) -> Unit
) {
    val context = LocalContext.current
    var showRgbThemeDialog by remember { mutableStateOf(false) }
    var currentSubScreen by remember { mutableStateOf<SettingsSubScreen?>(null) }

    BackHandler(enabled = currentSubScreen != null) {
        currentSubScreen = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(colors.toolbarBackground)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (currentSubScreen != null) {
                        currentSubScreen = null
                    } else {
                        onBack()
                    }
                },
                modifier = Modifier.testTag("btn_back_from_settings")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (currentSubScreen != null) "Back to Settings" else "Back to Home",
                    tint = colors.letterKeyTextColor
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column {
                Text(
                    text = if (currentSubScreen == SettingsSubScreen.THEMES_AND_CUSTOMIZATION) "Themes and Customization" else "Keyboard Settings",
                    color = colors.letterKeyTextColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (currentSubScreen == SettingsSubScreen.THEMES_AND_CUSTOMIZATION) "Colors, RGB palette studio, font sizes & display" else "Preferences, feedback, language and display",
                    color = colors.letterKeySecondaryTextColor,
                    fontSize = 11.sp
                )
            }
        }

        // Sub-screen: Themes and Customization
        if (currentSubScreen == SettingsSubScreen.THEMES_AND_CUSTOMIZATION) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section: Keyboard Theme
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = colors.letterKeyBackground.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = colors.enterKeyBackground,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Keyboard Theme",
                                    color = colors.letterKeyTextColor,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = { showRgbThemeDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.enterKeyBackground,
                                    contentColor = colors.enterKeyTextColor
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("btn_page_custom_rgb_palette")
                            ) {
                                Icon(imageVector = Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("RGB Studio", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(KeyboardThemeType.values()) { theme ->
                                val isSelected = theme == currentThemeType
                                val themeColors = if (theme == KeyboardThemeType.CUSTOM) customColors else KeyboardThemes.getTheme(theme)

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onThemeSelected(theme)
                                            if (theme == KeyboardThemeType.CUSTOM && isSelected) {
                                                showRgbThemeDialog = true
                                            }
                                        }
                                        .testTag("theme_card_${theme.name}"),
                                    colors = CardDefaults.cardColors(containerColor = themeColors.background),
                                    border = if (isSelected) BorderStroke(2.5.dp, colors.enterKeyBackground) else BorderStroke(1.dp, themeColors.letterKeyBackground),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(bottom = 6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(themeColors.letterKeyBackground)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(themeColors.enterKeyBackground),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = themeColors.enterKeyTextColor,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = theme.displayName,
                                            color = themeColors.letterKeyTextColor,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Section: Key Character Font Size (label showing size removed from title)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = colors.letterKeyBackground.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.TextFields,
                                contentDescription = null,
                                tint = colors.enterKeyBackground,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Key Character Font Size",
                                    color = colors.letterKeyTextColor,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Customize character size on keyboard keys",
                                    color = colors.letterKeySecondaryTextColor,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Preset buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Small" to 20f,
                                "Normal" to 24f,
                                "Large" to 27f,
                                "X-Large" to 30f
                            ).forEach { (label, size) ->
                                val isSelected = keyFontSize.toInt() == size.toInt()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) colors.enterKeyBackground else colors.background)
                                        .clickable { onKeyFontSizeChanged(size) }
                                        .padding(vertical = 8.dp)
                                        .testTag("btn_font_size_${size.toInt()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) colors.enterKeyTextColor else colors.letterKeyTextColor,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Fine-tuning Slider
                        Slider(
                            value = keyFontSize,
                            onValueChange = { onKeyFontSizeChanged(it) },
                            valueRange = 18f..32f,
                            steps = 13,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("page_slider_key_font_size"),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.enterKeyBackground,
                                activeTrackColor = colors.enterKeyBackground,
                                inactiveTrackColor = colors.background
                            )
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Subsection: Alt Symbol Size (label showing size removed from title)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.TextFields,
                                contentDescription = null,
                                tint = colors.enterKeyBackground,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Alt Symbol Size",
                                    color = colors.letterKeyTextColor,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Size of corner alternate symbols (~, @, #, $, %)",
                                    color = colors.letterKeySecondaryTextColor,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Alt symbol preset buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Small" to 11f,
                                "Normal" to 14f,
                                "Large" to 17f,
                                "X-Large" to 20f
                            ).forEach { (label, size) ->
                                val isSelected = altKeyFontSize.toInt() == size.toInt()
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) colors.enterKeyBackground else colors.background)
                                        .clickable { onAltKeyFontSizeChanged(size) }
                                        .padding(vertical = 8.dp)
                                        .testTag("btn_alt_font_size_${size.toInt()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) colors.enterKeyTextColor else colors.letterKeyTextColor,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Slider(
                            value = altKeyFontSize,
                            onValueChange = { onAltKeyFontSizeChanged(it) },
                            valueRange = 9f..22f,
                            steps = 12,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("page_slider_alt_font_size"),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.enterKeyBackground,
                                activeTrackColor = colors.enterKeyBackground,
                                inactiveTrackColor = colors.background
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Live Keycap Preview Box showing alt symbol at top-right and main text at bottom-left
                        Text(
                            text = "LIVE KEYCAP PREVIEW (ALT TOP-RIGHT, MAIN BOTTOM-LEFT)",
                            color = colors.letterKeySecondaryTextColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.background)
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("1" to "~", "2" to "@", "3" to "#", "4" to "$", "5" to "%").forEach { (primary, alt) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.letterKeyBackground),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = alt,
                                        color = colors.letterKeyTextColor,
                                        fontSize = altKeyFontSize.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(end = 4.dp, top = 2.dp)
                                    )
                                    Text(
                                        text = primary,
                                        color = colors.letterKeyTextColor,
                                        fontSize = keyFontSize.sp,
                                        fontWeight = FontWeight.Normal,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 5.dp, bottom = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Section: Tablet & Large Screen Keyboard Size
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = colors.letterKeyBackground.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Devices,
                                contentDescription = null,
                                tint = colors.enterKeyBackground,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Tablet & Large Screen Keyboard Size",
                                    color = colors.letterKeyTextColor,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Resize key height and layout scale on tablets",
                                    color = colors.letterKeySecondaryTextColor,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Preset buttons (clean without percentage / sp labels)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Compact" to 0.85f,
                                "Standard" to 1.0f,
                                "Comfort" to 1.15f,
                                "Expanded" to 1.30f
                            ).forEach { (label, scale) ->
                                val isSelected = kotlin.math.abs(tabletKeyboardScale - scale) < 0.05f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) colors.enterKeyBackground else colors.background)
                                        .clickable { onTabletKeyboardScaleChanged(scale) }
                                        .padding(vertical = 8.dp)
                                        .testTag("btn_tablet_scale_${(scale * 100).toInt()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) colors.enterKeyTextColor else colors.letterKeyTextColor,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Slider(
                            value = tabletKeyboardScale,
                            onValueChange = { onTabletKeyboardScaleChanged(it) },
                            valueRange = 0.75f..1.40f,
                            steps = 12,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_tablet_keyboard_scale"),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.enterKeyBackground,
                                activeTrackColor = colors.enterKeyBackground,
                                inactiveTrackColor = colors.background
                            )
                        )

                        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
                        val isTablet = configuration.screenWidthDp >= 600 || configuration.smallestScreenWidthDp >= 600
                        val splitMax = if (isTablet) 250f else 150f
                        val keyboardPrefs = remember { com.example.ui.keyboard.util.KeyboardPreferences.getInstance(context) }
                        val tabletHalfSizeEnabled by keyboardPrefs.tabletHalfSizeEnabled.collectAsState()
                        val tabletHalfSide by keyboardPrefs.tabletHalfSide.collectAsState()
                        val splitKeyboardSizePercent by keyboardPrefs.splitKeyboardSizePercent.collectAsState()
                        val halfKeyboardSizePercent by keyboardPrefs.halfKeyboardSizePercent.collectAsState()

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Split & Half Keyboard Ergonomics",
                            color = colors.enterKeyBackground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Split Size percentage slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Split Middle Space Size",
                                color = colors.letterKeyTextColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${splitKeyboardSizePercent.coerceIn(50f, splitMax).toInt()}%",
                                color = colors.enterKeyBackground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = splitKeyboardSizePercent.coerceIn(50f, splitMax),
                            onValueChange = { keyboardPrefs.setSplitKeyboardSizePercent(it) },
                            valueRange = 50f..splitMax,
                            steps = if (isTablet) 19 else 9,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_split_keyboard_size"),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.enterKeyBackground,
                                activeTrackColor = colors.enterKeyBackground,
                                inactiveTrackColor = colors.background
                            )
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Half-Size percentage indicator / slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Half Keyboard Keys Width",
                                color = colors.letterKeyTextColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isTablet) "33% (Fixed)" else "${halfKeyboardSizePercent.coerceIn(33f, 85f).toInt()}%",
                                color = colors.enterKeyBackground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!isTablet) {
                            Slider(
                                value = halfKeyboardSizePercent.coerceIn(33f, 85f),
                                onValueChange = { keyboardPrefs.setHalfKeyboardSizePercent(it) },
                                valueRange = 33f..85f,
                                steps = 12,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("slider_half_keyboard_size"),
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.enterKeyBackground,
                                    activeTrackColor = colors.enterKeyBackground,
                                    inactiveTrackColor = colors.background
                                )
                            )
                        }

                        if (tabletHalfSizeEnabled) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Dock Side:",
                                    color = colors.letterKeyTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (tabletHalfSide == "left") colors.enterKeyBackground else colors.background)
                                        .clickable { keyboardPrefs.setTabletHalfSide("left") }
                                        .padding(vertical = 6.dp)
                                        .testTag("btn_dock_side_left"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Left Side",
                                        color = if (tabletHalfSide == "left") colors.enterKeyTextColor else colors.letterKeyTextColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (tabletHalfSide == "right") colors.enterKeyBackground else colors.background)
                                        .clickable { keyboardPrefs.setTabletHalfSide("right") }
                                        .padding(vertical = 6.dp)
                                        .testTag("btn_dock_side_right"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Right Side",
                                        color = if (tabletHalfSide == "right") colors.enterKeyTextColor else colors.letterKeyTextColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Main Settings View
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Themes and Customization - Separate card that directs to sub-screen
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { currentSubScreen = SettingsSubScreen.THEMES_AND_CUSTOMIZATION }
                        .testTag("card_themes_and_customization_page"),
                    colors = CardDefaults.cardColors(containerColor = colors.letterKeyBackground.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.enterKeyBackground.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = colors.enterKeyBackground,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "Themes and Customization",
                                    color = colors.letterKeyTextColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Select keyboard theme, RGB studio, font sizes & display",
                                    color = colors.letterKeySecondaryTextColor,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open Themes and Customization",
                            tint = colors.enterKeyBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Section 2: Feedback & Actions (other settings sections keep unchanged)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = colors.letterKeyBackground.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Feedback & Actions",
                            color = colors.letterKeyTextColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )

                        // Hold Key for Symbols
                        SettingsPageToggle(
                            icon = Icons.Default.TextFields,
                            title = "Hold Key for Symbols",
                            subtitle = "Long press keys for numbers, symbols & toggleable alternates",
                            checked = isHoldForSymbolsEnabled,
                            onCheckedChange = onToggleHoldForSymbols,
                            colors = colors,
                            testTag = "page_switch_hold_symbols"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Auto-suggest Words
                        SettingsPageToggle(
                            icon = Icons.Default.AutoFixHigh,
                            title = "Auto-suggest Words",
                            subtitle = "Show 3 suggested word completions above the keyboard",
                            checked = isAutoSuggestEnabled,
                            onCheckedChange = onToggleAutoSuggest,
                            colors = colors,
                            testTag = "page_switch_auto_suggest"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val settingsKeyboardPrefs = remember { com.example.ui.keyboard.util.KeyboardPreferences.getInstance(context) }
                        val dynamicTouchZonesEnabled by settingsKeyboardPrefs.dynamicTouchZonesEnabled.collectAsState()
                        SettingsPageToggle(
                            icon = Icons.Default.Tune,
                            title = "Dynamic Touch Zones",
                            subtitle = "Combines language prediction with tap position so likely next keys get larger invisible hit areas",
                            checked = dynamicTouchZonesEnabled,
                            onCheckedChange = { settingsKeyboardPrefs.setDynamicTouchZonesEnabled(it) },
                            colors = colors,
                            testTag = "page_switch_dynamic_touch_zones"
                        )


                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsPageToggle(
                            icon = Icons.Default.VolumeUp,
                            title = "Keypress Sound",
                            subtitle = "Audio feedback when typing keys",
                            checked = isSoundEnabled,
                            onCheckedChange = onToggleSound,
                            colors = colors,
                            testTag = "page_switch_sound"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsPageToggle(
                            icon = Icons.Default.Vibration,
                            title = "Haptic Vibration",
                            subtitle = "Vibration response on key tap",
                            checked = isHapticEnabled,
                            onCheckedChange = onToggleHaptic,
                            colors = colors,
                            testTag = "page_switch_haptic"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsPageToggle(
                            icon = Icons.Default.Laptop,
                            title = "Laptop Keys Bar",
                            subtitle = "Quick Esc, Tab, Ctrl, Alt, and Arrows bar",
                            checked = isLaptopBarEnabled,
                            onCheckedChange = onToggleLaptopBar,
                            colors = colors,
                            testTag = "page_switch_laptop_bar"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsPageToggle(
                            icon = Icons.Default.Keyboard,
                            title = "Hide on Physical Keyboard",
                            subtitle = "Suppress on-screen keys when USB or Bluetooth keyboard is connected",
                            checked = isHideOnPhysicalKeyboardEnabled,
                            onCheckedChange = onToggleHideOnPhysicalKeyboard,
                            colors = colors,
                            testTag = "page_switch_hide_physical_keyboard"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        val allowSplitMode by settingsKeyboardPrefs.allowSplitMode.collectAsState()
                        val allowHalfMode by settingsKeyboardPrefs.allowHalfMode.collectAsState()

                        SettingsPageToggle(
                            icon = Icons.Default.Devices,
                            title = "Split Keyboard Option",
                            subtitle = "Include Split layout when switching via the toolbar icon",
                            checked = allowSplitMode,
                            onCheckedChange = { settingsKeyboardPrefs.setAllowSplitMode(it) },
                            colors = colors,
                            testTag = "page_switch_allow_split_mode"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        SettingsPageToggle(
                            icon = Icons.Default.Keyboard,
                            title = "Half Keyboard Option",
                            subtitle = "Include Half-size layout when switching via the toolbar icon",
                            checked = allowHalfMode,
                            onCheckedChange = { settingsKeyboardPrefs.setAllowHalfMode(it) },
                            colors = colors,
                            testTag = "page_switch_allow_half_mode"
                        )
                    }
                }

                // Section 3: Language Section (Separate section: Auto-capitalization & Clear Learned Words)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = colors.letterKeyBackground.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Language",
                            color = colors.letterKeyTextColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )

                        // Auto-capitalization toggle
                        SettingsPageToggle(
                            icon = Icons.Default.KeyboardCapslock,
                            title = "Auto-capitalization",
                            subtitle = "Automatically capitalize the first word of each sentence",
                            checked = isAutoCapitalizationEnabled,
                            onCheckedChange = onToggleAutoCapitalization,
                            colors = colors,
                            testTag = "page_switch_auto_capitalization"
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Spacer(modifier = Modifier.height(14.dp))

                        // View & Clear Learned Data per Language
                        val coroutineScope = rememberCoroutineScope()
                        var enCount by remember { mutableStateOf(0) }
                        var siCount by remember { mutableStateOf(0) }

                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            val db = AppDatabase.getDatabase(context)
                            val mgr = WordSuggestionManager(
                                wordFrequencyDao = db.wordFrequencyDao(),
                                bigramFrequencyDao = db.bigramFrequencyDao(),
                                correctionPairDao = db.correctionPairDao(),
                                translitChoiceDao = db.translitChoiceDao(),
                                dictionaryRepo = com.example.data.DictionaryRepository.getInstance(context)
                            )
                            enCount = mgr.getLearnedWordsCount("en")
                            siCount = mgr.getLearnedWordsCount("si")
                        }

                        Text(
                            text = "Learned Words (Per Language)",
                            color = colors.enterKeyBackground,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // English Learned Words Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = colors.functionKeyBackground),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "English Learned Words",
                                        color = colors.letterKeyTextColor,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$enCount learned words and typos",
                                        color = colors.letterKeySecondaryTextColor,
                                        fontSize = 11.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.letterKeyBackground)
                                        .clickable {
                                            coroutineScope.launch {
                                                val db = AppDatabase.getDatabase(context)
                                                val mgr = WordSuggestionManager(
                                                    wordFrequencyDao = db.wordFrequencyDao(),
                                                    bigramFrequencyDao = db.bigramFrequencyDao(),
                                                    correctionPairDao = db.correctionPairDao(),
                                                    translitChoiceDao = db.translitChoiceDao(),
                                                    dictionaryRepo = com.example.data.DictionaryRepository.getInstance(context)
                                                )
                                                mgr.clearLearnedData("en")
                                                enCount = 0
                                                android.widget.Toast.makeText(context, "English learned words cleared", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("btn_clear_english_words"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "Clear", color = colors.enterKeyBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Sinhala Learned Words Card
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = colors.functionKeyBackground),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sinhala Learned Words",
                                        color = colors.letterKeyTextColor,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$siCount words & transliterations",
                                        color = colors.letterKeySecondaryTextColor,
                                        fontSize = 11.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.letterKeyBackground)
                                        .clickable {
                                            coroutineScope.launch {
                                                val db = AppDatabase.getDatabase(context)
                                                val mgr = WordSuggestionManager(
                                                    wordFrequencyDao = db.wordFrequencyDao(),
                                                    bigramFrequencyDao = db.bigramFrequencyDao(),
                                                    correctionPairDao = db.correctionPairDao(),
                                                    translitChoiceDao = db.translitChoiceDao(),
                                                    dictionaryRepo = com.example.data.DictionaryRepository.getInstance(context)
                                                )
                                                mgr.clearLearnedData("si")
                                                siCount = 0
                                                android.widget.Toast.makeText(context, "Sinhala learned words cleared", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("btn_clear_sinhala_words"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "Clear", color = colors.enterKeyBackground, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Section 4: Cloud Settings Backup (Firebase)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_cloud_settings_backup"),
                    colors = CardDefaults.cardColors(containerColor = colors.functionKeyBackground),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = colors.enterKeyBackground,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Cloud Settings Backup",
                                    color = colors.letterKeyTextColor,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (currentUserEmail != null) "Connected: $currentUserEmail" else "Sign in with Google to save & restore settings",
                                    color = colors.letterKeySecondaryTextColor,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        if (currentUserEmail != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onSaveSettingsToCloud,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("btn_save_settings_cloud"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.enterKeyBackground,
                                        contentColor = colors.enterKeyTextColor
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDone,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Save",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }

                                Button(
                                    onClick = onLoadSettingsFromCloud,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("btn_load_settings_cloud"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.letterKeyBackground,
                                        contentColor = colors.letterKeyTextColor
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Load",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = onSignInWithGoogle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_settings_sign_in_google"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.enterKeyBackground,
                                    contentColor = colors.enterKeyTextColor
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Sign in with Google",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }

                // Section 5: Android OS Keyboard Settings
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            try {
                                val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            } catch (_: Exception) {}
                        }
                        .testTag("btn_page_open_android_settings"),
                    colors = CardDefaults.cardColors(containerColor = colors.functionKeyBackground),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Android System Keyboard Settings",
                                color = colors.letterKeyTextColor,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Manage system default inputs & languages",
                                color = colors.letterKeySecondaryTextColor,
                                fontSize = 11.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.OpenInNew,
                            contentDescription = "Open System Settings",
                            tint = colors.enterKeyBackground,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    if (showRgbThemeDialog) {
        RgbCustomThemeDialog(
            initialColors = if (currentThemeType == KeyboardThemeType.CUSTOM) customColors else colors,
            onDismiss = { showRgbThemeDialog = false },
            onApply = { bg, keyBg, text, accent ->
                onCustomColorsChanged(bg, keyBg, text, accent)
                onThemeSelected(KeyboardThemeType.CUSTOM)
                showRgbThemeDialog = false
            }
        )
    }
}

@Composable
private fun SettingsPageToggle(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    colors: KeyboardColors,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) colors.enterKeyBackground else colors.letterKeySecondaryTextColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = colors.letterKeyTextColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = colors.letterKeySecondaryTextColor,
                    fontSize = 11.sp
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.enterKeyTextColor,
                checkedTrackColor = colors.enterKeyBackground,
                uncheckedThumbColor = colors.letterKeySecondaryTextColor,
                uncheckedTrackColor = colors.background
            )
        )
    }
}
