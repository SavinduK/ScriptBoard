package com.example.ui.keyboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ContentPasteGo
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Laptop
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.keyboard.model.KeyboardColors

@Composable
fun KeyboardToolbar(
    colors: KeyboardColors,
    isLaptopBarVisible: Boolean,
    isExtendedPcActive: Boolean,
    isEmojiActive: Boolean = false,
    isVoiceTypeActive: Boolean = false,
    currentLanguage: String = "en",
    isTablet: Boolean = false,
    tabletSplitActive: Boolean = false,
    tabletHalfSizeActive: Boolean = false,
    allowSplitMode: Boolean = true,
    allowHalfMode: Boolean = true,
    onCycleTabletLayout: () -> Unit = {},
    onToggleLaptopBar: () -> Unit,
    onToggleExtendedPcKeys: () -> Unit,
    onPasteCopiedContent: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenEmoji: () -> Unit = {},
    onTriggerVoiceType: () -> Unit = {},
    onOpenSettings: () -> Unit,
    barHeightDp: Dp? = null
) {
    val barHeight = barHeightDp ?: if (isTablet) 50.dp else 44.dp
    val btnSize = if (barHeight < 42.dp) 34.dp else if (isTablet) 44.dp else 38.dp
    val iconSize = if (barHeight < 42.dp) 19.dp else if (isTablet) 23.dp else 20.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight)
            .background(colors.toolbarBackground)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Layout cycle button: cycles through Standard and enabled Split / Half-Size options
        if (allowSplitMode || allowHalfMode) {
            val (tabletIcon, tabletDesc) = when {
                tabletHalfSizeActive -> Pair(Icons.Default.PhoneAndroid, "Layout Mode: Half-Size (Tap for Standard)")
                tabletSplitActive -> Pair(
                    Icons.Default.CallSplit,
                    if (allowHalfMode) "Layout Mode: Split (Tap for Half-Size)" else "Layout Mode: Split (Tap for Standard)"
                )
                else -> Pair(
                    Icons.Default.VerticalSplit,
                    if (allowSplitMode) "Layout Mode: Standard (Tap for Split)" else "Layout Mode: Standard (Tap for Half-Size)"
                )
            }
            val isCustomTabletActive = tabletSplitActive || tabletHalfSizeActive

            Box(
                modifier = Modifier
                    .size(btnSize)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isCustomTabletActive) colors.laptopKeyActiveBackground else Color.Transparent)
                    .clickable(onClick = onCycleTabletLayout)
                    .testTag("btn_tablet_layout_cycle"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tabletIcon,
                    contentDescription = tabletDesc,
                    tint = if (isCustomTabletActive) colors.laptopKeyActiveTextColor else colors.toolbarIconTint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        // 1. Laptop top shortcut bar switch button (when toggled off, do not show its icon)
        if (isLaptopBarVisible) {
            Box(
                modifier = Modifier
                    .size(btnSize)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.laptopKeyActiveBackground)
                    .clickable(onClick = onToggleLaptopBar)
                    .testTag("btn_trigger_laptop_keys"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Keyboard,
                    contentDescription = "Toggle Laptop Keys Bar",
                    tint = colors.laptopKeyActiveTextColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }

        // 2. Complete Laptop Keyboard button (left of copy button)
        Box(
            modifier = Modifier
                .size(btnSize)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isExtendedPcActive) colors.laptopKeyActiveBackground else Color.Transparent)
                .clickable(onClick = onToggleExtendedPcKeys)
                .testTag("btn_extended_pc_drawer"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Laptop,
                contentDescription = "Complete Laptop Keyboard Layout",
                tint = if (isExtendedPcActive) colors.laptopKeyActiveTextColor else colors.toolbarIconTint,
                modifier = Modifier.size(iconSize)
            )
        }

        // 3. Paste currently copied content button (Request #6)
        IconButton(
            onClick = onPasteCopiedContent,
            modifier = Modifier
                .size(btnSize)
                .testTag("btn_toolbar_paste")
        ) {
            Icon(
                imageVector = Icons.Default.ContentPasteGo,
                contentDescription = "Paste Currently Copied Content",
                tint = colors.enterKeyBackground,
                modifier = Modifier.size(iconSize)
            )
        }

        // 4. Clipboard manager button
        IconButton(
            onClick = onOpenClipboard,
            modifier = Modifier
                .size(btnSize)
                .testTag("btn_toolbar_clipboard")
        ) {
            Icon(
                imageVector = Icons.Default.ContentPaste,
                contentDescription = "Clipboard Manager",
                tint = colors.toolbarIconTint,
                modifier = Modifier.size(iconSize)
            )
        }

        // 5. Voice typing button (microphone icon)
        Box(
            modifier = Modifier
                .size(btnSize)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isVoiceTypeActive) colors.laptopKeyActiveBackground else Color.Transparent)
                .clickable(onClick = onTriggerVoiceType)
                .testTag("btn_toolbar_voice_type"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Voice Typing",
                tint = if (isVoiceTypeActive) colors.enterKeyBackground else colors.toolbarIconTint,
                modifier = Modifier.size(iconSize)
            )
        }

        // 7. Settings button
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(btnSize)
                .testTag("btn_toolbar_settings")
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Settings",
                tint = colors.toolbarIconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
