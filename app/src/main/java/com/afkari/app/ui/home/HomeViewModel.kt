package com.afkari.app.ui.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.afkari.app.AfkariApplication
import com.afkari.app.data.backup.BackupManager
import com.afkari.app.data.media.AudioPlaybackState
import com.afkari.app.data.media.AudioPlayerManager
import com.afkari.app.data.media.MediaStorageManager
import com.afkari.app.data.model.IdeaFilter
import com.afkari.app.data.model.IdeaSortOrder
import com.afkari.app.data.model.IdeaWithItems
import com.afkari.app.data.prefs.AppPreferences
import com.afkari.app.data.prefs.ThemeMode
import com.afkari.app.data.repo.IdeaRepository
import com.afkari.app.reminder.ReminderHelper
import com.afkari.app.util.CrashLogger
import com.afkari.app.widget.AfkariWidgetProvider
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val allIdeas: List<IdeaWithItems> = emptyList(),
    val filteredIdeas: List<IdeaWithItems> = emptyList(),
    val overdueIdeas: List<IdeaWithItems> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: IdeaFilter = IdeaFilter.ALL,
    val sortOrder: IdeaSortOrder = IdeaSortOrder.NEWEST,
    val reminderThresholdDays: Int = ReminderHelper.DEFAULT_THRESHOLD_DAYS,
    val notificationsEnabled: Boolean = true,
    val isLoading: Boolean = true,
    val bannerDismissedForSession: Boolean = false
)

class HomeViewModel(
    private val app: AfkariApplication,
    private val repository: IdeaRepository,
    private val preferences: AppPreferences,
    private val backupManager: BackupManager,
    val audioPlayer: AudioPlayerManager,
    val mediaStorage: MediaStorageManager
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(IdeaFilter.ALL)
    private val sortOrder = MutableStateFlow(preferences.sortOrder)
    private val thresholdDays = MutableStateFlow(preferences.reminderThresholdDays)
    private val notificationsEnabled = MutableStateFlow(preferences.notificationsEnabled)
    private val bannerDismissed = MutableStateFlow(false)

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    val playbackState: StateFlow<AudioPlaybackState> = audioPlayer.state
    val themeMode: StateFlow<ThemeMode> = app.themeMode

    private val errorHandler = CoroutineExceptionHandler { _, throwable ->
        CrashLogger.log(app, "HomeViewModel", throwable)
        viewModelScope.launch {
            _events.emit("حدث خطأ غير متوقع وتم حفظ التطبيق من الانهيار.")
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        combine(repository.observeAllIdeas(), searchQuery, selectedFilter) { ideas, query, filter ->
            Triple(ideas, query, filter)
        },
        combine(sortOrder, thresholdDays, notificationsEnabled, bannerDismissed) { sort, days, notif, dismissed ->
            listOf(sort, days, notif, dismissed)
        }
    ) { (ideas, query, filter), meta ->
        val sort = meta[0] as IdeaSortOrder
        val days = meta[1] as Int
        val notif = meta[2] as Boolean
        val dismissed = meta[3] as Boolean
        val now = System.currentTimeMillis()

        val overdue = ideas.filter { ReminderHelper.isIdeaOverdue(it.idea, days, now) }

        val byFilter = when (filter) {
            IdeaFilter.ALL -> ideas
            IdeaFilter.OVERDUE -> overdue
            IdeaFilter.WITH_AUDIO -> ideas.filter { it.audioCount > 0 }
            IdeaFilter.WITH_IMAGES -> ideas.filter { it.imageCount > 0 }
            IdeaFilter.WITH_FILES -> ideas.filter { it.fileCount > 0 }
        }

        val trimmed = query.trim()
        val byQuery = if (trimmed.isEmpty()) {
            byFilter
        } else {
            val lower = trimmed.lowercase()
            byFilter.filter { entry ->
                entry.idea.title.lowercase().contains(lower) ||
                    entry.items.any { item ->
                        item.content.lowercase().contains(lower) ||
                            (item.displayName?.lowercase()?.contains(lower) == true)
                    }
            }
        }

        val sorted = when (sort) {
            IdeaSortOrder.NEWEST -> byQuery.sortedWith(
                compareByDescending<IdeaWithItems> { it.idea.isPinned }
                    .thenByDescending { it.idea.updatedAt }
            )
            IdeaSortOrder.OLDEST -> byQuery.sortedWith(
                compareByDescending<IdeaWithItems> { it.idea.isPinned }
                    .thenBy { it.idea.updatedAt }
            )
            IdeaSortOrder.TITLE -> byQuery.sortedWith(
                compareByDescending<IdeaWithItems> { it.idea.isPinned }
                    .thenBy { it.idea.title.lowercase() }
            )
        }

        HomeUiState(
            allIdeas = ideas,
            filteredIdeas = sorted,
            overdueIdeas = overdue,
            searchQuery = query,
            selectedFilter = filter,
            sortOrder = sort,
            reminderThresholdDays = days,
            notificationsEnabled = notif,
            isLoading = false,
            bannerDismissedForSession = dismissed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    fun onSearchQueryChange(newQuery: String) {
        searchQuery.value = newQuery
    }

    fun selectFilter(filter: IdeaFilter) {
        selectedFilter.value = filter
    }

    fun cycleSortOrder() {
        val next = when (sortOrder.value) {
            IdeaSortOrder.NEWEST -> IdeaSortOrder.OLDEST
            IdeaSortOrder.OLDEST -> IdeaSortOrder.TITLE
            IdeaSortOrder.TITLE -> IdeaSortOrder.NEWEST
        }
        sortOrder.value = next
        preferences.sortOrder = next
    }

    fun setSortOrder(order: IdeaSortOrder) {
        sortOrder.value = order
        preferences.sortOrder = order
    }

    fun hideBannerForSession() {
        bannerDismissed.value = true
    }

    fun createIdea(title: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch(errorHandler) {
            val id = repository.createIdea(title)
            AfkariWidgetProvider.updateAllWidgets(app)
            onCreated(id)
        }
    }

    fun renameIdea(ideaId: Long, newTitle: String) {
        viewModelScope.launch(errorHandler) {
            repository.renameIdea(ideaId, newTitle)
            _events.emit("تم تعديل اسم الفكرة")
        }
    }

    fun deleteIdea(ideaId: Long) {
        viewModelScope.launch(errorHandler) {
            audioPlayer.stop()
            repository.deleteIdea(ideaId)
            AfkariWidgetProvider.updateAllWidgets(app)
            _events.emit("تم حذف الفكرة بنجاح")
        }
    }

    fun dismissReminder(ideaId: Long) {
        viewModelScope.launch(errorHandler) {
            repository.dismissReminder(ideaId)
            AfkariWidgetProvider.updateAllWidgets(app)
            _events.emit("تم تجاهل التنبيه لهذه الفكرة")
        }
    }

    fun markReviewed(ideaId: Long) {
        viewModelScope.launch(errorHandler) {
            repository.markReviewed(ideaId)
            AfkariWidgetProvider.updateAllWidgets(app)
            _events.emit("تم تسجيل مراجعة الفكرة")
        }
    }

    fun togglePin(ideaId: Long, currentlyPinned: Boolean) {
        viewModelScope.launch(errorHandler) {
            repository.setPinned(ideaId, !currentlyPinned)
            _events.emit(if (!currentlyPinned) "تم تثبيت الفكرة في الأعلى" else "تم إلغاء تثبيت الفكرة")
        }
    }

    fun setReminderThreshold(days: Int) {
        preferences.reminderThresholdDays = days
        thresholdDays.value = days
        bannerDismissed.value = false
        AfkariWidgetProvider.updateAllWidgets(app)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        preferences.notificationsEnabled = enabled
        notificationsEnabled.value = enabled
    }

    fun setThemeMode(mode: ThemeMode) {
        app.setThemeMode(mode)
    }

    fun toggleQuickTheme(isCurrentlyDark: Boolean) {
        app.setThemeMode(if (isCurrentlyDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    fun canPinWidget(): Boolean = AfkariWidgetProvider.canRequestPinWidget(app)

    fun requestPinWidget() {
        val requested = AfkariWidgetProvider.requestPinWidget(app)
        viewModelScope.launch {
            _events.emit(
                if (requested) "اتبع رسالة النظام لتثبيت الويدجت على الشاشة الرئيسية"
                else "يمكنك إضافة الويدجت بالضغط مطولاً على شاشة الجوال ثم اختيار الويدجتات ← أفكاري"
            )
        }
    }

    fun exportFullBackup(destinationUri: Uri) {
        viewModelScope.launch(errorHandler) {
            backupManager.exportFullBackupZip(destinationUri)
                .onSuccess { count ->
                    _events.emit("تم حفظ نسخة احتياطية لـ $count فكرة بنجاح")
                }
                .onFailure { err ->
                    CrashLogger.log(app, "ExportBackup", err)
                    _events.emit(err.message ?: "تعذّر حفظ النسخة الاحتياطية")
                }
        }
    }

    fun importFullBackup(sourceUri: Uri) {
        viewModelScope.launch(errorHandler) {
            backupManager.importFullBackupZip(sourceUri)
                .onSuccess { result ->
                    _events.emit("تمت استعادة ${result.importedIdeas} فكرة و${result.importedItems} عنصر بنجاح")
                }
                .onFailure { err ->
                    CrashLogger.log(app, "ImportBackup", err)
                    _events.emit(err.message ?: "تعذّر استعادة النسخة الاحتياطية")
                }
        }
    }

    fun toggleAudioPreview(itemId: Long, filePath: String?, durationMs: Long) {
        audioPlayer.togglePlayback(itemId, filePath, durationMs)
    }

    fun readCrashLog(): String = CrashLogger.readLog(app)

    fun clearCrashLog() {
        CrashLogger.clearLog(app)
        viewModelScope.launch { _events.emit("تم مسح سجل الأخطاء المحلي") }
    }

    class Factory(private val app: AfkariApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(
                app = app,
                repository = app.repository,
                preferences = app.preferences,
                backupManager = app.backupManager,
                audioPlayer = app.audioPlayer,
                mediaStorage = app.mediaStorage
            ) as T
        }
    }
}
