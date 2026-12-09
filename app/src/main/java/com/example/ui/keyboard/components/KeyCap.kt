package com.example.ui.keyboard.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.ui.keyboard.model.KeyAction
import com.example.ui.keyboard.model.KeyItem
import com.example.ui.keyboard.model.KeyboardColors
import com.example.ui.keyboard.model.ToggleableKeys
import com.example.ui.keyboard.util.DynamicTouchZoneEngine
import com.example.ui.keyboard.util.LocalDynamicTouchZoneTracker
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

object NumberKeyAlternates {
    val map: Map<String, List<String>> = mapOf(
        "1" to listOf("~", "¹", "½", "⅓", "¼", "₁"),
        "2" to listOf("@", "²", "⅔", "₂"),
        "3" to listOf("#", "³", "¾", "⅜", "₃"),
        "4" to listOf("$", "⁴", "₹", "€", "£", "¥", "¢", "₄"),
        "5" to listOf("%", "⁵", "‰", "₅"),
        "6" to listOf("^", "⁶", "₆"),
        "7" to listOf("&", "⁷", "₇"),
        "8" to listOf("*", "⁸", "°", "₈"),
        "9" to listOf("(", "⁹", "[", "{", "₉"),
        "0" to listOf(")", "⁰", "]", "}", "ø", "₀")
    )
}

object KeyAlternatesProvider {
    val map: Map<String, List<String>> = mapOf(
        // Number keys (1 -> ~, etc.)
        "1" to listOf("~", "¹", "½", "⅓", "¼", "₁"),
        "2" to listOf("@", "²", "⅔", "₂"),
        "3" to listOf("#", "³", "¾", "⅜", "₃"),
        "4" to listOf("$", "⁴", "₹", "€", "£", "¥", "¢", "₄"),
        "5" to listOf("%", "⁵", "‰", "₅"),
        "6" to listOf("^", "⁶", "₆"),
        "7" to listOf("&", "⁷", "₇"),
        "8" to listOf("*", "⁸", "°", "₈"),
        "9" to listOf("(", "⁹", "[", "{", "₉"),
        "0" to listOf(")", "⁰", "]", "}", "ø", "₀"),

        // Symbol keys (@ -> $, ( -> <, ) -> >, etc.)
        "@" to listOf("$", "€", "£", "¥", "¢"),
        "#" to listOf("€", "№"),
        "£" to listOf("¥", "€", "$"),
        "_" to listOf("¢", "–", "—"),
        "&" to listOf("©", "§"),
        "-" to listOf("®", "—", "–", "_"),
        "+" to listOf("™", "±", "†"),
        "(" to listOf("<", "[", "{", "«"),
        ")" to listOf(">", "]", "}", "»"),
        "/" to listOf("÷", "\\", "⁄"),
        "*" to listOf("×", "•", "°", "★"),
        "\"" to listOf("«", "“", "”", "„"),
        "'" to listOf("»", "‘", "’", "`"),
        ":" to listOf("…", "‥"),
        ";" to listOf("§", "‡"),
        "!" to listOf("¡", "‼"),
        "?" to listOf("¿", "‽"),

        // Symbols 2 (reverse toggleables: ~ -> 1, $ -> @, < -> (, etc.)
        "~" to listOf("1", "≈", "≃"),
        "$" to listOf("@", "€", "£", "¥", "₹", "¢"),
        "<" to listOf("(", "≤", "«", "‹"),
        ">" to listOf(")", "≥", "»", "›"),
        "×" to listOf("*", "•"),
        "÷" to listOf("/", "\\"),
        "«" to listOf("\"", "“"),
        "»" to listOf("'", "‘"),
        "…" to listOf(":", "‥"),
        "§" to listOf(";", "‡"),
        "¡" to listOf("!", "‼"),
        "¿" to listOf("?", "‽"),
        "€" to listOf("#", "$", "£"),
        "¥" to listOf("£", "$", "€"),
        "¢" to listOf("_", "$"),
        "©" to listOf("&"),
        "®" to listOf("-"),
        "™" to listOf("+")
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RowScope.KeyCap(
    key: KeyItem,
    colors: KeyboardColors,
    heightDp: Int = 54,
    exactHeightDp: Dp? = null,
    characterFontSize: Float = 24f,
    altCharacterFontSize: Float = 14f,
    horizontalPaddingDp: Float = 3.5f,
    verticalPaddingDp: Float = 4.0f,
    cornerRadiusDp: Int = 10,
    holdForSymbols: Boolean = true,
    onKeyClick: (KeyItem) -> Unit,
    onKeyLongClick: ((KeyItem) -> Unit)? = null
) {
    val targetBgColor = when {
        key.isAccent -> colors.enterKeyBackground
        key.isActiveModifier -> colors.laptopKeyActiveBackground
        key.isFunctional -> colors.functionKeyBackground
        else -> colors.letterKeyBackground
    }

    val animatedBg by animateColorAsState(
        targetValue = targetBgColor,
        animationSpec = tween(durationMillis = 120),
        label = "key_bg_color"
    )

    val textColor = when {
        key.isAccent -> colors.enterKeyTextColor
        key.isActiveModifier -> colors.laptopKeyActiveTextColor
        key.isFunctional -> colors.functionKeyTextColor
        else -> colors.letterKeyTextColor
    }

    val coroutineScope = rememberCoroutineScope()
    val isSmallFont = key.primaryText.length > 2 || key.primaryText == "English" || key.primaryText == "සිංහල"
    val isMono = key.primaryText in listOf("ESC", "CTRL", "ALT", "HOME", "END", "PGUP", "PGDN", "↹")
    val isDeleteKey = key.action is KeyAction.Backspace || key.action is KeyAction.DeleteForward

    var showAlternatesPopup by remember { mutableStateOf(false) }

    val touchZoneTracker = LocalDynamicTouchZoneTracker.current
    val latestKey by rememberUpdatedState(key)
    val latestOnKeyClick by rememberUpdatedState(onKeyClick)
    val latestOnKeyLongClick by rememberUpdatedState(onKeyLongClick)
    val latestTracker by rememberUpdatedState(touchZoneTracker)

    val coordsHolder = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val lastBoundsHolder = remember { arrayOfNulls<Rect>(1) }
    val lastTapRootHolder = remember { arrayOfNulls<Offset>(1) }

    SideEffect {
        val rect = lastBoundsHolder[0]
        if (rect != null && touchZoneTracker != null && DynamicTouchZoneEngine.isEligibleDynamicKey(key)) {
            touchZoneTracker.updateKeyLayout(key, rect)
        }
    }

    DisposableEffect(key.testTag, touchZoneTracker) {
        onDispose {
            touchZoneTracker?.removeKeyLayout(key.testTag)
        }
    }

    val hasLongClickAction = holdForSymbols || onKeyLongClick != null
    val clickModifier = if (isDeleteKey) {
        Modifier.pointerInput(key) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                onKeyClick(key)

                val repeatJob = coroutineScope.launch {
                    delay(350)
                    while (isActive) {
                        onKeyClick(key)
                        delay(50)
                    }
                }

                waitForUpOrCancellation()
                repeatJob.cancel()
            }
        }
    } else {
        Modifier
            .pointerInput(key.testTag) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull()
                        val coords = coordsHolder[0]
                        if (change != null && coords != null && coords.isAttached) {
                            if (change.pressed || change.changedToUpIgnoreConsumed()) {
                                lastTapRootHolder[0] = coords.localToRoot(change.position)
                            }
                        }
                    }
                }
            }
            .combinedClickable(
                onClick = {
                    val currentKey = latestKey
                    val tracker = latestTracker
                    val tapRoot = lastTapRootHolder[0]
                    val resolvedKey = if (tracker != null && tapRoot != null && DynamicTouchZoneEngine.isEligibleDynamicKey(currentKey)) {
                        tracker.resolveKeyAt(tapRoot.x, tapRoot.y, fallbackKey = currentKey)
                    } else {
                        currentKey
                    }
                    latestOnKeyClick(resolvedKey)
                },
                onLongClick = if (hasLongClickAction) {
                    {
                        val currentKey = latestKey
                        var handledBySymbols = false
                        if (holdForSymbols) {
                            val alternates = KeyAlternatesProvider.map[currentKey.primaryText] ?: NumberKeyAlternates.map[currentKey.primaryText]
                            val toggleable = alternates?.firstOrNull() ?: ToggleableKeys.getToggleable(currentKey.primaryText) ?: currentKey.secondaryText
                            if (toggleable != null) {
                                // For long hold of number keys and symbols: replace with their corresponding toggleable key (1/~, @/$, (/<)
                                latestOnKeyClick(currentKey.copy(action = KeyAction.InsertText(toggleable)))
                                if (alternates != null && alternates.size > 1) {
                                    showAlternatesPopup = true
                                    coroutineScope.launch {
                                        delay(2500)
                                        showAlternatesPopup = false
                                    }
                                }
                                handledBySymbols = true
                            }
                        }
                        if (!handledBySymbols) {
                            latestOnKeyLongClick?.invoke(currentKey)
                        }
                    }
                } else null
            )
    }

    Box(
        modifier = Modifier
            .weight(key.weight)
            .height(exactHeightDp ?: heightDp.dp)
            .padding(horizontal = horizontalPaddingDp.dp, vertical = verticalPaddingDp.dp)
            .onGloballyPositioned { coords ->
                coordsHolder[0] = coords
                if (coords.isAttached) {
                    val rect = coords.boundsInRoot()
                    lastBoundsHolder[0] = rect
                    if (touchZoneTracker != null && DynamicTouchZoneEngine.isEligibleDynamicKey(latestKey)) {
                        touchZoneTracker.updateKeyLayout(latestKey, rect)
                    }
                }
            }
            .shadow(1.5.dp, RoundedCornerShape(cornerRadiusDp.dp), ambientColor = Color.Black.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(cornerRadiusDp.dp))
            .background(animatedBg)
            .then(clickModifier)
            .testTag(key.testTag),
        contentAlignment = Alignment.Center
    ) {
        // Optional secondary superscript symbol/digit (alt symbol: top right)
        if (key.secondaryText != null) {
            Text(
                text = key.secondaryText,
                color = textColor,
                fontSize = altCharacterFontSize.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 4.dp, top = 2.dp)
            )
        }

        if (key.icon != null) {
            val iconSize = (heightDp * 0.42f).dp.coerceIn(14.dp, 34.dp)
            Icon(
                imageVector = key.icon,
                contentDescription = key.primaryText,
                tint = textColor,
                modifier = Modifier.size(iconSize)
            )
        } else {
            // Primary text: placed at bottom-left when secondary alt symbol is present to maximize distance and eliminate overlap
            val isFunctionKey = key.action is KeyAction.FunctionKey || key.primaryText.matches(Regex("F\\d+"))
            val isSinhalaChar = key.primaryText.any { it in '\u0D80'..'\u0DFF' }
            val hasAlt = key.secondaryText != null

            Text(
                text = key.primaryText,
                color = textColor,
                fontSize = when {
                    isFunctionKey -> (characterFontSize * 0.5f).coerceAtLeast(10f).sp
                    key.primaryText == "English" || key.primaryText == "සිංහල" -> (characterFontSize * 0.55f).coerceAtLeast(11.5f).sp
                    isSinhalaChar -> if (key.primaryText.length > 2) (characterFontSize * 0.72f).sp else (characterFontSize * 0.85f).sp
                    key.primaryText.length == 1 && key.primaryText[0].isLetter() -> characterFontSize.sp
                    key.primaryText.length == 1 && key.primaryText[0].isDigit() -> (characterFontSize * 0.88f).sp
                    key.primaryText == "12\n34" -> (characterFontSize * 0.45f).coerceAtLeast(9.5f).sp
                    isSmallFont -> (characterFontSize * 0.5f).coerceAtLeast(10.5f).sp
                    key.primaryText.length == 1 -> (characterFontSize * 0.85f).sp
                    else -> (characterFontSize * 0.7f).coerceAtLeast(13f).sp
                },
                fontWeight = if (key.isAccent || key.isFunctional || key.isActiveModifier) FontWeight.Bold else FontWeight.Normal,
                fontFamily = if (isMono) FontFamily.Monospace else FontFamily.Default,
                textAlign = if (hasAlt) TextAlign.Start else TextAlign.Center,
                lineHeight = if (key.primaryText == "12\n34") (characterFontSize * 0.65f).coerceIn(9f, 13f).sp else TextUnit.Unspecified,
                maxLines = if (key.primaryText == "12\n34") 2 else 1,
                modifier = if (hasAlt) {
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 4.dp, bottom = 2.dp)
                } else {
                    Modifier.align(Alignment.Center)
                }
            )
        }

        // Alternate characters popup bubble when long-pressing number/symbol keys
        if (showAlternatesPopup) {
            val alternates = KeyAlternatesProvider.map[key.primaryText] ?: NumberKeyAlternates.map[key.primaryText]
            if (alternates != null) {
                Popup(
                    alignment = Alignment.TopCenter,
                    offset = IntOffset(0, -115),
                    onDismissRequest = { showAlternatesPopup = false },
                    properties = PopupProperties(focusable = false)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.popupBackground,
                        shadowElevation = 8.dp,
                        border = BorderStroke(1.dp, colors.enterKeyBackground.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            alternates.forEachIndexed { index, altChar ->
                                val isPrimary = index == 0
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isPrimary) colors.enterKeyBackground else colors.letterKeyBackground)
                                        .clickable {
                                            onKeyClick(key.copy(action = KeyAction.InsertText(altChar)))
                                            showAlternatesPopup = false
                                        }
                                        .testTag("alt_char_${key.primaryText}_$altChar"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = altChar,
                                        color = if (isPrimary) colors.enterKeyTextColor else colors.popupTextColor,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
