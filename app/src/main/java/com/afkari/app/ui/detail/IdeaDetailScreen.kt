package com.afkari.app.ui.detail

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.afkari.app.data.media.AudioPlaybackState
import com.afkari.app.data.media.MediaStorageManager
import com.afkari.app.data.media.RecordingState
import com.afkari.app.data.model.IdeaItemEntity
import com.afkari.app.data.model.IdeaItemType
import com.afkari.app.reminder.ReminderHelper
import com.afkari.app.ui.components.ConfirmDeleteDialog
import com.afkari.app.ui.components.EditTextItemDialog
import com.afkari.app.ui.components.ExportIdeaDialog
import com.afkari.app.ui.components.FullScreenImageDialog
import com.afkari.app.ui.components.IdeaTitleDialog
import com.afkari.app.ui.components.LiveRecordingWaveform
import com.afkari.app.ui.components.Soft3DCircleButton
import com.afkari.app.ui.components.Soft3DPillButton
import com.afkari.app.ui.components.StaticWaveformView
import com.afkari.app.ui.components.LocalImage
import com.afkari.app.ui.components.audioCard3D
import com.afkari.app.ui.components.sagePeachGradient
import com.afkari.app.ui.components.soft3DInset
import com.afkari.app.ui.components.soft3DSurface
import com.afkari.app.ui.theme.AfkariColors
import kotlinx.coroutines.launch

@Composable
fun IdeaDetailScreen(
    viewModel: IdeaDetailViewModel,
    initialQuickAction: String? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val recordingState by viewModel.recordingState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val composerFocus = remember { FocusRequester() }

    var draftNote by remember { mutableStateOf("") }
    var showRenameIdeaDialog by remember { mutableStateOf(false) }
    var showDeleteIdeaDialog by remember { mutableStateOf(false) }
    var showPhotoSourceDialog by remember { mutableStateOf(false) }
    var showExportIdeaDialog by remember { mutableStateOf(false) }
    var textItemToEdit by remember { mutableStateOf<IdeaItemEntity?>(null) }
    var mediaItemToRename by remember { mutableStateOf<IdeaItemEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<IdeaItemEntity?>(null) }
    var viewerImageItem by remember { mutableStateOf<IdeaItemEntity?>(null) }
    var didRunInitialAction by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(playbackState.errorMessage) {
        val msg = playbackState.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.audioPlayer.clearError()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.audioPlayer.stop()
            if (viewModel.recordingState.value.isRecording) {
                viewModel.cancelRecording()
            }
        }
    }

    // Launchers
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        viewModel.onCameraCaptureResult(success)
    }

    val startCamera: () -> Unit = {
        val uri = viewModel.prepareCameraCapture()
        if (uri != null) {
            runCatching { cameraLauncher.launch(uri) }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("لا يوجد تطبيق كاميرا متاح على هذا الجهاز") }
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCamera()
        } else {
            scope.launch { snackbarHostState.showSnackbar("يرجى السماح بصلاحية الكاميرا لالتقاط الصور") }
        }
    }

    val requestCameraWithPermission: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) startCamera() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startRecording()
        } else {
            scope.launch { snackbarHostState.showSnackbar("يرجى السماح بصلاحية المايكروفون للتسجيل الصوتي") }
        }
    }

    val requestAudioWithPermission: () -> Unit = {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) viewModel.startRecording() else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.onGalleryImagePicked(uri)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.onFilePicked(uri)
        }
    }

    val exportTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            viewModel.exportIdeaText(uri)
        }
    }

    val exportFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            viewModel.exportIdeaToFolder(treeUri)
        }
    }

    // Trigger quick action when arriving from Home bottom dock
    LaunchedEffect(uiState.ideaWithItems?.idea?.id, initialQuickAction) {
        if (!didRunInitialAction && uiState.ideaWithItems != null && !initialQuickAction.isNullOrBlank()) {
            didRunInitialAction = true
            when (initialQuickAction) {
                "text" -> runCatching { composerFocus.requestFocus() }
                "camera" -> requestCameraWithPermission()
                "audio" -> requestAudioWithPermission()
            }
        }
    }

    val ideaWithItems = uiState.ideaWithItems

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(AfkariColors.CanvasTop, AfkariColors.CanvasBottom)
                    )
                )
        ) {
            val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            if (ideaWithItems == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topInset),
                    contentAlignment = Alignment.Center
                ) {
                    if (!uiState.isLoading) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("الفكرة غير موجودة", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(12.dp))
                            Soft3DPillButton(onClick = onBack) {
                                Text("العودة للرئيسية", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                val sortedItems = ideaWithItems.sortedItems

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topInset)
                        .imePadding()
                ) {
                    // Header matching Image 2
                    DetailHeader(
                        title = ideaWithItems.idea.title,
                        subtitle = "تم الحفظ محلياً • ${ReminderHelper.formatRelativeArabic(ideaWithItems.idea.updatedAt)}",
                        isOverdue = uiState.isOverdue,
                        isPinned = ideaWithItems.idea.isPinned,
                        onBack = onBack,
                        onShare = {
                            sharePlainText(context, ideaWithItems.idea.title, viewModel.formatIdeaShareText())
                        },
                        onCopyAll = {
                            copyToClipboard(context, ideaWithItems.idea.title, viewModel.formatIdeaShareText())
                            scope.launch { snackbarHostState.showSnackbar("تم نسخ كامل نص الفكرة") }
                        },
                        onExportLocal = {
                            showExportIdeaDialog = true
                        },
                        onRename = { showRenameIdeaDialog = true },
                        onTogglePin = { viewModel.togglePin(ideaWithItems.idea.isPinned) },
                        onMarkReviewed = viewModel::markReviewed,
                        onDismissReminder = viewModel::dismissReminder,
                        onDeleteIdea = { showDeleteIdeaDialog = true }
                    )

                    // Timeline of Notes, Images, Voice Notes, and Files
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 10.dp,
                            bottom = 14.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (sortedItems.isEmpty()) {
                            item(key = "empty_detail") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .soft3DSurface(shape = RoundedCornerShape(22.dp), elevation = 4.dp)
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("هذه الصفحة فارغة حالياً", style = MaterialTheme.typography.titleMedium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "أضف ملاحظة مكتوبة، أو التقط صورة، أو سجّل صوتك، أو أرفق ملفاً من الأسفل.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        } else {
                            items(sortedItems, key = { it.id }) { item ->
                                when (item.type) {
                                    IdeaItemType.TEXT -> TextEntryCard(
                                        item = item,
                                        onEdit = { textItemToEdit = item },
                                        onCopy = {
                                            copyToClipboard(context, "ملاحظة", item.content)
                                            scope.launch { snackbarHostState.showSnackbar("تم نسخ الملاحظة") }
                                        },
                                        onDelete = { itemToDelete = item }
                                    )
                                    IdeaItemType.IMAGE -> ImageEntryCard(
                                        item = item,
                                        mediaStorage = viewModel.mediaStorage,
                                        onOpenFullScreen = { viewerImageItem = item },
                                        onRenameCaption = { mediaItemToRename = item },
                                        onShare = {
                                            viewModel.prepareSingleMediaShare(item) { uri, mime, label ->
                                                launchSingleShare(context, uri, mime, label)
                                            }
                                        },
                                        onDelete = { itemToDelete = item }
                                    )
                                    IdeaItemType.AUDIO -> AudioEntryCard(
                                        item = item,
                                        playbackState = playbackState,
                                        onTogglePlay = { viewModel.toggleAudio(item) },
                                        onSeek = { pos -> viewModel.seekAudio(item.id, pos) },
                                        onShare = {
                                            viewModel.prepareSingleMediaShare(item) { uri, mime, label ->
                                                launchSingleShare(context, uri, mime, label)
                                            }
                                        },
                                        onRename = { mediaItemToRename = item },
                                        onDelete = { itemToDelete = item }
                                    )
                                    IdeaItemType.FILE -> FileEntryCard(
                                        item = item,
                                        onOpen = { openMediaItem(context, viewModel.mediaStorage, item, snackbarHostState, scope) },
                                        onShare = {
                                            viewModel.prepareSingleMediaShare(item) { uri, mime, label ->
                                                launchSingleShare(context, uri, mime, label)
                                            }
                                        },
                                        onRename = { mediaItemToRename = item },
                                        onDelete = { itemToDelete = item }
                                    )
                                }
                            }
                        }
                    }

                    // Quick Add Strip ("أضف إلى هذه الفكرة:") matching Image 2
                    QuickAddStrip(
                        onText = { runCatching { composerFocus.requestFocus() } },
                        onCamera = { showPhotoSourceDialog = true },
                        onAudio = requestAudioWithPermission,
                        onFile = {
                            runCatching { filePickerLauncher.launch(arrayOf("*/*")) }
                                .onFailure {
                                    scope.launch { snackbarHostState.showSnackbar("تعذّر فتح مدير الملفات") }
                                }
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )

                    // Sticky Bottom Composer / Live Recording Bar (Image 2)
                    BottomComposerBar(
                        draftText = draftNote,
                        onDraftChange = { draftNote = it },
                        recordingState = recordingState,
                        focusRequester = composerFocus,
                        onSend = {
                            val clean = draftNote.trim()
                            if (clean.isNotEmpty()) {
                                draftNote = ""
                                viewModel.addTextNote(clean)
                                scope.launch {
                                    listState.animateScrollToItem((sortedItems.size).coerceAtLeast(0))
                                }
                            }
                        },
                        onAttachFile = {
                            runCatching { filePickerLauncher.launch(arrayOf("*/*")) }
                        },
                        onAttachPhoto = { showPhotoSourceDialog = true },
                        onStartAudio = requestAudioWithPermission,
                        onCancelAudio = viewModel::cancelRecording,
                        onSaveAudio = viewModel::stopAndSaveRecording,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp, bottom = 10.dp + bottomInset)
                    )
                }
            }
        }
    }

    // Photo source picker dialog (Camera vs Gallery)
    if (showPhotoSourceDialog) {
        Dialog(onDismissRequest = { showPhotoSourceDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .soft3DSurface(shape = RoundedCornerShape(24.dp), elevation = 12.dp)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("إضافة صورة", style = MaterialTheme.typography.titleLarge)
                Soft3DPillButton(
                    isAccent = true,
                    onClick = {
                        showPhotoSourceDialog = false
                        requestCameraWithPermission()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("التقاط بالكاميرا", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
                Soft3DPillButton(
                    onClick = {
                        showPhotoSourceDialog = false
                        runCatching {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }.onFailure {
                            scope.launch { snackbarHostState.showSnackbar("تعذّر فتح معرض الصور") }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = AfkariColors.InkPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("اختيار من المعرض", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    // Export Idea Dialog (Folder / Multi-file share / Text only)
    if (showExportIdeaDialog && ideaWithItems != null) {
        ExportIdeaDialog(
            ideaTitle = ideaWithItems.idea.title,
            textCount = ideaWithItems.textCount,
            imageCount = ideaWithItems.imageCount,
            audioCount = ideaWithItems.audioCount,
            fileCount = ideaWithItems.fileCount,
            onExportToFolder = {
                showExportIdeaDialog = false
                runCatching { exportFolderLauncher.launch(null) }.onFailure {
                    scope.launch { snackbarHostState.showSnackbar("تعذّر فتح مدير الملفات لاختيار مجلد") }
                }
            },
            onShareAllFiles = {
                showExportIdeaDialog = false
                viewModel.prepareAllItemsShare { uris, mime, title ->
                    launchMultiShare(context, uris, mime, title)
                }
            },
            onExportTextOnly = {
                showExportIdeaDialog = false
                val safeName = ideaWithItems.idea.title.replace(Regex("[\\\\/:*?\"<>|]"), "_").take(40)
                exportTextLauncher.launch("$safeName.txt")
            },
            onDismiss = { showExportIdeaDialog = false }
        )
    }

    // Full screen zoomable image viewer
    viewerImageItem?.let { img ->
        val path = img.filePath
        if (!path.isNullOrBlank()) {
            FullScreenImageDialog(
                mediaStorage = viewModel.mediaStorage,
                filePath = path,
                caption = img.displayName ?: "صورة مرفقة",
                onDismiss = { viewerImageItem = null }
            )
        }
    }

    // Rename Idea Dialog
    if (showRenameIdeaDialog && ideaWithItems != null) {
        IdeaTitleDialog(
            dialogTitle = "إعادة تسمية الفكرة",
            confirmLabel = "حفظ",
            initialValue = ideaWithItems.idea.title,
            onDismiss = { showRenameIdeaDialog = false },
            onConfirm = { newTitle ->
                showRenameIdeaDialog = false
                viewModel.renameIdea(newTitle)
            }
        )
    }

    // Delete Idea Dialog
    if (showDeleteIdeaDialog && ideaWithItems != null) {
        ConfirmDeleteDialog(
            title = "حذف الفكرة؟",
            message = "سيتم حذف \"${ideaWithItems.idea.title}\" وكافة محتوياتها من الجهاز نهائياً.",
            onDismiss = { showDeleteIdeaDialog = false },
            onConfirm = {
                showDeleteIdeaDialog = false
                viewModel.deleteIdea(onDeleted = onBack)
            }
        )
    }

    // Edit text note dialog
    textItemToEdit?.let { item ->
        EditTextItemDialog(
            initialText = item.content,
            onDismiss = { textItemToEdit = null },
            onConfirm = { newText ->
                textItemToEdit = null
                viewModel.updateTextNote(item.id, newText)
            }
        )
    }

    // Rename audio/image/file dialog
    mediaItemToRename?.let { item ->
        IdeaTitleDialog(
            dialogTitle = "تعديل الاسم / الوصف",
            confirmLabel = "حفظ",
            initialValue = item.displayName ?: "",
            placeholder = "اكتب اسماً واضحاً...",
            onDismiss = { mediaItemToRename = null },
            onConfirm = { newName ->
                mediaItemToRename = null
                viewModel.renameItem(item.id, newName)
            }
        )
    }

    // Delete single item dialog
    itemToDelete?.let { item ->
        ConfirmDeleteDialog(
            title = "حذف العنصر؟",
            message = "هل تريد حذف هذا العنصر من الفكرة؟ لا يمكن التراجع عن ذلك.",
            onDismiss = { itemToDelete = null },
            onConfirm = {
                itemToDelete = null
                viewModel.deleteItem(item)
            }
        )
    }
}

@Composable
private fun DetailHeader(
    title: String,
    subtitle: String,
    isOverdue: Boolean,
    isPinned: Boolean,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onCopyAll: () -> Unit,
    onExportLocal: () -> Unit,
    onRename: () -> Unit,
    onTogglePin: () -> Unit,
    onMarkReviewed: () -> Unit,
    onDismissReminder: () -> Unit,
    onDeleteIdea: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Soft3DCircleButton(onClick = onBack, modifier = Modifier.size(42.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع",
                    tint = AfkariColors.InkPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverdue) AfkariColors.HoneyInk else AfkariColors.InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Soft3DCircleButton(onClick = onShare, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = "مشاركة الفكرة",
                        tint = AfkariColors.InkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Soft3DCircleButton(onClick = onCopyAll, modifier = Modifier.size(38.dp)) {
                    Icon(
                        Icons.Rounded.ContentCopy,
                        contentDescription = "نسخ الفكرة",
                        tint = AfkariColors.InkPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Box {
                    Soft3DCircleButton(onClick = { menuOpen = true }, modifier = Modifier.size(38.dp)) {
                        Icon(
                            Icons.Rounded.MoreHoriz,
                            contentDescription = "خيارات",
                            tint = AfkariColors.InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = AfkariColors.CardTop
                    ) {
                        DropdownMenuItem(
                            text = { Text("إعادة التسمية") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isPinned) "إلغاء التثبيت" else "تثبيت في الأعلى") },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onTogglePin()
                            }
                        )
                        if (isOverdue) {
                            DropdownMenuItem(
                                text = { Text("تمت المراجعة") },
                                leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    onMarkReviewed()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("تجاهل التنبيه") },
                                leadingIcon = { Icon(Icons.Rounded.NotificationsOff, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    onDismissReminder()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("حذف الفكرة", color = AfkariColors.DangerInk) },
                            leadingIcon = {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AfkariColors.DangerInk)
                            },
                            onClick = {
                                menuOpen = false
                                onDeleteIdea()
                            }
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        // Secondary local export pill matching Image 2
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Soft3DPillButton(
                contentPaddingHorizontal = 12.dp,
                contentPaddingVertical = 5.dp,
                onClick = onExportLocal
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Upload,
                        contentDescription = null,
                        tint = AfkariColors.InkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("تصدير محلي", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TextEntryCard(
    item: IdeaItemEntity,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .soft3DSurface(
                shape = RoundedCornerShape(22.dp),
                elevation = 7.dp,
                topColor = AfkariColors.CardTop,
                bottomColor = AfkariColors.CardBottom
            )
            .padding(16.dp)
    ) {
        Text(
            text = item.content,
            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp),
            color = AfkariColors.InkPrimary
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            MiniActionPill(icon = Icons.Rounded.Edit, label = "تعديل", onClick = onEdit)
            MiniActionPill(icon = Icons.Rounded.ContentCopy, label = "نسخ", onClick = onCopy)
            MiniActionPill(
                icon = Icons.Rounded.DeleteOutline,
                label = "حذف",
                tint = AfkariColors.DangerInk,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun ImageEntryCard(
    item: IdeaItemEntity,
    mediaStorage: MediaStorageManager,
    onOpenFullScreen: () -> Unit,
    onRenameCaption: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .soft3DSurface(shape = RoundedCornerShape(22.dp), elevation = 8.dp)
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenFullScreen)
        ) {
            LocalImage(
                mediaStorage = mediaStorage,
                filePath = item.filePath,
                contentDescription = item.displayName,
                reqWidth = 1080,
                reqHeight = 760,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.88f))
                        .clickable(onClick = onShare),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "مشاركة الصورة",
                        tint = AfkariColors.InkPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xE6CF6155))
                        .clickable(onClick = onDelete),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف الصورة",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onRenameCaption)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = AfkariColors.InkSecondary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = item.displayName ?: "صورة مرفقة",
                style = MaterialTheme.typography.bodySmall,
                color = AfkariColors.InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AudioEntryCard(
    item: IdeaItemEntity,
    playbackState: AudioPlaybackState,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val isActive = playbackState.activeItemId == item.id
    val isPlaying = isActive && playbackState.isPlaying
    val totalMs = (if (isActive && playbackState.durationMs > 0L) playbackState.durationMs else item.durationMs).coerceAtLeast(1L)
    val currentMs = if (isActive) playbackState.positionMs.coerceIn(0L, totalMs) else 0L
    val progress = currentMs.toFloat() / totalMs.toFloat()

    Column(modifier = Modifier.fillMaxWidth()) {
        // Signature Sage-to-Terracotta 3D Audio Card (Image 2)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .audioCard3D(RoundedCornerShape(24.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFFFFFFFF), Color(0xFFDDE7E0))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                        tint = AfkariColors.SageDeep,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    StaticWaveformView(
                        seed = item.id,
                        progress = progress,
                        activeColor = Color.White,
                        inactiveColor = Color.White.copy(alpha = 0.48f),
                        barCount = 34,
                        height = 30.dp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Slider(
                            value = progress,
                            onValueChange = { fraction ->
                                onSeek((fraction * totalMs).toLong())
                            },
                            enabled = isActive,
                            colors = SliderDefaults.colors(
                                thumbColor = Color.White,
                                activeTrackColor = Color.White,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f),
                                disabledThumbColor = Color.White.copy(alpha = 0.85f),
                                disabledActiveTrackColor = Color.White.copy(alpha = 0.6f),
                                disabledInactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ReminderHelper.formatDuration(if (isActive) currentMs else item.durationMs),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = item.displayName ?: "تسجيل صوتي - ملاحظة صوتية",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.95f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(7.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            MiniActionPill(icon = Icons.Rounded.Share, label = "مشاركة", onClick = onShare)
            MiniActionPill(icon = Icons.Rounded.Edit, label = "تعديل/تسمية", onClick = onRename)
            MiniActionPill(
                icon = Icons.Rounded.DeleteOutline,
                label = "حذف",
                tint = AfkariColors.DangerInk,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun FileEntryCard(
    item: IdeaItemEntity,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .soft3DSurface(shape = RoundedCornerShape(20.dp), elevation = 6.dp)
            .clickable(onClick = onOpen)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .soft3DInset(shape = RoundedCornerShape(14.dp), backgroundColor = AfkariColors.TagChipBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = AfkariColors.TagChipInk,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName ?: "ملف مرفق",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ReminderHelper.formatFileSize(item.fileSizeBytes),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
        ) {
            MiniActionPill(icon = Icons.AutoMirrored.Rounded.OpenInNew, label = "فتح", onClick = onOpen)
            MiniActionPill(icon = Icons.Rounded.Edit, label = "تسمية", onClick = onRename)
            MiniActionPill(icon = Icons.Rounded.Share, label = "مشاركة", onClick = onShare)
            MiniActionPill(
                icon = Icons.Rounded.DeleteOutline,
                label = "حذف",
                tint = AfkariColors.DangerInk,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun MiniActionPill(
    icon: ImageVector,
    label: String,
    tint: Color = AfkariColors.InkPrimary,
    onClick: () -> Unit
) {
    Soft3DPillButton(
        contentPaddingHorizontal = 11.dp,
        contentPaddingVertical = 5.dp,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = tint)
        }
    }
}

@Composable
private fun QuickAddStrip(
    onText: () -> Unit,
    onCamera: () -> Unit,
    onAudio: () -> Unit,
    onFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .soft3DSurface(shape = RoundedCornerShape(20.dp), elevation = 5.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(
            text = "أضف إلى هذه الفكرة:",
            style = MaterialTheme.typography.labelLarge,
            color = AfkariColors.InkSecondary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickAddButton(Icons.Rounded.EditNote, "نص", onText, Modifier.weight(1f))
            QuickAddButton(Icons.Rounded.CameraAlt, "كاميرا", onCamera, Modifier.weight(1f))
            QuickAddButton(Icons.Rounded.Mic, "صوت", onAudio, Modifier.weight(1f))
            QuickAddButton(Icons.Rounded.Folder, "ملف", onFile, Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuickAddButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Soft3DPillButton(
        contentPaddingHorizontal = 8.dp,
        contentPaddingVertical = 7.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AfkariColors.InkPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun BottomComposerBar(
    draftText: String,
    onDraftChange: (String) -> Unit,
    recordingState: RecordingState,
    focusRequester: FocusRequester,
    onSend: () -> Unit,
    onAttachFile: () -> Unit,
    onAttachPhoto: () -> Unit,
    onStartAudio: () -> Unit,
    onCancelAudio: () -> Unit,
    onSaveAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = recordingState.isRecording,
        label = "composerOrRecorder",
        modifier = modifier.fillMaxWidth()
    ) { isRecording ->
        if (isRecording) {
            val pulse by rememberInfiniteTransition(label = "recPulse").animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
                label = "alpha"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .soft3DSurface(
                        shape = RoundedCornerShape(29.dp),
                        elevation = 9.dp,
                        topColor = AfkariColors.RecorderTop,
                        bottomColor = AfkariColors.RecorderBottom
                    )
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancelAudio, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "إلغاء التسجيل", tint = AfkariColors.DangerInk)
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .alpha(pulse)
                        .clip(CircleShape)
                        .background(AfkariColors.NotificationRed)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ReminderHelper.formatDuration(recordingState.elapsedMs),
                    style = MaterialTheme.typography.titleSmall,
                    color = AfkariColors.InkPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                LiveRecordingWaveform(
                    amplitudes = recordingState.amplitudes,
                    barColor = AfkariColors.AudioTerracotta,
                    height = 24.dp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .sagePeachGradient(CircleShape)
                        .clickable(onClick = onSaveAudio),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (recordingState.elapsedMs > 500L) Icons.Rounded.Check else Icons.Rounded.Stop,
                        contentDescription = "حفظ التسجيل",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Send 3D sage-green circle button (Image 2)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .sagePeachGradient(CircleShape)
                        .clickable(onClick = onSend),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "إضافة ملاحظة",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Input pill with inline icons
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .soft3DInset(shape = RoundedCornerShape(25.dp), backgroundColor = AfkariColors.CardFlat)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (draftText.isEmpty()) {
                            Text(
                                text = "أضف نصاً أو ملاحظة...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AfkariColors.InkTertiary
                            )
                        }
                        BasicTextField(
                            value = draftText,
                            onValueChange = onDraftChange,
                            maxLines = 3,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = AfkariColors.InkPrimary),
                            cursorBrush = SolidColor(AfkariColors.SageDeep),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }
                    IconButton(onClick = onStartAudio, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.Mic,
                            contentDescription = "تسجيل صوتي",
                            tint = AfkariColors.InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onAttachPhoto, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = "إضافة صورة",
                            tint = AfkariColors.InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onAttachFile, modifier = Modifier.size(30.dp)) {
                        Icon(
                            Icons.Rounded.AttachFile,
                            contentDescription = "إرفاق ملف",
                            tint = AfkariColors.InkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}

private fun sharePlainText(context: Context, title: String, body: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الفكرة"))
    }
}

private fun launchSingleShare(context: Context, uri: android.net.Uri, mimeType: String, label: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, label, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة $label"))
    }
}

private fun launchMultiShare(context: Context, uris: ArrayList<android.net.Uri>, mimeType: String, title: String) {
    if (uris.isEmpty()) return
    if (uris.size == 1) {
        launchSingleShare(context, uris.first(), mimeType, title)
        return
    }
    runCatching {
        val clip = ClipData.newUri(context.contentResolver, title, uris.first())
        for (i in 1 until uris.size) {
            clip.addItem(ClipData.Item(uris[i]))
        }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_SUBJECT, title)
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة ملفات: $title"))
    }
}

private fun openMediaItem(
    context: Context,
    mediaStorage: MediaStorageManager,
    item: IdeaItemEntity,
    snackbarHostState: SnackbarHostState,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val file = mediaStorage.resolveFile(item.filePath)
    if (file == null || !file.exists()) {
        scope.launch { snackbarHostState.showSnackbar("الملف غير موجود على الجهاز") }
        return
    }
    runCatching {
        val uri = mediaStorage.getFileProviderUri(file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, item.mimeType ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "فتح الملف"))
    }.onFailure {
        scope.launch { snackbarHostState.showSnackbar("لا يوجد تطبيق مناسب لفتح هذا النوع من الملفات") }
    }
}
