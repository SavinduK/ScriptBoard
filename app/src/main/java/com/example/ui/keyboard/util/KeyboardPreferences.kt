package com.example.ui.keyboard.util

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import com.example.ui.keyboard.model.KeyboardColors
import com.example.ui.keyboard.model.KeyboardThemeType
import com.example.ui.keyboard.model.KeyboardThemes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class KeyboardPreferences(context: Context) {

    private val appContext: Context = context.applicationContext

    private val prefs: SharedPreferences =
        context.getSharedPreferences("keypro_prefs", Context.MODE_PRIVATE)

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND_ENABLED, true))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTIC_ENABLED, true))
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    private val _laptopBarVisible = MutableStateFlow(prefs.getBoolean(KEY_LAPTOP_BAR_VISIBLE, true))
    val laptopBarVisible: StateFlow<Boolean> = _laptopBarVisible.asStateFlow()

    private val _holdForSymbolsEnabled = MutableStateFlow(prefs.getBoolean(KEY_HOLD_FOR_SYMBOLS, true))
    val holdForSymbolsEnabled: StateFlow<Boolean> = _holdForSymbolsEnabled.asStateFlow()

    private val _autoSuggestEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_SUGGEST_ENABLED, true))
    val autoSuggestEnabled: StateFlow<Boolean> = _autoSuggestEnabled.asStateFlow()

    private val _autoCapitalizationEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_CAPITALIZATION_ENABLED, true))
    val autoCapitalizationEnabled: StateFlow<Boolean> = _autoCapitalizationEnabled.asStateFlow()

    private val _dynamicTouchZonesEnabled = MutableStateFlow(prefs.getBoolean(KEY_DYNAMIC_TOUCH_ZONES_ENABLED, true))
    val dynamicTouchZonesEnabled: StateFlow<Boolean> = _dynamicTouchZonesEnabled.asStateFlow()

    private val _recentEmojis = MutableStateFlow(loadRecentEmojis())
    val recentEmojis: StateFlow<List<String>> = _recentEmojis.asStateFlow()

    private val _keyFontSize = MutableStateFlow(prefs.getFloat(KEY_KEY_FONT_SIZE, 24f))
    val keyFontSize: StateFlow<Float> = _keyFontSize.asStateFlow()

    private val _altKeyFontSize = MutableStateFlow(prefs.getFloat(KEY_ALT_KEY_FONT_SIZE, 14f))
    val altKeyFontSize: StateFlow<Float> = _altKeyFontSize.asStateFlow()

    private val _themeType = MutableStateFlow(
        try {
            KeyboardThemeType.valueOf(prefs.getString(KEY_THEME_TYPE, KeyboardThemeType.GBOARD_DARK.name) ?: KeyboardThemeType.GBOARD_DARK.name)
        } catch (_: Exception) {
            KeyboardThemeType.GBOARD_DARK
        }
    )
    val themeType: StateFlow<KeyboardThemeType> = _themeType.asStateFlow()

    // Multi-Language Package Support (e.g. English, Sinhala, etc.)
    private val _installedLanguages = MutableStateFlow(loadInstalledLanguages())
    val installedLanguages: StateFlow<Set<String>> = _installedLanguages.asStateFlow()

    // Downloadable Emoji / Symbol Packs Support (e.g. Runic symbols, Egyptian Hieroglyphs)
    private val _installedEmojiPacks = MutableStateFlow(loadInstalledEmojiPacks())
    val installedEmojiPacks: StateFlow<Set<String>> = _installedEmojiPacks.asStateFlow()

    private val _currentLanguage = MutableStateFlow(prefs.getString(KEY_CURRENT_LANGUAGE, "en") ?: "en")
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    // Optional dedicated number row
    private val _numberRowEnabled = MutableStateFlow(prefs.getBoolean(KEY_NUMBER_ROW_ENABLED, false))
    val numberRowEnabled: StateFlow<Boolean> = _numberRowEnabled.asStateFlow()

    // Custom RGB theme colors
    private val _customBgColor = MutableStateFlow(prefs.getInt(KEY_CUSTOM_BG, 0xFF1B263B.toInt()))
    val customBgColor: StateFlow<Int> = _customBgColor.asStateFlow()

    private val _customKeyBgColor = MutableStateFlow(prefs.getInt(KEY_CUSTOM_KEY_BG, 0xFF2E3D59.toInt()))
    val customKeyBgColor: StateFlow<Int> = _customKeyBgColor.asStateFlow()

    private val _customTextColor = MutableStateFlow(prefs.getInt(KEY_CUSTOM_TEXT, 0xFFE0E1DD.toInt()))
    val customTextColor: StateFlow<Int> = _customTextColor.asStateFlow()

    private val _customAccentColor = MutableStateFlow(prefs.getInt(KEY_CUSTOM_ACCENT, 0xFF00B4D8.toInt()))
    val customAccentColor: StateFlow<Int> = _customAccentColor.asStateFlow()

    // Constant GitHub Language Pack Repository Configuration (SavinduK/ScriptBoard)
    private val _githubRepoOwner = MutableStateFlow(prefs.getString(KEY_GITHUB_REPO_OWNER, DEFAULT_REPO_OWNER) ?: DEFAULT_REPO_OWNER)
    val githubRepoOwner: StateFlow<String> = _githubRepoOwner.asStateFlow()

    private val _githubRepoName = MutableStateFlow(prefs.getString(KEY_GITHUB_REPO_NAME, DEFAULT_REPO_NAME) ?: DEFAULT_REPO_NAME)
    val githubRepoName: StateFlow<String> = _githubRepoName.asStateFlow()

    private val _githubRepoBranch = MutableStateFlow(prefs.getString(KEY_GITHUB_REPO_BRANCH, DEFAULT_REPO_BRANCH) ?: DEFAULT_REPO_BRANCH)
    val githubRepoBranch: StateFlow<String> = _githubRepoBranch.asStateFlow()

    // Clipboard Auto-Deletion (Retention: 7, 14, 28 days)
    private val _autoDeleteClipboardEnabled = MutableStateFlow(prefs.getBoolean(KEY_AUTO_DELETE_CLIPBOARD, false))
    val autoDeleteClipboardEnabled: StateFlow<Boolean> = _autoDeleteClipboardEnabled.asStateFlow()

    private val _clipboardRetentionDays = MutableStateFlow(prefs.getInt(KEY_CLIPBOARD_RETENTION_DAYS, 7))
    val clipboardRetentionDays: StateFlow<Int> = _clipboardRetentionDays.asStateFlow()

    // Cross-Device Clipboard Sync Settings
    private val _clipboardSyncEnabled = MutableStateFlow(prefs.getBoolean(KEY_CLIPBOARD_SYNC_ENABLED, true))
    val clipboardSyncEnabled: StateFlow<Boolean> = _clipboardSyncEnabled.asStateFlow()

    private val _clipboardSyncImages = MutableStateFlow(prefs.getBoolean(KEY_CLIPBOARD_SYNC_IMAGES, true))
    val clipboardSyncImages: StateFlow<Boolean> = _clipboardSyncImages.asStateFlow()

    private val _persistentSyncServiceEnabled = MutableStateFlow(prefs.getBoolean(KEY_PERSISTENT_SYNC_SERVICE, true))
    val persistentSyncServiceEnabled: StateFlow<Boolean> = _persistentSyncServiceEnabled.asStateFlow()

    // Tablet / Screen Keyboard Scale (0.75f to 1.4f, default 1.0f)
    private val _tabletKeyboardScale = MutableStateFlow(prefs.getFloat(KEY_TABLET_KEYBOARD_SCALE, 1.0f))
    val tabletKeyboardScale: StateFlow<Float> = _tabletKeyboardScale.asStateFlow()

    // Whether Split and Half-Size modes are enabled in the layout cycle icon
    private val _allowSplitMode = MutableStateFlow(prefs.getBoolean(KEY_ALLOW_SPLIT_MODE, true))
    val allowSplitMode: StateFlow<Boolean> = _allowSplitMode.asStateFlow()

    private val _allowHalfMode = MutableStateFlow(prefs.getBoolean(KEY_ALLOW_HALF_MODE, true))
    val allowHalfMode: StateFlow<Boolean> = _allowHalfMode.asStateFlow()

    // Tablet Split Keyboard Mode (Keys on left and right, middle spaces)
    private val _tabletSplitEnabled = MutableStateFlow(prefs.getBoolean(KEY_TABLET_SPLIT_ENABLED, false))
    val tabletSplitEnabled: StateFlow<Boolean> = _tabletSplitEnabled.asStateFlow()

    // Tablet Half-Size Keyboard Mode (Keys on one side, space/tools on other)
    private val _tabletHalfSizeEnabled = MutableStateFlow(prefs.getBoolean(KEY_TABLET_HALF_SIZE_ENABLED, false))
    val tabletHalfSizeEnabled: StateFlow<Boolean> = _tabletHalfSizeEnabled.asStateFlow()

    private val _tabletHalfSide = MutableStateFlow(prefs.getString(KEY_TABLET_HALF_SIDE, "left") ?: "left")
    val tabletHalfSide: StateFlow<String> = _tabletHalfSide.asStateFlow()

    // Percentage sizing for Split keyboard (e.g. 50% to 250% on tablets, default 100%)
    private val _splitKeyboardSizePercent = MutableStateFlow(prefs.getFloat(KEY_SPLIT_KEYBOARD_SIZE_PERCENT, 100f))
    val splitKeyboardSizePercent: StateFlow<Float> = _splitKeyboardSizePercent.asStateFlow()

    // Percentage sizing for Half-size keyboard (keys width percentage: 33% to 85%, default 66%)
    private val _halfKeyboardSizePercent = MutableStateFlow(prefs.getFloat(KEY_HALF_KEYBOARD_SIZE_PERCENT, 66f))
    val halfKeyboardSizePercent: StateFlow<Float> = _halfKeyboardSizePercent.asStateFlow()

    // Hide keyboard when physical/hardware keyboard is connected (Wired USB or Bluetooth)
    private val _hideOnPhysicalKeyboard = MutableStateFlow(prefs.getBoolean(KEY_HIDE_ON_PHYSICAL_KEYBOARD, true))
    val hideOnPhysicalKeyboard: StateFlow<Boolean> = _hideOnPhysicalKeyboard.asStateFlow()

    private val _bluetoothSyncEnabled = MutableStateFlow(prefs.getBoolean(KEY_BLUETOOTH_SYNC_ENABLED, true))
    val bluetoothSyncEnabled: StateFlow<Boolean> = _bluetoothSyncEnabled.asStateFlow()

    private val _wifiSyncEnabled = MutableStateFlow(prefs.getBoolean(KEY_WIFI_SYNC_ENABLED, true))
    val wifiSyncEnabled: StateFlow<Boolean> = _wifiSyncEnabled.asStateFlow()

    private val _localDeviceName = MutableStateFlow(
        prefs.getString(KEY_LOCAL_DEVICE_NAME, android.os.Build.MODEL ?: "Android Device")
            ?: (android.os.Build.MODEL ?: "Android Device")
    )
    val localDeviceName: StateFlow<String> = _localDeviceName.asStateFlow()

    // Customizable Pinned Categories (e.g. Work, Personal, Travel, Study)
    private val _customCategories = MutableStateFlow(loadCustomCategories())
    val customCategories: StateFlow<Set<String>> = _customCategories.asStateFlow()

    private fun loadCustomCategories(): Set<String> {
        val defaultCategories = linkedSetOf("Work", "Personal", "Travel", "Study")
        val saved = prefs.getStringSet(KEY_CUSTOM_CATEGORIES, null)
        if (!saved.isNullOrEmpty()) {
            defaultCategories.addAll(saved)
        }
        return defaultCategories
    }

    fun addCustomCategory(category: String) {
        val trimmed = category.trim().take(30)
        if (trimmed.isBlank()) return
        val updated = _customCategories.value + trimmed
        _customCategories.value = updated
        prefs.edit().putStringSet(KEY_CUSTOM_CATEGORIES, updated).apply()
    }

    fun getLocalDeviceId(): String {
        var id = prefs.getString(KEY_LOCAL_DEVICE_ID, null)
        val androidId = try {
            android.provider.Settings.Secure.getString(
                appContext.contentResolver,
                android.provider.Settings.Secure.ANDROID_ID
            )?.trim()
        } catch (_: Exception) {
            null
        }

        val validAndroidId = if (!androidId.isNullOrBlank() && androidId != "9774d56d682e549c") {
            "dev_" + androidId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        } else null

        if (validAndroidId != null) {
            if (id != validAndroidId) {
                id = validAndroidId
                prefs.edit().putString(KEY_LOCAL_DEVICE_ID, id).apply()
            }
            return id
        }

        if (id.isNullOrBlank()) {
            id = "dev_" + java.util.UUID.randomUUID().toString().replace("-", "").take(12)
            prefs.edit().putString(KEY_LOCAL_DEVICE_ID, id).apply()
        }
        return id
    }

    fun getLocalSharedSecret(): String {
        var secret = prefs.getString(KEY_LOCAL_SHARED_SECRET, null)
        if (secret.isNullOrBlank()) {
            // Generate a secure random 32-character hex secret
            val randomBytes = ByteArray(16)
            java.security.SecureRandom().nextBytes(randomBytes)
            secret = randomBytes.joinToString("") { "%02x".format(it) }
            prefs.edit().putString(KEY_LOCAL_SHARED_SECRET, secret).apply()
        }
        return secret
    }

    fun getLocalBluetoothMac(): String {
        return try {
            val addr = android.bluetooth.BluetoothAdapter.getDefaultAdapter()?.address
            if (!addr.isNullOrBlank() && addr != "02:00:00:00:00:00") {
                addr
            } else {
                val id = getLocalDeviceId()
                "02:00:${id.take(2)}:${id.drop(2).take(2)}:${id.drop(4).take(2)}:${id.drop(6).take(2)}"
            }
        } catch (_: Exception) {
            "02:00:00:00:00:00"
        }
    }

    fun setAutoDeleteClipboardEnabled(enabled: Boolean) {
        _autoDeleteClipboardEnabled.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_DELETE_CLIPBOARD, enabled).apply()
    }

    fun setClipboardRetentionDays(days: Int) {
        val validDays = if (days in listOf(7, 14, 28)) days else 7
        _clipboardRetentionDays.value = validDays
        prefs.edit().putInt(KEY_CLIPBOARD_RETENTION_DAYS, validDays).apply()
    }

    fun setClipboardSyncEnabled(enabled: Boolean) {
        _clipboardSyncEnabled.value = enabled
        prefs.edit().putBoolean(KEY_CLIPBOARD_SYNC_ENABLED, enabled).apply()
    }

    fun setClipboardSyncImages(enabled: Boolean) {
        _clipboardSyncImages.value = enabled
        prefs.edit().putBoolean(KEY_CLIPBOARD_SYNC_IMAGES, enabled).apply()
    }

    fun setPersistentSyncServiceEnabled(enabled: Boolean) {
        _persistentSyncServiceEnabled.value = enabled
        prefs.edit().putBoolean(KEY_PERSISTENT_SYNC_SERVICE, enabled).apply()
    }

    fun setTabletKeyboardScale(scale: Float) {
        val clamped = scale.coerceIn(0.75f, 1.4f)
        _tabletKeyboardScale.value = clamped
        prefs.edit().putFloat(KEY_TABLET_KEYBOARD_SCALE, clamped).apply()
    }

    fun setAllowSplitMode(enabled: Boolean) {
        _allowSplitMode.value = enabled
        prefs.edit().putBoolean(KEY_ALLOW_SPLIT_MODE, enabled).apply()
        if (!enabled && _tabletSplitEnabled.value) {
            setTabletSplitEnabled(false)
        }
    }

    fun setAllowHalfMode(enabled: Boolean) {
        _allowHalfMode.value = enabled
        prefs.edit().putBoolean(KEY_ALLOW_HALF_MODE, enabled).apply()
        if (!enabled && _tabletHalfSizeEnabled.value) {
            setTabletHalfSizeEnabled(false)
        }
    }

    fun setTabletSplitEnabled(enabled: Boolean) {
        _tabletSplitEnabled.value = enabled
        prefs.edit().putBoolean(KEY_TABLET_SPLIT_ENABLED, enabled).apply()
        if (enabled && _tabletHalfSizeEnabled.value) {
            _tabletHalfSizeEnabled.value = false
            prefs.edit().putBoolean(KEY_TABLET_HALF_SIZE_ENABLED, false).apply()
        }
    }

    fun setTabletHalfSizeEnabled(enabled: Boolean) {
        _tabletHalfSizeEnabled.value = enabled
        prefs.edit().putBoolean(KEY_TABLET_HALF_SIZE_ENABLED, enabled).apply()
        if (enabled && _tabletSplitEnabled.value) {
            _tabletSplitEnabled.value = false
            prefs.edit().putBoolean(KEY_TABLET_SPLIT_ENABLED, false).apply()
        }
    }

    fun setTabletHalfSide(side: String) {
        val clean = if (side == "right") "right" else "left"
        _tabletHalfSide.value = clean
        prefs.edit().putString(KEY_TABLET_HALF_SIDE, clean).apply()
    }

    fun toggleTabletHalfSide() {
        val next = if (_tabletHalfSide.value == "left") "right" else "left"
        setTabletHalfSide(next)
    }

    fun setSplitKeyboardSizePercent(percent: Float) {
        val clamped = percent.coerceIn(40f, 250f)
        _splitKeyboardSizePercent.value = clamped
        prefs.edit().putFloat(KEY_SPLIT_KEYBOARD_SIZE_PERCENT, clamped).apply()
    }

    fun setHalfKeyboardSizePercent(percent: Float) {
        val clamped = percent.coerceIn(33f, 90f)
        _halfKeyboardSizePercent.value = clamped
        prefs.edit().putFloat(KEY_HALF_KEYBOARD_SIZE_PERCENT, clamped).apply()
    }

    /**
     * Cycles through Standard and whichever layout modes (Split, Half-Size) are enabled in settings.
     */
    fun cycleTabletLayoutStage(): String {
        return if (!_tabletSplitEnabled.value && !_tabletHalfSizeEnabled.value) {
            when {
                _allowSplitMode.value -> {
                    setTabletSplitEnabled(true)
                    "split"
                }
                _allowHalfMode.value -> {
                    setTabletHalfSizeEnabled(true)
                    "half"
                }
                else -> "standard"
            }
        } else if (_tabletSplitEnabled.value) {
            if (_allowHalfMode.value) {
                setTabletHalfSizeEnabled(true)
                "half"
            } else {
                setTabletSplitEnabled(false)
                setTabletHalfSizeEnabled(false)
                "standard"
            }
        } else {
            setTabletSplitEnabled(false)
            setTabletHalfSizeEnabled(false)
            "standard"
        }
    }

    fun setHideOnPhysicalKeyboard(enabled: Boolean) {
        _hideOnPhysicalKeyboard.value = enabled
        prefs.edit().putBoolean(KEY_HIDE_ON_PHYSICAL_KEYBOARD, enabled).apply()
    }

    fun setBluetoothSyncEnabled(enabled: Boolean) {
        _bluetoothSyncEnabled.value = enabled
        prefs.edit().putBoolean(KEY_BLUETOOTH_SYNC_ENABLED, enabled).apply()
    }

    fun setWifiSyncEnabled(enabled: Boolean) {
        _wifiSyncEnabled.value = enabled
        prefs.edit().putBoolean(KEY_WIFI_SYNC_ENABLED, enabled).apply()
    }

    fun setLocalDeviceName(name: String) {
        val trimmed = name.trim().ifEmpty { android.os.Build.MODEL ?: "Android Device" }
        _localDeviceName.value = trimmed
        prefs.edit().putString(KEY_LOCAL_DEVICE_NAME, trimmed).apply()
    }

    fun setGithubRepoConfig(owner: String, repo: String, branch: String = "main") {
        val cleanOwner = owner.trim()
        val cleanRepo = repo.trim()
        val cleanBranch = branch.trim().ifEmpty { "main" }
        _githubRepoOwner.value = cleanOwner
        _githubRepoName.value = cleanRepo
        _githubRepoBranch.value = cleanBranch
        prefs.edit()
            .putString(KEY_GITHUB_REPO_OWNER, cleanOwner)
            .putString(KEY_GITHUB_REPO_NAME, cleanRepo)
            .putString(KEY_GITHUB_REPO_BRANCH, cleanBranch)
            .apply()
    }

    fun getGithubRawBaseUrl(): String {
        return "https://raw.githubusercontent.com/${_githubRepoOwner.value}/${_githubRepoName.value}/${_githubRepoBranch.value}/languages/"
    }

    fun setSoundEnabled(enabled: Boolean) {
        _soundEnabled.value = enabled
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
    }

    fun setHapticEnabled(enabled: Boolean) {
        _hapticEnabled.value = enabled
        prefs.edit().putBoolean(KEY_HAPTIC_ENABLED, enabled).apply()
    }

    fun setLaptopBarVisible(visible: Boolean) {
        _laptopBarVisible.value = visible
        prefs.edit().putBoolean(KEY_LAPTOP_BAR_VISIBLE, visible).apply()
    }

    fun setHoldForSymbolsEnabled(enabled: Boolean) {
        _holdForSymbolsEnabled.value = enabled
        prefs.edit().putBoolean(KEY_HOLD_FOR_SYMBOLS, enabled).apply()
    }

    fun setAutoSuggestEnabled(enabled: Boolean) {
        _autoSuggestEnabled.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_SUGGEST_ENABLED, enabled).apply()
    }

    fun setAutoCapitalizationEnabled(enabled: Boolean) {
        _autoCapitalizationEnabled.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_CAPITALIZATION_ENABLED, enabled).apply()
    }

    fun setDynamicTouchZonesEnabled(enabled: Boolean) {
        _dynamicTouchZonesEnabled.value = enabled
        prefs.edit().putBoolean(KEY_DYNAMIC_TOUCH_ZONES_ENABLED, enabled).apply()
    }

    private fun loadRecentEmojis(): List<String> {
        val saved = prefs.getString(KEY_RECENT_EMOJIS, null)
        return if (!saved.isNullOrBlank()) {
            saved.split(",").filter { it.isNotBlank() }
        } else {
            listOf("😊", "😂", "❤️", "👍", "🔥", "🎉", "✨", "🙌")
        }
    }

    fun addRecentEmoji(emoji: String) {
        if (emoji.isBlank()) return
        val current = _recentEmojis.value.toMutableList()
        current.remove(emoji)
        current.add(0, emoji)
        val capped = current.take(30)
        _recentEmojis.value = capped
        prefs.edit().putString(KEY_RECENT_EMOJIS, capped.joinToString(",")).apply()
    }

    private fun loadInstalledLanguages(): Set<String> {
        val saved = prefs.getString(KEY_INSTALLED_LANGUAGES, null)
        return if (!saved.isNullOrBlank()) {
            saved.split(",").filter { it.isNotBlank() }.toSet()
        } else {
            setOf("en") // English built-in
        }
    }

    fun installLanguage(langId: String) {
        val current = _installedLanguages.value.toMutableSet()
        current.add(langId)
        _installedLanguages.value = current
        prefs.edit().putString(KEY_INSTALLED_LANGUAGES, current.joinToString(",")).apply()
    }

    fun uninstallLanguage(langId: String) {
        if (langId == "en") return // English is built-in
        val current = _installedLanguages.value.toMutableSet()
        current.remove(langId)
        _installedLanguages.value = current
        prefs.edit().putString(KEY_INSTALLED_LANGUAGES, current.joinToString(",")).apply()
        if (_currentLanguage.value == langId) {
            setCurrentLanguage("en")
        }
    }

    fun isLanguageInstalled(langId: String): Boolean {
        return langId == "en" || _installedLanguages.value.contains(langId)
    }

    private fun loadInstalledEmojiPacks(): Set<String> {
        val saved = prefs.getString(KEY_INSTALLED_EMOJI_PACKS, null)
        return if (!saved.isNullOrBlank()) {
            saved.split(",").filter { it.isNotBlank() }.toSet()
        } else {
            emptySet()
        }
    }

    fun installEmojiPack(packId: String) {
        val current = _installedEmojiPacks.value.toMutableSet()
        current.add(packId)
        _installedEmojiPacks.value = current
        prefs.edit().putString(KEY_INSTALLED_EMOJI_PACKS, current.joinToString(",")).apply()
    }

    fun uninstallEmojiPack(packId: String) {
        val current = _installedEmojiPacks.value.toMutableSet()
        current.remove(packId)
        _installedEmojiPacks.value = current
        prefs.edit().putString(KEY_INSTALLED_EMOJI_PACKS, current.joinToString(",")).apply()
    }

    fun isEmojiPackInstalled(packId: String): Boolean {
        return _installedEmojiPacks.value.contains(packId)
    }

    fun setCurrentLanguage(langId: String) {
        _currentLanguage.value = langId
        prefs.edit().putString(KEY_CURRENT_LANGUAGE, langId).apply()
    }

    fun cycleLanguage(): String {
        val list = _installedLanguages.value.toList().ifEmpty { listOf("en") }
        val currentIndex = list.indexOf(_currentLanguage.value)
        val nextIndex = if (currentIndex != -1 && currentIndex + 1 < list.size) currentIndex + 1 else 0
        val nextLang = list[nextIndex]
        setCurrentLanguage(nextLang)
        return nextLang
    }

    fun setNumberRowEnabled(enabled: Boolean) {
        _numberRowEnabled.value = enabled
        prefs.edit().putBoolean(KEY_NUMBER_ROW_ENABLED, enabled).apply()
    }

    fun setKeyFontSize(size: Float) {
        _keyFontSize.value = size
        prefs.edit().putFloat(KEY_KEY_FONT_SIZE, size).apply()
    }

    fun setAltKeyFontSize(size: Float) {
        val clamped = size.coerceIn(9f, 24f)
        _altKeyFontSize.value = clamped
        prefs.edit().putFloat(KEY_ALT_KEY_FONT_SIZE, clamped).apply()
    }

    fun setThemeType(type: KeyboardThemeType) {
        _themeType.value = type
        prefs.edit().putString(KEY_THEME_TYPE, type.name).apply()
    }

    fun setCustomThemeColors(bg: Int, keyBg: Int, text: Int, accent: Int) {
        _customBgColor.value = bg
        _customKeyBgColor.value = keyBg
        _customTextColor.value = text
        _customAccentColor.value = accent
        prefs.edit()
            .putInt(KEY_CUSTOM_BG, bg)
            .putInt(KEY_CUSTOM_KEY_BG, keyBg)
            .putInt(KEY_CUSTOM_TEXT, text)
            .putInt(KEY_CUSTOM_ACCENT, accent)
            .apply()
    }

    fun getCustomKeyboardColors(): KeyboardColors {
        return KeyboardThemes.buildCustomTheme(
            background = Color(_customBgColor.value),
            letterKeyBackground = Color(_customKeyBgColor.value),
            letterKeyTextColor = Color(_customTextColor.value),
            enterKeyBackground = Color(_customAccentColor.value)
        )
    }

    /**
     * Exports all user-selected keyboard settings as a serializable Map for Firebase cloud storage.
     */
    fun exportSettingsMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        map["themeType"] = _themeType.value.name
        map["customBgColor"] = _customBgColor.value
        map["customKeyBgColor"] = _customKeyBgColor.value
        map["customTextColor"] = _customTextColor.value
        map["customAccentColor"] = _customAccentColor.value
        map["soundEnabled"] = _soundEnabled.value
        map["hapticEnabled"] = _hapticEnabled.value
        map["laptopBarVisible"] = _laptopBarVisible.value
        map["holdForSymbolsEnabled"] = _holdForSymbolsEnabled.value
        map["autoSuggestEnabled"] = _autoSuggestEnabled.value
        map["autoCapitalizationEnabled"] = _autoCapitalizationEnabled.value
        map["dynamicTouchZonesEnabled"] = _dynamicTouchZonesEnabled.value
        map["keyFontSize"] = _keyFontSize.value.toDouble()
        map["altKeyFontSize"] = _altKeyFontSize.value.toDouble()
        map["tabletKeyboardScale"] = _tabletKeyboardScale.value.toDouble()
        map["allowSplitMode"] = _allowSplitMode.value
        map["allowHalfMode"] = _allowHalfMode.value
        map["tabletSplitEnabled"] = _tabletSplitEnabled.value
        map["tabletHalfSizeEnabled"] = _tabletHalfSizeEnabled.value
        map["tabletHalfSide"] = _tabletHalfSide.value
        map["splitKeyboardSizePercent"] = _splitKeyboardSizePercent.value.toDouble()
        map["halfKeyboardSizePercent"] = _halfKeyboardSizePercent.value.toDouble()
        map["hideOnPhysicalKeyboard"] = _hideOnPhysicalKeyboard.value
        map["currentLanguage"] = _currentLanguage.value
        map["numberRowEnabled"] = _numberRowEnabled.value
        map["autoDeleteClipboardEnabled"] = _autoDeleteClipboardEnabled.value
        map["clipboardRetentionDays"] = _clipboardRetentionDays.value
        map["clipboardSyncEnabled"] = _clipboardSyncEnabled.value
        map["clipboardSyncImages"] = _clipboardSyncImages.value
        return map
    }

    /**
     * Imports cloud settings from Firebase and updates StateFlows and SharedPreferences.
     */
    fun importSettingsMap(map: Map<String, Any?>) {
        val editor = prefs.edit()
        (map["themeType"] as? String)?.let { themeName ->
            try {
                val type = KeyboardThemeType.valueOf(themeName)
                _themeType.value = type
                editor.putString(KEY_THEME_TYPE, type.name)
            } catch (_: Exception) {}
        }
        (map["customBgColor"] as? Number)?.let {
            _customBgColor.value = it.toInt()
            editor.putInt(KEY_CUSTOM_BG, it.toInt())
        }
        (map["customKeyBgColor"] as? Number)?.let {
            _customKeyBgColor.value = it.toInt()
            editor.putInt(KEY_CUSTOM_KEY_BG, it.toInt())
        }
        (map["customTextColor"] as? Number)?.let {
            _customTextColor.value = it.toInt()
            editor.putInt(KEY_CUSTOM_TEXT, it.toInt())
        }
        (map["customAccentColor"] as? Number)?.let {
            _customAccentColor.value = it.toInt()
            editor.putInt(KEY_CUSTOM_ACCENT, it.toInt())
        }
        (map["soundEnabled"] as? Boolean)?.let {
            _soundEnabled.value = it
            editor.putBoolean(KEY_SOUND_ENABLED, it)
        }
        (map["hapticEnabled"] as? Boolean)?.let {
            _hapticEnabled.value = it
            editor.putBoolean(KEY_HAPTIC_ENABLED, it)
        }
        (map["laptopBarVisible"] as? Boolean)?.let {
            _laptopBarVisible.value = it
            editor.putBoolean(KEY_LAPTOP_BAR_VISIBLE, it)
        }
        (map["holdForSymbolsEnabled"] as? Boolean)?.let {
            _holdForSymbolsEnabled.value = it
            editor.putBoolean(KEY_HOLD_FOR_SYMBOLS, it)
        }
        (map["autoSuggestEnabled"] as? Boolean)?.let {
            _autoSuggestEnabled.value = it
            editor.putBoolean(KEY_AUTO_SUGGEST_ENABLED, it)
        }
        (map["autoCapitalizationEnabled"] as? Boolean)?.let {
            _autoCapitalizationEnabled.value = it
            editor.putBoolean(KEY_AUTO_CAPITALIZATION_ENABLED, it)
        }
        (map["dynamicTouchZonesEnabled"] as? Boolean)?.let {
            _dynamicTouchZonesEnabled.value = it
            editor.putBoolean(KEY_DYNAMIC_TOUCH_ZONES_ENABLED, it)
        }
        (map["keyFontSize"] as? Number)?.let {
            val f = it.toFloat()
            _keyFontSize.value = f
            editor.putFloat(KEY_KEY_FONT_SIZE, f)
        }
        (map["altKeyFontSize"] as? Number)?.let {
            val f = it.toFloat().coerceIn(9f, 24f)
            _altKeyFontSize.value = f
            editor.putFloat(KEY_ALT_KEY_FONT_SIZE, f)
        }
        (map["tabletKeyboardScale"] as? Number)?.let {
            val f = it.toFloat()
            _tabletKeyboardScale.value = f
            editor.putFloat(KEY_TABLET_KEYBOARD_SCALE, f)
        }
        (map["allowSplitMode"] as? Boolean)?.let {
            _allowSplitMode.value = it
            editor.putBoolean(KEY_ALLOW_SPLIT_MODE, it)
        }
        (map["allowHalfMode"] as? Boolean)?.let {
            _allowHalfMode.value = it
            editor.putBoolean(KEY_ALLOW_HALF_MODE, it)
        }
        (map["tabletSplitEnabled"] as? Boolean)?.let {
            _tabletSplitEnabled.value = it
            editor.putBoolean(KEY_TABLET_SPLIT_ENABLED, it)
        }
        (map["tabletHalfSizeEnabled"] as? Boolean)?.let {
            _tabletHalfSizeEnabled.value = it
            editor.putBoolean(KEY_TABLET_HALF_SIZE_ENABLED, it)
        }
        (map["tabletHalfSide"] as? String)?.let {
            _tabletHalfSide.value = it
            editor.putString(KEY_TABLET_HALF_SIDE, it)
        }
        (map["splitKeyboardSizePercent"] as? Number)?.let {
            val f = it.toFloat().coerceIn(40f, 250f)
            _splitKeyboardSizePercent.value = f
            editor.putFloat(KEY_SPLIT_KEYBOARD_SIZE_PERCENT, f)
        }
        (map["halfKeyboardSizePercent"] as? Number)?.let {
            val f = it.toFloat().coerceIn(33f, 90f)
            _halfKeyboardSizePercent.value = f
            editor.putFloat(KEY_HALF_KEYBOARD_SIZE_PERCENT, f)
        }
        (map["hideOnPhysicalKeyboard"] as? Boolean)?.let {
            _hideOnPhysicalKeyboard.value = it
            editor.putBoolean(KEY_HIDE_ON_PHYSICAL_KEYBOARD, it)
        }
        (map["currentLanguage"] as? String)?.let {
            _currentLanguage.value = it
            editor.putString(KEY_CURRENT_LANGUAGE, it)
        }
        (map["numberRowEnabled"] as? Boolean)?.let {
            _numberRowEnabled.value = it
            editor.putBoolean(KEY_NUMBER_ROW_ENABLED, it)
        }
        (map["autoDeleteClipboardEnabled"] as? Boolean)?.let {
            _autoDeleteClipboardEnabled.value = it
            editor.putBoolean(KEY_AUTO_DELETE_CLIPBOARD, it)
        }
        (map["clipboardRetentionDays"] as? Number)?.let {
            _clipboardRetentionDays.value = it.toInt()
            editor.putInt(KEY_CLIPBOARD_RETENTION_DAYS, it.toInt())
        }
        (map["clipboardSyncEnabled"] as? Boolean)?.let {
            _clipboardSyncEnabled.value = it
            editor.putBoolean(KEY_CLIPBOARD_SYNC_ENABLED, it)
        }
        (map["clipboardSyncImages"] as? Boolean)?.let {
            _clipboardSyncImages.value = it
            editor.putBoolean(KEY_CLIPBOARD_SYNC_IMAGES, it)
        }
        editor.apply()
    }

    companion object {
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
        private const val KEY_LAPTOP_BAR_VISIBLE = "laptop_bar_visible"
        private const val KEY_HOLD_FOR_SYMBOLS = "hold_for_symbols"
        private const val KEY_AUTO_SUGGEST_ENABLED = "auto_suggest_enabled"
        private const val KEY_AUTO_CAPITALIZATION_ENABLED = "auto_capitalization_enabled"
        private const val KEY_DYNAMIC_TOUCH_ZONES_ENABLED = "dynamic_touch_zones_enabled"
        private const val KEY_RECENT_EMOJIS = "recent_emojis"
        private const val KEY_KEY_FONT_SIZE = "key_character_font_size"
        private const val KEY_ALT_KEY_FONT_SIZE = "alt_key_font_size"
        private const val KEY_THEME_TYPE = "theme_type"
        private const val KEY_CUSTOM_BG = "custom_bg"
        private const val KEY_CUSTOM_KEY_BG = "custom_key_bg"
        private const val KEY_CUSTOM_TEXT = "custom_text"
        private const val KEY_CUSTOM_ACCENT = "custom_accent"
        private const val KEY_INSTALLED_LANGUAGES = "installed_languages"
        private const val KEY_INSTALLED_EMOJI_PACKS = "installed_emoji_packs"
        private const val KEY_CURRENT_LANGUAGE = "current_language"
        private const val KEY_NUMBER_ROW_ENABLED = "number_row_enabled"
        private const val KEY_GITHUB_REPO_OWNER = "github_repo_owner"
        private const val KEY_GITHUB_REPO_NAME = "github_repo_name"
        private const val KEY_GITHUB_REPO_BRANCH = "github_repo_branch"

        private const val KEY_AUTO_DELETE_CLIPBOARD = "clipboard_auto_delete_enabled"
        private const val KEY_CLIPBOARD_RETENTION_DAYS = "clipboard_retention_days"
        private const val KEY_CLIPBOARD_SYNC_ENABLED = "clipboard_sync_enabled"
        private const val KEY_CLIPBOARD_SYNC_IMAGES = "clipboard_sync_images"
        private const val KEY_LOCAL_DEVICE_ID = "local_device_id"
        private const val KEY_LOCAL_DEVICE_NAME = "local_device_name"
        private const val KEY_LOCAL_SHARED_SECRET = "local_shared_secret"
        private const val KEY_PERSISTENT_SYNC_SERVICE = "persistent_sync_service"
        private const val KEY_TABLET_KEYBOARD_SCALE = "tablet_keyboard_scale"
        private const val KEY_ALLOW_SPLIT_MODE = "allow_split_mode"
        private const val KEY_ALLOW_HALF_MODE = "allow_half_mode"
        private const val KEY_TABLET_SPLIT_ENABLED = "tablet_split_enabled"
        private const val KEY_TABLET_HALF_SIZE_ENABLED = "tablet_half_size_enabled"
        private const val KEY_TABLET_HALF_SIDE = "tablet_half_side"
        private const val KEY_SPLIT_KEYBOARD_SIZE_PERCENT = "split_keyboard_size_percent"
        private const val KEY_HALF_KEYBOARD_SIZE_PERCENT = "half_keyboard_size_percent"
        private const val KEY_HIDE_ON_PHYSICAL_KEYBOARD = "hide_on_physical_keyboard"
        private const val KEY_BLUETOOTH_SYNC_ENABLED = "bluetooth_sync_enabled"
        private const val KEY_WIFI_SYNC_ENABLED = "wifi_sync_enabled"
        private const val KEY_CUSTOM_CATEGORIES = "custom_pinned_categories"

        const val DEFAULT_REPO_OWNER = "SavinduK"
        const val DEFAULT_REPO_NAME = "ScriptBoard"
        const val DEFAULT_REPO_BRANCH = "main"

        @Volatile
        private var instance: KeyboardPreferences? = null

        fun getInstance(context: Context): KeyboardPreferences {
            return instance ?: synchronized(this) {
                instance ?: KeyboardPreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
