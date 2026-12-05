package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.SnippetEntity
import com.example.data.SnippetRepository
import com.example.data.WordSuggestionManager
import com.example.ui.keyboard.model.KeyAction
import com.example.ui.keyboard.model.KeyboardColors
import com.example.ui.keyboard.model.KeyboardThemeType
import com.example.ui.keyboard.model.KeyboardThemes
import com.example.ui.keyboard.util.KeyboardPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.SetOptions

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SnippetRepository = SnippetRepository(AppDatabase.getDatabase(application).snippetDao())
    private val clipboardManager = application.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val keyboardPrefs = KeyboardPreferences.getInstance(application)

    val allSnippets: StateFlow<List<SnippetEntity>> = repository.allSnippets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pinnedSnippets: StateFlow<List<SnippetEntity>> = repository.pinnedSnippets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historySnippets: StateFlow<List<SnippetEntity>> = repository.historySnippets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val wordSuggestionManager = WordSuggestionManager(
        wordFrequencyDao = AppDatabase.getDatabase(application).wordFrequencyDao(),
        bigramFrequencyDao = AppDatabase.getDatabase(application).bigramFrequencyDao(),
        correctionPairDao = AppDatabase.getDatabase(application).correctionPairDao(),
        translitChoiceDao = AppDatabase.getDatabase(application).translitChoiceDao(),
        dictionaryRepo = com.example.data.DictionaryRepository.getInstance(application)
    )
    val syncManager = com.example.sync.ClipboardSyncManager.getInstance(application)
    val authManager = syncManager.authManager
    val currentUser = authManager.currentUser
    val isCloudConnected = syncManager.isCloudConnected
    val tabletKeyboardScale = keyboardPrefs.tabletKeyboardScale

    val pairedDevices: StateFlow<List<com.example.data.ConnectedDeviceEntity>> = syncManager.connectedDeviceDao.getAllDevices()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncActivityLog = syncManager.syncActivityLog
    val autoDeleteClipboardEnabled = keyboardPrefs.autoDeleteClipboardEnabled
    val clipboardRetentionDays = keyboardPrefs.clipboardRetentionDays
    val clipboardSyncEnabled = keyboardPrefs.clipboardSyncEnabled
    val clipboardSyncImages = keyboardPrefs.clipboardSyncImages
    val persistentSyncServiceEnabled = keyboardPrefs.persistentSyncServiceEnabled
    val localDeviceName = keyboardPrefs.localDeviceName
    val hideOnPhysicalKeyboard = keyboardPrefs.hideOnPhysicalKeyboard
    val autoCapitalizationEnabled = keyboardPrefs.autoCapitalizationEnabled
    val customCategories: StateFlow<Set<String>> = keyboardPrefs.customCategories

    init {
        viewModelScope.launch {
            // Deduplicate duplicate entries from clipboard history
            repository.deleteDuplicateHistoryEntries()
            // Remove model shortcuts suggested by the app
            repository.deleteModelShortcuts()
            // Auto-purge expired history on startup if enabled
            if (keyboardPrefs.autoDeleteClipboardEnabled.value) {
                repository.purgeExpiredHistory(keyboardPrefs.clipboardRetentionDays.value)
            }
        }

        try {
            clipboardManager.addPrimaryClipChangedListener {
                try {
                    val clip = clipboardManager.primaryClip
                    if (clip != null && clip.itemCount > 0) {
                        val item = clip.getItemAt(0)
                        val uri = item.uri
                        val isImageClip = uri != null && (
                            clip.description.hasMimeType("image/*") ||
                                getApplication<Application>().contentResolver.getType(uri)?.startsWith("image/") == true
                            )
                        if (isImageClip) {
                            val uriStr = uri.toString()
                            if (!com.example.data.ClipboardImageHelper.wasRecentlyCopiedInternally(uriStr)) {
                                viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                                    val persistentPath = com.example.data.ClipboardImageHelper.persistImageLocally(getApplication(), uriStr)
                                    if (persistentPath.isNotBlank()) {
                                        val resolvedMime = clip.description.getMimeType(0)?.takeIf { it.startsWith("image/") && it != "image/*" }
                                            ?: getApplication<Application>().contentResolver.getType(uri)?.takeIf { it.startsWith("image/") }
                                            ?: "image/*"
                                        val id = repository.saveImageToClipboard(persistentPath, mimeType = resolvedMime)
                                        val entity = SnippetEntity(
                                            id = id,
                                            title = "Image Clip",
                                            content = persistentPath,
                                            isPinned = false,
                                            category = "Images",
                                            imageUri = persistentPath,
                                            isImage = true,
                                            mimeType = resolvedMime
                                        )
                                        syncManager.broadcastSnippet(entity)
                                    }
                                }
                            }
                        } else {
                            val text = item.text?.toString()
                            if (!text.isNullOrBlank() && !syncManager.isContentRecentlySynced(text)) {
                                viewModelScope.launch {
                                    val saved = repository.saveToClipboardHistory(text)
                                    if (saved != null) {
                                        syncManager.broadcastSnippet(saved)
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {}
            }
        } catch (_: Exception) {}
    }

    private val _editorValue = MutableStateFlow(
        TextFieldValue(
            text = "Welcome to KeyPro Keyboard! 🚀\n" +
                    "Try the Gboard standard layout below.\n" +
                    "Tap [PC Keys] to access ESC, TAB, CTRL, ALT, and Arrow keys.",
            selection = TextRange(0)
        )
    )
    val editorValue: StateFlow<TextFieldValue> = _editorValue.asStateFlow()

    private val undoStack = mutableListOf<TextFieldValue>()
    private val redoStack = mutableListOf<TextFieldValue>()

    val themeType: StateFlow<KeyboardThemeType> = keyboardPrefs.themeType
    val isLaptopBarVisible: StateFlow<Boolean> = keyboardPrefs.laptopBarVisible
    val isSoundEnabled: StateFlow<Boolean> = keyboardPrefs.soundEnabled
    val isHapticEnabled: StateFlow<Boolean> = keyboardPrefs.hapticEnabled
    val isHoldForSymbolsEnabled: StateFlow<Boolean> = keyboardPrefs.holdForSymbolsEnabled
    val isAutoSuggestEnabled: StateFlow<Boolean> = keyboardPrefs.autoSuggestEnabled
    val keyFontSize: StateFlow<Float> = keyboardPrefs.keyFontSize
    val altKeyFontSize: StateFlow<Float> = keyboardPrefs.altKeyFontSize

    val currentColors: KeyboardColors
        get() = if (themeType.value == KeyboardThemeType.CUSTOM) {
            keyboardPrefs.getCustomKeyboardColors()
        } else {
            KeyboardThemes.getTheme(themeType.value)
        }

    private val _lastActionStatus = MutableStateFlow<String?>("Ready • Tap any key to test")
    val lastActionStatus: StateFlow<String?> = _lastActionStatus.asStateFlow()

    fun updateEditorValue(value: TextFieldValue) {
        _editorValue.value = value
    }

    fun setTheme(type: KeyboardThemeType) {
        keyboardPrefs.setThemeType(type)
        _lastActionStatus.value = "Theme changed to ${type.displayName}"
    }

    fun toggleLaptopBar(visible: Boolean? = null) {
        val next = visible ?: !isLaptopBarVisible.value
        keyboardPrefs.setLaptopBarVisible(next)
        _lastActionStatus.value = if (next) "Laptop Keys Bar: Visible" else "Laptop Keys Bar: Hidden"
    }

    fun toggleSound(enabled: Boolean) {
        keyboardPrefs.setSoundEnabled(enabled)
        _lastActionStatus.value = if (enabled) "Typing sound: ON" else "Typing sound: OFF"
    }

    fun toggleHaptic(enabled: Boolean) {
        keyboardPrefs.setHapticEnabled(enabled)
        _lastActionStatus.value = if (enabled) "Haptic vibration: ON" else "Haptic vibration: OFF"
    }

    fun setHoldForSymbolsEnabled(enabled: Boolean) {
        keyboardPrefs.setHoldForSymbolsEnabled(enabled)
        _lastActionStatus.value = if (enabled) "Hold key for symbols: ON" else "Hold key for symbols: OFF"
    }

    fun setAutoSuggestEnabled(enabled: Boolean) {
        keyboardPrefs.setAutoSuggestEnabled(enabled)
        _lastActionStatus.value = if (enabled) "Auto-suggest: ON" else "Auto-suggest: OFF"
    }

    fun setKeyFontSize(size: Float) {
        keyboardPrefs.setKeyFontSize(size)
        _lastActionStatus.value = "Key font size: ${size.toInt()}sp"
    }

    fun setAltKeyFontSize(size: Float) {
        keyboardPrefs.setAltKeyFontSize(size)
        _lastActionStatus.value = "Alt symbol size: ${size.toInt()}sp"
    }

    fun saveImageSnippet(uri: String, title: String? = null, isPinned: Boolean = false) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val persistentPath = com.example.data.ClipboardImageHelper.persistImageLocally(getApplication(), uri)
            if (persistentPath.isNotBlank()) {
                repository.saveImageToClipboard(persistentPath, title, isPinned)
                _lastActionStatus.value = "Image saved to clipboard"
            }
        }
    }

    fun setSoundEnabled(enabled: Boolean) = toggleSound(enabled)
    fun setHapticEnabled(enabled: Boolean) = toggleHaptic(enabled)
    fun setLaptopBarVisible(visible: Boolean) = toggleLaptopBar(visible)

    fun toggleSnippetPin(snippet: SnippetEntity) = togglePin(snippet)
    fun insertSnippet(title: String, content: String, isPinned: Boolean, category: String, shortcut: String = "") =
        saveSnippet(title, content, isPinned, category, shortcut)
    fun handleKeyAction(action: KeyAction) = handleKeyboardAction(action)

    fun clearEditor() {
        saveUndoState()
        _editorValue.value = TextFieldValue("", TextRange.Zero)
        _lastActionStatus.value = "Document cleared"
    }

    private fun saveUndoState() {
        if (undoStack.size > 50) {
            undoStack.removeAt(0)
        }
        undoStack.add(_editorValue.value)
        redoStack.clear()
    }

    fun handleKeyboardAction(action: KeyAction) {
        when (action) {
            is KeyAction.InsertText -> insertText(action.text)
            is KeyAction.Space -> {
                val current = _editorValue.value
                val before = current.text.substring(0, current.selection.min)
                val lastWord = before.split(Regex("\\s+")).lastOrNull()?.trim() ?: ""
                if (lastWord.isNotBlank()) {
                    viewModelScope.launch {
                        wordSuggestionManager.recordWordUsed(lastWord)
                    }
                }
                insertText(" ")
            }
            is KeyAction.Backspace -> backspace()
            is KeyAction.DeleteForward -> deleteForward()
            is KeyAction.Enter -> {
                val current = _editorValue.value
                val before = current.text.substring(0, current.selection.min)
                val lastWord = before.split(Regex("\\s+")).lastOrNull()?.trim() ?: ""
                if (lastWord.isNotBlank()) {
                    viewModelScope.launch {
                        wordSuggestionManager.recordWordUsed(lastWord)
                    }
                }
                insertText("\n")
            }
            is KeyAction.Tab -> insertTab()
            is KeyAction.Escape -> {
                val current = _editorValue.value
                _editorValue.value = current.copy(selection = TextRange(current.selection.end))
                _lastActionStatus.value = "ESC pressed (selection cleared)"
            }
            is KeyAction.CursorLeft -> moveCursorLeft()
            is KeyAction.CursorRight -> moveCursorRight()
            is KeyAction.CursorUp -> moveCursorUp()
            is KeyAction.CursorDown -> moveCursorDown()
            is KeyAction.Home -> moveCursorHome()
            is KeyAction.End -> moveCursorEnd()
            is KeyAction.PageUp -> moveCursorPageUp()
            is KeyAction.PageDown -> moveCursorPageDown()
            is KeyAction.SelectAll -> selectAll()
            is KeyAction.Copy -> copyText()
            is KeyAction.Cut -> cutText()
            is KeyAction.Paste -> pasteText()
            is KeyAction.Undo -> undo()
            is KeyAction.Redo -> redo()
            is KeyAction.ApplySuggestion -> {
                applySuggestion(action.typedWord, action.suggestedWord)
            }
            is KeyAction.ExpandShortcut -> {
                insertText(action.fullContent)
                _lastActionStatus.value = "Expanded phrase: ${action.shortcutText}"
            }
            is KeyAction.FunctionKey -> {
                _lastActionStatus.value = "F${action.fNumber} executed"
            }
            is KeyAction.InsertSticker -> {
                insertText(" [Sticker: ${action.name}] ")
                _lastActionStatus.value = "Sticker inserted: ${action.name}"
            }
            is KeyAction.InsertSinhalaPillam -> {
                val current = _editorValue.value
                val text = current.text
                val cursor = current.selection.min
                if (cursor > 0 && isSinhalaConsonant(text[cursor - 1])) {
                    insertText(action.modifier)
                } else {
                    insertText(action.baseWithPillam)
                }
            }
            is KeyAction.SwitchLanguage -> {
                val nextLang = keyboardPrefs.cycleLanguage()
                val langName = when (nextLang) {
                    "si" -> "සිංහල (Wijesekara)"
                    "si-trans" -> "සිංහල (English ➔ Sinhala)"
                    else -> "English"
                }
                _lastActionStatus.value = "Language: $langName"
            }
            else -> {}
        }
    }

    private fun isSinhalaConsonant(c: Char): Boolean {
        return c in '\u0D9A'..'\u0DC6'
    }

    private fun insertText(text: String) {
        saveUndoState()
        val current = _editorValue.value
        val originalText = current.text
        val selStart = current.selection.min
        val selEnd = current.selection.max

        val newText = originalText.substring(0, selStart) + text + originalText.substring(selEnd)
        val newCursor = selStart + text.length
        _editorValue.value = TextFieldValue(newText, TextRange(newCursor))
        _lastActionStatus.value = "Typed: \"$text\""
    }

    private fun applySuggestion(typedWord: String, suggestedWord: String) {
        saveUndoState()
        val current = _editorValue.value
        val text = current.text
        val selStart = current.selection.min
        val prefixLen = typedWord.length
        val replaceStart = (selStart - prefixLen).coerceAtLeast(0)
        val newText = text.substring(0, replaceStart) + suggestedWord + " " + text.substring(selStart)
        val newCursor = replaceStart + suggestedWord.length + 1
        _editorValue.value = TextFieldValue(newText, TextRange(newCursor))
        _lastActionStatus.value = "Suggested word applied: \"$suggestedWord\""
        viewModelScope.launch {
            wordSuggestionManager.recordWordUsed(suggestedWord)
        }
    }

    private fun insertTab() {
        saveUndoState()
        val current = _editorValue.value
        val tabSpaces = "    "
        val originalText = current.text
        val selStart = current.selection.min
        val selEnd = current.selection.max

        val newText = originalText.substring(0, selStart) + tabSpaces + originalText.substring(selEnd)
        val newCursor = selStart + tabSpaces.length
        _editorValue.value = TextFieldValue(newText, TextRange(newCursor))
        _lastActionStatus.value = "TAB (↹) 4-space indent inserted"
    }

    private fun backspace() {
        val current = _editorValue.value
        val originalText = current.text
        val selStart = current.selection.min
        val selEnd = current.selection.max

        if (selStart != selEnd) {
            saveUndoState()
            val newText = originalText.substring(0, selStart) + originalText.substring(selEnd)
            _editorValue.value = TextFieldValue(newText, TextRange(selStart))
        } else if (selStart > 0) {
            saveUndoState()
            val newText = originalText.substring(0, selStart - 1) + originalText.substring(selStart)
            _editorValue.value = TextFieldValue(newText, TextRange(selStart - 1))
        }
    }

    private fun deleteForward() {
        val current = _editorValue.value
        val originalText = current.text
        val selStart = current.selection.min
        val selEnd = current.selection.max

        if (selStart != selEnd) {
            saveUndoState()
            val newText = originalText.substring(0, selStart) + originalText.substring(selEnd)
            _editorValue.value = TextFieldValue(newText, TextRange(selStart))
        } else if (selStart < originalText.length) {
            saveUndoState()
            val newText = originalText.substring(0, selStart) + originalText.substring(selStart + 1)
            _editorValue.value = TextFieldValue(newText, TextRange(selStart))
            _lastActionStatus.value = "DEL (Forward delete)"
        }
    }

    private fun moveCursorLeft() {
        val current = _editorValue.value
        val newPos = (current.selection.min - 1).coerceAtLeast(0)
        _editorValue.value = current.copy(selection = TextRange(newPos))
        _lastActionStatus.value = "Cursor Left ← (Index $newPos)"
    }

    private fun moveCursorRight() {
        val current = _editorValue.value
        val newPos = (current.selection.max + 1).coerceAtMost(current.text.length)
        _editorValue.value = current.copy(selection = TextRange(newPos))
        _lastActionStatus.value = "Cursor Right → (Index $newPos)"
    }

    private fun moveCursorUp() {
        val current = _editorValue.value
        val lines = current.text.split("\n")
        var charCount = 0
        var currentLineIndex = 0
        var colInLine = 0

        for (i in lines.indices) {
            val lineLen = lines[i].length + 1
            if (current.selection.start in charCount until (charCount + lineLen)) {
                currentLineIndex = i
                colInLine = current.selection.start - charCount
                break
            }
            charCount += lineLen
        }

        if (currentLineIndex > 0) {
            val prevLineLen = lines[currentLineIndex - 1].length
            val targetCol = colInLine.coerceAtMost(prevLineLen)
            var targetCharIndex = 0
            for (i in 0 until currentLineIndex - 1) {
                targetCharIndex += lines[i].length + 1
            }
            targetCharIndex += targetCol
            _editorValue.value = current.copy(selection = TextRange(targetCharIndex))
            _lastActionStatus.value = "Cursor Up ↑"
        }
    }

    private fun moveCursorDown() {
        val current = _editorValue.value
        val lines = current.text.split("\n")
        var charCount = 0
        var currentLineIndex = 0
        var colInLine = 0

        for (i in lines.indices) {
            val lineLen = lines[i].length + 1
            if (current.selection.start in charCount until (charCount + lineLen)) {
                currentLineIndex = i
                colInLine = current.selection.start - charCount
                break
            }
            charCount += lineLen
        }

        if (currentLineIndex < lines.size - 1) {
            val nextLineLen = lines[currentLineIndex + 1].length
            val targetCol = colInLine.coerceAtMost(nextLineLen)
            var targetCharIndex = 0
            for (i in 0..currentLineIndex) {
                targetCharIndex += lines[i].length + 1
            }
            targetCharIndex += targetCol
            _editorValue.value = current.copy(selection = TextRange(targetCharIndex))
            _lastActionStatus.value = "Cursor Down ↓"
        }
    }

    private fun moveCursorHome() {
        val current = _editorValue.value
        val text = current.text
        val pos = current.selection.start
        val lineStart = text.lastIndexOf('\n', (pos - 1).coerceAtLeast(0))
        val newPos = if (lineStart == -1) 0 else lineStart + 1
        _editorValue.value = current.copy(selection = TextRange(newPos))
        _lastActionStatus.value = "HOME: Moved to line start"
    }

    private fun moveCursorEnd() {
        val current = _editorValue.value
        val text = current.text
        val pos = current.selection.start
        val lineEnd = text.indexOf('\n', pos)
        val newPos = if (lineEnd == -1) text.length else lineEnd
        _editorValue.value = current.copy(selection = TextRange(newPos))
        _lastActionStatus.value = "END: Moved to line end"
    }

    private fun moveCursorPageUp() {
        repeat(5) { moveCursorUp() }
        _lastActionStatus.value = "PGUP: Jumped up"
    }

    private fun moveCursorPageDown() {
        repeat(5) { moveCursorDown() }
        _lastActionStatus.value = "PGDN: Jumped down"
    }

    private fun selectAll() {
        val current = _editorValue.value
        _editorValue.value = current.copy(selection = TextRange(0, current.text.length))
        _lastActionStatus.value = "CTRL+A: All selected (${current.text.length} chars)"
    }

    private fun copyText() {
        val current = _editorValue.value
        val selectedText = if (current.selection.min != current.selection.max) {
            current.text.substring(current.selection.min, current.selection.max)
        } else {
            current.text
        }
        if (selectedText.isNotEmpty()) {
            val clip = ClipData.newPlainText("KeyPro Text", selectedText)
            clipboardManager.setPrimaryClip(clip)
            viewModelScope.launch {
                repository.saveToClipboardHistory(selectedText)
            }
            _lastActionStatus.value = "Copied to clipboard: \"${selectedText.take(20)}\""
        }
    }

    private fun cutText() {
        val current = _editorValue.value
        if (current.selection.min != current.selection.max) {
            saveUndoState()
            val selectedText = current.text.substring(current.selection.min, current.selection.max)
            val clip = ClipData.newPlainText("KeyPro Text", selectedText)
            clipboardManager.setPrimaryClip(clip)
            viewModelScope.launch {
                repository.saveToClipboardHistory(selectedText)
            }
            val newText = current.text.substring(0, current.selection.min) + current.text.substring(current.selection.max)
            _editorValue.value = TextFieldValue(newText, TextRange(current.selection.min))
            _lastActionStatus.value = "Cut to clipboard"
        }
    }

    private fun pasteText() {
        val clip = clipboardManager.primaryClip
        if (clip != null && clip.itemCount > 0) {
            val text = clip.getItemAt(0).text?.toString() ?: ""
            if (text.isNotEmpty()) {
                insertText(text)
                _lastActionStatus.value = "Pasted: \"${text.take(20)}\""
            }
        }
    }

    private fun undo() {
        if (undoStack.isNotEmpty()) {
            val previous = undoStack.removeAt(undoStack.size - 1)
            redoStack.add(_editorValue.value)
            _editorValue.value = previous
            _lastActionStatus.value = "Undo (CTRL+Z)"
        } else {
            _lastActionStatus.value = "Nothing to undo"
        }
    }

    private fun redo() {
        if (redoStack.isNotEmpty()) {
            val next = redoStack.removeAt(redoStack.size - 1)
            undoStack.add(_editorValue.value)
            _editorValue.value = next
            _lastActionStatus.value = "Redo (CTRL+Y)"
        } else {
            _lastActionStatus.value = "Nothing to redo"
        }
    }

    fun togglePin(snippet: SnippetEntity) {
        viewModelScope.launch {
            val newPinned = repository.togglePin(snippet.id, snippet.isPinned)
            val updated = snippet.copy(isPinned = newPinned)
            // Broadcast pinned update to Firebase server so all keyboards under the same gmail sync it
            syncManager.broadcastSnippet(updated)
            _lastActionStatus.value = if (newPinned) "Pinned & synced: ${snippet.title}" else "Unpinned: ${snippet.title}"
        }
    }

    fun pinSnippetWithCategory(snippet: SnippetEntity, category: String) {
        viewModelScope.launch {
            val updated = snippet.copy(
                isPinned = true,
                category = category,
                timestamp = System.currentTimeMillis()
            )
            repository.updateSnippet(updated)
            syncManager.broadcastSnippet(updated)
            _lastActionStatus.value = "Pinned to '$category': ${snippet.title}"
        }
    }

    fun unpinSnippet(snippet: SnippetEntity) {
        viewModelScope.launch {
            val updated = snippet.copy(
                isPinned = false,
                timestamp = System.currentTimeMillis()
            )
            repository.updateSnippet(updated)
            syncManager.broadcastSnippet(updated)
            _lastActionStatus.value = "Unpinned: ${snippet.title}"
        }
    }

    fun addCustomCategory(category: String) {
        keyboardPrefs.addCustomCategory(category)
    }

    fun saveSnippet(title: String, content: String, isPinned: Boolean, category: String, shortcut: String = "") {
        viewModelScope.launch {
            val id = repository.insertSnippet(title, content, isPinned, category, shortcut)
            val entity = SnippetEntity(
                id = id,
                title = title,
                content = content,
                isPinned = isPinned,
                category = category,
                shortcut = shortcut,
                timestamp = System.currentTimeMillis()
            )
            // Save & sync pinned snippets to Firebase server
            if (isPinned) {
                syncManager.broadcastSnippet(entity)
            }
            _lastActionStatus.value = if (isPinned) "Pinned snippet saved & synced to Google Cloud" else "Snippet saved: $title"
        }
    }

    fun deleteSnippet(id: Long) {
        viewModelScope.launch {
            repository.deleteSnippet(id)
            _lastActionStatus.value = "Snippet deleted"
        }
    }

    fun removeDuplicateHistoryNow(onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = repository.deleteDuplicateHistoryEntries()
            _lastActionStatus.value = if (deleted > 0) "Removed $deleted duplicate copies from history" else "No duplicate clips found"
            onComplete(deleted)
        }
    }

    fun clearUnpinnedHistory() {
        viewModelScope.launch {
            repository.clearUnpinned()
            _lastActionStatus.value = "Cleared clipboard history"
        }
    }

    fun setAutoDeleteClipboard(enabled: Boolean) {
        keyboardPrefs.setAutoDeleteClipboardEnabled(enabled)
        if (enabled) {
            viewModelScope.launch {
                val purgedCount = repository.purgeExpiredHistory(keyboardPrefs.clipboardRetentionDays.value)
                _lastActionStatus.value = "Auto-delete enabled (${keyboardPrefs.clipboardRetentionDays.value} days). Cleaned $purgedCount items."
            }
        } else {
            _lastActionStatus.value = "Auto-delete disabled"
        }
    }

    fun setClipboardRetention(days: Int) {
        keyboardPrefs.setClipboardRetentionDays(days)
        if (keyboardPrefs.autoDeleteClipboardEnabled.value) {
            viewModelScope.launch {
                val purgedCount = repository.purgeExpiredHistory(days)
                _lastActionStatus.value = "Retention set to $days days. Cleaned $purgedCount items."
            }
        } else {
            _lastActionStatus.value = "Retention set to $days days"
        }
    }

    fun purgeExpiredHistoryNow(onComplete: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val count = repository.purgeExpiredHistory(keyboardPrefs.clipboardRetentionDays.value)
            _lastActionStatus.value = "Cleaned $count expired history items."
            onComplete(count)
        }
    }

    fun setClipboardSync(enabled: Boolean) {
        keyboardPrefs.setClipboardSyncEnabled(enabled)
        _lastActionStatus.value = if (enabled) "Clipboard sync enabled" else "Clipboard sync disabled"
    }

    fun setClipboardSyncImages(enabled: Boolean) {
        keyboardPrefs.setClipboardSyncImages(enabled)
        _lastActionStatus.value = if (enabled) "Image syncing enabled" else "Image syncing disabled"
    }

    fun setDeviceName(name: String) {
        keyboardPrefs.setLocalDeviceName(name)
        _lastActionStatus.value = "Device name updated: $name"
    }

    fun setPersistentSyncService(enabled: Boolean) {
        keyboardPrefs.setPersistentSyncServiceEnabled(enabled)
        val app = getApplication<android.app.Application>()
        if (enabled) {
            com.example.sync.ClipboardSyncForegroundService.start(app)
            _lastActionStatus.value = "Persistent background sync service enabled"
        } else {
            com.example.sync.ClipboardSyncForegroundService.stop(app)
            _lastActionStatus.value = "Persistent background sync service stopped"
        }
    }

    fun setTabletKeyboardScale(scale: Float) {
        keyboardPrefs.setTabletKeyboardScale(scale)
        _lastActionStatus.value = "Tablet keyboard scale set to ${(scale * 100).toInt()}%"
    }

    fun setHideOnPhysicalKeyboard(enabled: Boolean) {
        keyboardPrefs.setHideOnPhysicalKeyboard(enabled)
        _lastActionStatus.value = if (enabled) "Hide on physical keyboard: ON" else "Hide on physical keyboard: OFF"
    }


    fun setAutoCapitalizationEnabled(enabled: Boolean) {
        keyboardPrefs.setAutoCapitalizationEnabled(enabled)
        _lastActionStatus.value = if (enabled) "Auto-capitalization: ON" else "Auto-capitalization: OFF"
    }

    fun signInWithGoogle(
        activity: android.app.Activity,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        authManager.signInWithGoogle(
            activity = activity,
            onSuccess = { user ->
                _lastActionStatus.value = "Signed in as ${user.email ?: user.uid}"
                onSuccess()
            },
            onError = { err ->
                _lastActionStatus.value = "Sign in error: $err"
                onError(err)
            }
        )
    }

    fun signOut(context: Context, onComplete: () -> Unit = {}) {
        authManager.signOut(context) {
            _lastActionStatus.value = "Signed out of Google account"
            onComplete()
        }
    }

    fun removeConnectedDevice(deviceId: String) {
        viewModelScope.launch {
            syncManager.connectedDeviceDao.deleteDevice(deviceId)
            syncManager.deleteDeviceFromServer(deviceId)
            _lastActionStatus.value = "Device removed"
        }
    }

    fun simulateTestDevicePairing() {
        viewModelScope.launch {
            syncManager.simulateTestDevicePairing()
            _lastActionStatus.value = "Simulated peer device paired & test clips synced!"
        }
    }

    fun sendTestBroadcast(text: String) {
        val snippet = SnippetEntity(
            title = "Cloud Test Clip",
            content = text,
            isPinned = false,
            category = "Synced",
            originDeviceId = keyboardPrefs.getLocalDeviceId()
        )
        syncManager.broadcastSnippet(snippet)
        _lastActionStatus.value = "Broadcasted clip to Firebase Cloud"
    }

    fun saveSettingsToCloud(
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val user = authManager.currentUser.value
        if (user == null) {
            val err = "Please sign in with your Google account first."
            _lastActionStatus.value = err
            onError(err)
            return
        }
        val app = getApplication<Application>()
        val dbId = try {
            app.getString(R.string.firestore_database_id)
        } catch (_: Exception) {
            ""
        }
        val db = if (dbId.isNotBlank()) FirebaseFirestore.getInstance(dbId) else FirebaseFirestore.getInstance()
        val data = HashMap(keyboardPrefs.exportSettingsMap())
        data["userId"] = user.uid
        data["updatedAt"] = FieldValue.serverTimestamp()

        db.collection("users").document(user.uid)
            .collection("settings").document("current")
            .set(data, SetOptions.merge())
            .addOnSuccessListener {
                _lastActionStatus.value = "Settings backed up to Google Cloud!"
                onSuccess()
            }
            .addOnFailureListener { e ->
                val err = e.message ?: "Failed to save settings to cloud"
                _lastActionStatus.value = "Cloud save failed: $err"
                onError(err)
            }
    }

    fun loadSettingsFromCloud(
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val user = authManager.currentUser.value
        if (user == null) {
            val err = "Please sign in with your Google account first."
            _lastActionStatus.value = err
            onError(err)
            return
        }
        val app = getApplication<Application>()
        val dbId = try {
            app.getString(R.string.firestore_database_id)
        } catch (_: Exception) {
            ""
        }
        val db = if (dbId.isNotBlank()) FirebaseFirestore.getInstance(dbId) else FirebaseFirestore.getInstance()

        db.collection("users").document(user.uid)
            .collection("settings").document("current")
            .get()
            .addOnSuccessListener { doc ->
                val data = doc.data
                if (doc.exists() && data != null) {
                    keyboardPrefs.importSettingsMap(data)
                    _lastActionStatus.value = "Settings restored from Google Cloud!"
                    onSuccess()
                } else {
                    val err = "No saved settings found in cloud for this account."
                    _lastActionStatus.value = err
                    onError(err)
                }
            }
            .addOnFailureListener { e ->
                val err = e.message ?: "Failed to load settings from cloud"
                _lastActionStatus.value = "Cloud restore failed: $err"
                onError(err)
            }
    }
}
