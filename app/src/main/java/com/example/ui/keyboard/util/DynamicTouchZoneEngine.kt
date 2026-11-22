package com.example.ui.keyboard.util

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import com.example.data.DictionaryRepository
import com.example.ui.keyboard.model.KeyAction
import com.example.ui.keyboard.model.KeyItem
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/**
 * Dynamic Touch Zones engine combining a next-letter language model with touch position.
 *
 * How it works:
 * 1. Prediction: uses P(nextChar | currentWordPrefix, prevWord) from dictionary + user history.
 * 2. Invisible target resizing: likely next letters expand their invisible hit area (up to 1.38x),
 *    while unlikely letters shrink (down to 0.78x).
 * 3. Tap scoring: for taps near a key border (or inside a character key), scores candidates by
 *    combining normalized distance to each key center (weighted by resized target) and
 *    log-probability of that letter in context.
 */
object DynamicTouchZoneEngine {

    const val MIN_TARGET_SCALE = 0.78f
    const val MAX_TARGET_SCALE = 1.38f
    const val SPATIAL_WEIGHT = 10.0
    const val LM_WEIGHT = 0.35
    const val PROBABILITY_EPSILON = 0.005

    data class KeyTouchZone(
        val key: KeyItem,
        val visualRect: Rect,
        val targetScale: Float,
        val expandedRect: Rect,
        val probability: Float
    )

    fun isEligibleDynamicKey(key: KeyItem): Boolean {
        if (key.isFunctional || key.isAccent) return false
        val action = key.action as? KeyAction.InsertText ?: return false
        if (action.text.length != 1) return false
        val ch = action.text[0]
        return ch.isLetter() || DictionaryRepository.isSinhalaChar(ch)
    }

    fun getKeyCharacterProbability(key: KeyItem, probabilities: Map<Char, Float>): Float {
        if (probabilities.isEmpty()) return 0f
        val text = (key.action as? KeyAction.InsertText)?.text ?: return 0f
        if (text.length != 1) return 0f
        val ch = text[0]
        return probabilities[ch.lowercaseChar()] ?: probabilities[ch] ?: 0f
    }

    fun computeTargetScale(probability: Float, hasContextModel: Boolean): Float {
        if (!hasContextModel) return 1.0f
        if (probability <= 0f) return MIN_TARGET_SCALE
        val clamped = probability.coerceIn(0f, 1f)
        return MIN_TARGET_SCALE + (MAX_TARGET_SCALE - MIN_TARGET_SCALE) * clamped.pow(0.45f)
    }

    fun buildZone(
        key: KeyItem,
        visualRect: Rect,
        probabilities: Map<Char, Float>
    ): KeyTouchZone {
        val eligible = isEligibleDynamicKey(key)
        val hasModel = probabilities.isNotEmpty()
        val prob = if (eligible) getKeyCharacterProbability(key, probabilities) else 0f
        val scale = if (eligible) computeTargetScale(prob, hasModel) else 1.0f

        val halfW = (visualRect.width * scale) * 0.5f
        val halfH = (visualRect.height * scale) * 0.5f
        val cx = visualRect.center.x
        val cy = visualRect.center.y
        val expanded = Rect(
            left = cx - halfW,
            top = cy - halfH,
            right = cx + halfW,
            bottom = cy + halfH
        )

        return KeyTouchZone(
            key = key,
            visualRect = visualRect,
            targetScale = scale,
            expandedRect = expanded,
            probability = prob
        )
    }

    /**
     * Scores candidate character keys near (tapX, tapY) and returns the best match.
     * Functional keys (Space, Backspace, Enter, Shift, etc.) are never overridden.
     */
    fun resolveKeyTap(
        tapX: Float,
        tapY: Float,
        hitKey: KeyItem?,
        zones: Collection<KeyTouchZone>,
        enabled: Boolean
    ): KeyItem? {
        if (!enabled || zones.isEmpty()) return hitKey

        if (hitKey != null && !isEligibleDynamicKey(hitKey)) {
            return hitKey
        }

        val candidates = zones.filter { zone ->
            if (!isEligibleDynamicKey(zone.key)) return@filter false
            val rect = zone.visualRect
            if (rect.width <= 0f || rect.height <= 0f) return@filter false

            val inExpanded = tapX in zone.expandedRect.left..zone.expandedRect.right &&
                tapY in zone.expandedRect.top..zone.expandedRect.bottom
            val nearCenter = abs(tapX - rect.center.x) <= rect.width * 1.20f &&
                abs(tapY - rect.center.y) <= rect.height * 1.05f
            inExpanded || nearCenter
        }

        if (candidates.isEmpty()) return hitKey

        var bestKey: KeyItem? = hitKey
        var bestScore = Double.NEGATIVE_INFINITY

        for (zone in candidates) {
            val rect = zone.visualRect
            val effHalfW = rect.width * zone.targetScale
            val effHalfH = rect.height * zone.targetScale
            if (effHalfW <= 0f || effHalfH <= 0f) continue

            val normDx = ((tapX - rect.center.x) / effHalfW).toDouble()
            val normDy = ((tapY - rect.center.y) / effHalfH).toDouble()
            val distSq = normDx * normDx + normDy * normDy

            val lmTerm = ln(zone.probability.toDouble() + PROBABILITY_EPSILON)
            val score = -SPATIAL_WEIGHT * distSq + LM_WEIGHT * lmTerm

            if (score > bestScore) {
                bestScore = score
                bestKey = zone.key
            }
        }

        return bestKey
    }

    /**
     * Resolves a tap that landed in the narrow visual padding gap between character keys.
     * Requires the tap to be within close proximity (<= 0.72 key widths/heights) of a letter key center
     * so empty margins or split-keyboard gaps do not fire stray characters.
     */
    fun resolveGapTap(
        tapX: Float,
        tapY: Float,
        zones: Collection<KeyTouchZone>,
        enabled: Boolean
    ): KeyItem? {
        if (zones.isEmpty()) return null

        val nearbyLetterZone = zones.any { zone ->
            if (!isEligibleDynamicKey(zone.key)) return@any false
            val rect = zone.visualRect
            rect.width > 0f && rect.height > 0f &&
                abs(tapX - rect.center.x) <= rect.width * 0.72f &&
                abs(tapY - rect.center.y) <= rect.height * 0.72f
        }
        if (!nearbyLetterZone) return null

        if (!enabled) {
            // Find closest key by pure distance when dynamic zones are disabled
            var closest: KeyItem? = null
            var minDistSq = Double.MAX_VALUE
            for (zone in zones) {
                if (!isEligibleDynamicKey(zone.key)) continue
                val r = zone.visualRect
                if (r.width <= 0f || r.height <= 0f) continue
                val dx = ((tapX - r.center.x) / r.width).toDouble()
                val dy = ((tapY - r.center.y) / r.height).toDouble()
                val dSq = dx * dx + dy * dy
                if (dSq < minDistSq && abs(tapX - r.center.x) <= r.width * 0.68f && abs(tapY - r.center.y) <= r.height * 0.68f) {
                    minDistSq = dSq
                    closest = zone.key
                }
            }
            return closest
        }

        return resolveKeyTap(
            tapX = tapX,
            tapY = tapY,
            hitKey = null,
            zones = zones,
            enabled = true
        )
    }
}

/**
 * Lock-free in-memory tracker holding current key layout rectangles and next-char probabilities.
 * Deliberately avoids Compose mutableState writes during layout passes to ensure zero extra recompositions.
 */
class DynamicTouchZoneTracker {
    private data class KeyLayoutEntry(
        val key: KeyItem,
        val rect: Rect
    )

    private val keyLayouts = HashMap<String, KeyLayoutEntry>(64)

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var probabilities: Map<Char, Float> = emptyMap()

    fun updateKeyLayout(key: KeyItem, boundsInRoot: Rect) {
        if (boundsInRoot.width <= 0f || boundsInRoot.height <= 0f) return
        keyLayouts[key.testTag] = KeyLayoutEntry(key, boundsInRoot)
    }

    fun removeKeyLayout(testTag: String) {
        keyLayouts.remove(testTag)
    }

    fun clear() {
        keyLayouts.clear()
        probabilities = emptyMap()
    }

    fun resolveKeyAt(rootX: Float, rootY: Float, fallbackKey: KeyItem): KeyItem {
        if (!enabled) return fallbackKey
        val probs = probabilities
        val zones = buildZonesSnapshot(probs)
        return DynamicTouchZoneEngine.resolveKeyTap(
            tapX = rootX,
            tapY = rootY,
            hitKey = fallbackKey,
            zones = zones,
            enabled = true
        ) ?: fallbackKey
    }

    fun resolveGapTap(rootX: Float, rootY: Float): KeyItem? {
        val zones = buildZonesSnapshot(probabilities)
        return DynamicTouchZoneEngine.resolveGapTap(
            tapX = rootX,
            tapY = tapY(rootY),
            zones = zones,
            enabled = enabled
        )
    }

    private fun tapY(y: Float): Float = y

    private fun buildZonesSnapshot(probs: Map<Char, Float>): List<DynamicTouchZoneEngine.KeyTouchZone> {
        if (keyLayouts.isEmpty()) return emptyList()
        val result = ArrayList<DynamicTouchZoneEngine.KeyTouchZone>(keyLayouts.size)
        for (entry in keyLayouts.values) {
            result.add(DynamicTouchZoneEngine.buildZone(entry.key, entry.rect, probs))
        }
        return result
    }
}

val LocalDynamicTouchZoneTracker = staticCompositionLocalOf<DynamicTouchZoneTracker?> { null }
