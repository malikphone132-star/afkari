package com.afkari.app.ui.detail

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.afkari.app.AfkariApplication
import com.afkari.app.data.backup.BackupManager
import com.afkari.app.data.media.AudioPlaybackState
import com.afkari.app.data.media.AudioPlayerManager
import com.afkari.app.data.media.AudioRecorderManager
import com.afkari.app.data.media.MediaStorageManager
import com.afkari.app.data.media.RecordingState
import com.afkari.app.data.model.IdeaItemEntity
import com.afkari.app.data.model.IdeaWithItems
import com.afkari.app.data.repo.IdeaRepository
import com.afkari.app.reminder.ReminderHelper
import com.afkari.app.util.CrashLogger
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class IdeaDetailUiState(
    val ideaWithItems: IdeaWithItems? = null,
    val isOverdue: Boolean = false,
    val isLoading: Boolean = true,
    val isDeleted: Boolean = false
)

class IdeaDetailViewModel(
    private val ideaId: Long,
    private val app: AfkariApplication,
    private val repository: IdeaRepository,
    private val backupManager: BackupManager,
    val mediaStorage: MediaStorageManager,
    val audioPlayer: AudioPlayerManager,
    val audioRecorder: AudioRecorderManager
) : ViewModel() {

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    val playbackState: StateFlow<AudioPlaybackState> = audioPlayer.state
    val recordingState: StateFlow<RecordingState> = audioRecorder.state

    private var pendingCameraFile: File? = null

    private val errorHandler = CoroutineExceptionHandler { _, throwable ->
        CrashLogger.log(app, "IdeaDetailViewModel", throwable)
        viewModelScope.launch {
            _events.emit("حدث خطأ بسيط وتم حماية التطبيق من الانهيار.")
        }
    }

    val uiState: StateFlow<IdeaDetailUiState> = repository.observeIdea(ideaId)
        .map { data ->
            val threshold = app.preferences.reminderThresholdDays
            IdeaDetailUiState(
                ideaWithItems = data,
                isOverdue = data != null && ReminderHelper.isIdeaOverdue(data.idea, threshold),
                isLoading = false,
                isDeleted = data == null
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = IdeaDetailUiState()
        )

    fun renameIdea(newTitle: String) {
        viewModelScope.launch(errorHandler) {
            repository.renameIdea(ideaId, newTitle)
            _events.emit("تم تعديل اسم الفكرة")
        }
    }

    fun deleteIdea(onDeleted: () -> Unit) {
        viewModelScope.launch(errorHandler) {
            audioPlayer.stop()
            audioRecorder.cancelRecording()
            repository.deleteIdea(ideaId)
            com.afkari.app.widget.AfkariWidgetProvider.updateAllWidgets(app)
            onDeleted()
        }
    }

    fun dismissReminder() {
        viewModelScope.launch(errorHandler) {
            repository.dismissReminder(ideaId)
            com.afkari.app.widget.AfkariWidgetProvider.updateAllWidgets(app)
            _events.emit("تم تجاهل التنبيه لهذه الفكرة")
        }
    }

    fun markReviewed() {
        viewModelScope.launch(errorHandler) {
            repository.markReviewed(ideaId)
            com.afkari.app.widget.AfkariWidgetProvider.updateAllWidgets(app)
            _events.emit("تم تحديث تاريخ مراجعة الفكرة")
        }
    }

    fun togglePin(currentlyPinned: Boolean) {
        viewModelScope.launch(errorHandler) {
            repository.setPinned(ideaId, !currentlyPinned)
            _events.emit(if (!currentlyPinned) "تم تثبيت الفكرة" else "تم إلغاء التثبيت")
        }
    }

    fun addTextNote(text: String) {
        viewModelScope.launch(errorHandler) {
            val id = repository.addTextItem(ideaId, text)
            if (id < 0L) {
                _events.emit("اكتب نص الملاحظة أولاً")
            }
        }
    }

    fun updateTextNote(itemId: Long, text: String) {
        viewModelScope.launch(errorHandler) {
            repository.updateTextItem(ideaId, itemId, text)
            _events.emit("تم حفظ التعديل")
        }
    }

    fun renameItem(itemId: Long, newName: String) {
        viewModelScope.launch(errorHandler) {
            repository.renameItem(ideaId, itemId, newName)
            _events.emit("تم تعديل التسمية")
        }
    }

    fun deleteItem(item: IdeaItemEntity) {
        viewModelScope.launch(errorHandler) {
            audioPlayer.stopIfPlaying(item.id)
            repository.deleteItem(item)
            _events.emit("تم الحذف")
        }
    }

    fun prepareCameraCapture(): Uri? {
        return runCatching {
            val (file, uri) = mediaStorage.createCameraTempFile()
            pendingCameraFile = file
            uri
        }.getOrElse {
            CrashLogger.log(app, "PrepareCamera", it)
            viewModelScope.launch { _events.emit("تعذّر تجهيز الكاميرا") }
            null
        }
    }

    fun onCameraCaptureResult(success: Boolean) {
        val file = pendingCameraFile
        pendingCameraFile = null
        if (!success || file == null) {
            runCatching { file?.delete() }
            return
        }
        viewModelScope.launch(errorHandler) {
            repository.addImageFromCameraFile(ideaId, file)
                .onSuccess { _events.emit("تم حفظ الصورة داخل الفكرة") }
                .onFailure { err ->
                    CrashLogger.log(app, "CameraImport", err)
                    _events.emit(err.message ?: "تعذّر حفظ الصورة")
                }
        }
    }

    fun onGalleryImagePicked(uri: Uri) {
        viewModelScope.launch(errorHandler) {
            repository.addImageFromUri(ideaId, uri)
                .onSuccess { _events.emit("تمت إضافة الصورة بنجاح") }
                .onFailure { err ->
                    CrashLogger.log(app, "GalleryImport", err)
                    _events.emit(err.message ?: "تعذّر إضافة الصورة")
                }
        }
    }

    fun onFilePicked(uri: Uri) {
        viewModelScope.launch(errorHandler) {
            repository.addFileFromUri(ideaId, uri)
                .onSuccess { _events.emit("تم إرفاق الملف محلياً") }
                .onFailure { err ->
                    CrashLogger.log(app, "FileImport", err)
                    _events.emit(err.message ?: "تعذّر إرفاق الملف")
                }
        }
    }

    fun startRecording() {
        audioPlayer.stop()
        audioRecorder.startRecording(ideaId)
            .onFailure { err ->
                CrashLogger.log(app, "StartRecording", err)
                viewModelScope.launch {
                    _events.emit(err.message ?: "تعذّر بدء التسجيل")
                }
            }
    }

    fun stopAndSaveRecording() {
        audioRecorder.stopRecording()
            .onSuccess { (file, elapsedMs) ->
                viewModelScope.launch(errorHandler) {
                    repository.addAudioFromFile(ideaId, file, elapsedMs)
                        .onSuccess { _events.emit("تم حفظ التسجيل الصوتي") }
                        .onFailure { err ->
                            CrashLogger.log(app, "SaveAudio", err)
                            _events.emit(err.message ?: "تعذّر حفظ التسجيل")
                        }
                }
            }
            .onFailure { err ->
                viewModelScope.launch {
                    _events.emit(err.message ?: "لم يتم حفظ التسجيل")
                }
            }
    }

    fun cancelRecording() {
        audioRecorder.cancelRecording()
    }

    fun toggleAudio(item: IdeaItemEntity) {
        audioPlayer.togglePlayback(item.id, item.filePath, item.durationMs)
    }

    fun seekAudio(itemId: Long, positionMs: Long) {
        audioPlayer.seekTo(itemId, positionMs)
    }

    fun formatIdeaShareText(): String {
        val current = uiState.value.ideaWithItems ?: return ""
        return backupManager.formatIdeaAsText(current)
    }

    fun exportIdeaText(destinationUri: Uri) {
        val current = uiState.value.ideaWithItems ?: return
        viewModelScope.launch(errorHandler) {
            backupManager.exportIdeaTextToUri(current, destinationUri)
                .onSuccess { _events.emit("تم تصدير الملخص النصي بنجاح") }
                .onFailure { err ->
                    CrashLogger.log(app, "ExportIdeaText", err)
                    _events.emit(err.message ?: "تعذّر تصدير الفكرة")
                }
        }
    }

    fun exportIdeaToFolder(treeUri: Uri) {
        val current = uiState.value.ideaWithItems ?: return
        viewModelScope.launch(errorHandler) {
            backupManager.exportIdeaToFolder(current, treeUri)
                .onSuccess { count ->
                    _events.emit("تم تصدير $count عنصر داخل مجلد \"${current.idea.title}\" كل عنصر بصيغته الأصلية")
                }
                .onFailure { err ->
                    CrashLogger.log(app, "ExportIdeaFolder", err)
                    _events.emit(err.message ?: "تعذّر التصدير إلى المجلد المحدد")
                }
        }
    }

    fun prepareSingleMediaShare(item: IdeaItemEntity, onReady: (Uri, String, String) -> Unit) {
        val fallbackExt = when (item.type) {
            com.afkari.app.data.model.IdeaItemType.IMAGE -> "jpg"
            com.afkari.app.data.model.IdeaItemType.AUDIO -> "m4a"
            else -> "bin"
        }
        val fallbackLabel = when (item.type) {
            com.afkari.app.data.model.IdeaItemType.IMAGE -> "صورة_مرفقة"
            com.afkari.app.data.model.IdeaItemType.AUDIO -> "تسجيل_صوتي"
            else -> "ملف_مرفق"
        }
        val defaultMime = when (item.type) {
            com.afkari.app.data.model.IdeaItemType.IMAGE -> "image/jpeg"
            com.afkari.app.data.model.IdeaItemType.AUDIO -> "audio/mp4"
            else -> "application/octet-stream"
        }
        viewModelScope.launch(errorHandler) {
            val desiredName = item.displayName?.takeIf { it.isNotBlank() } ?: fallbackLabel
            val prepared = mediaStorage.prepareShareableFile(
                filePath = item.filePath,
                desiredName = desiredName,
                mimeType = item.mimeType ?: defaultMime,
                fallbackExt = fallbackExt
            )
            if (prepared != null) {
                onReady(prepared.first, prepared.second, desiredName)
            } else {
                _events.emit("تعذّر تجهيز الملف للمشاركة")
            }
        }
    }

    fun prepareAllItemsShare(onReady: (ArrayList<Uri>, String, String) -> Unit) {
        val current = uiState.value.ideaWithItems ?: return
        viewModelScope.launch(errorHandler) {
            backupManager.buildIdeaMultiShareBundle(current)
                .onSuccess { bundle ->
                    onReady(bundle.uris, bundle.mimeType, current.idea.title)
                }
                .onFailure { err ->
                    CrashLogger.log(app, "MultiShare", err)
                    _events.emit(err.message ?: "تعذّر تجهيز الملفات للمشاركة")
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (audioRecorder.state.value.targetIdeaId == ideaId) {
            audioRecorder.cancelRecording()
        }
        audioPlayer.stop()
    }

    class Factory(
        private val ideaId: Long,
        private val app: AfkariApplication
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return IdeaDetailViewModel(
                ideaId = ideaId,
                app = app,
                repository = app.repository,
                backupManager = app.backupManager,
                mediaStorage = app.mediaStorage,
                audioPlayer = app.audioPlayer,
                audioRecorder = app.audioRecorder
            ) as T
        }
    }
}
