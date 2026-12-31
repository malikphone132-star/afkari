package com.afkari.app.ui.home

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.afkari.app.data.media.AudioPlaybackState
import com.afkari.app.data.media.MediaStorageManager
import com.afkari.app.data.model.IdeaFilter
import com.afkari.app.data.model.IdeaWithItems
import com.afkari.app.reminder.ReminderHelper
import com.afkari.app.ui.components.ConfirmDeleteDialog
import com.afkari.app.ui.components.ForgottenIdeasDialog
import com.afkari.app.ui.components.IdeaTitleDialog
import com.afkari.app.ui.components.LocalImage
import com.afkari.app.ui.components.SettingsDialog
import com.afkari.app.ui.components.Soft3DCircleButton
import com.afkari.app.ui.components.Soft3DPillButton
import com.afkari.app.ui.components.StaticWaveformView
import com.afkari.app.ui.components.sagePeachGradient
import com.afkari.app.ui.components.soft3DInset
import com.afkari.app.ui.components.soft3DSurface
import com.afkari.app.ui.theme.AfkariColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    openOverdueInitially: Boolean = false,
    pendingWidgetAction: String? = null,
    onConsumeOverdue: () -> Unit = {},
    onConsumeWidgetAction: () -> Unit = {},
    onOpenIdea: (ideaId: Long, quickAction: String?) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showCreateDialog by remember { mutableStateOf(false) }
    var pendingQuickAction by remember { mutableStateOf<String?>(null) }
    var ideaToRename by remember { mutableStateOf<IdeaWithItems?>(null) }
    var ideaToDelete by remember { mutableStateOf<IdeaWithItems?>(null) }
    var showForgottenDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var crashLogCache by remember { mutableStateOf("") }

    LaunchedEffect(openOverdueInitially) {
        if (openOverdueInitially) {
            viewModel.selectFilter(IdeaFilter.OVERDUE)
            onConsumeOverdue()
        }
    }

    LaunchedEffect(pendingWidgetAction) {
        if (!pendingWidgetAction.isNullOrBlank()) {
            pendingQuickAction = if (pendingWidgetAction == "new_idea") null else pendingWidgetAction
            showCreateDialog = true
            onConsumeWidgetAction()
        }
    }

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

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) {
            viewModel.exportFullBackup(uri)
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importFullBackup(uri)
        }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val query = matches?.firstOrNull()
            if (!query.isNullOrBlank()) {
                viewModel.onSearchQueryChange(query)
            }
        }
    }

    val launchExportZip = {
        val dateStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        exportBackupLauncher.launch("afkari_backup_$dateStamp.zip")
    }

    val startCreateIdea: (String?) -> Unit = { action ->
        pendingQuickAction = action
        showCreateDialog = true
    }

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

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topInset)
            ) {
                // Top Header matching Image 1
                HomeHeader(
                    overdueCount = uiState.overdueIdeas.size,
                    isDark = AfkariColors.isDark,
                    onSettingsClick = {
                        crashLogCache = viewModel.readCrashLog()
                        showSettingsDialog = true
                    },
                    onExportClick = launchExportZip,
                    onToggleTheme = { viewModel.toggleQuickTheme(AfkariColors.isDark) },
                    onBellClick = { showForgottenDialog = true }
                )

                // Search Bar
                SearchWell(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::onSearchQueryChange,
                    onMicClick = {
                        runCatching {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(
                                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                )
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
                                putExtra(RecognizerIntent.EXTRA_PROMPT, "تحدث للبحث في أفكارك...")
                            }
                            voiceSearchLauncher.launch(intent)
                        }.onFailure {
                            scope.launch {
                                snackbarHostState.showSnackbar("ميزة البحث الصوتي غير متوفرة بدون محرك صوتي على هذا الجهاز")
                            }
                        }
                    },
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                )

                // Filter Chips Row
                FilterChipsRow(
                    totalCount = uiState.allIdeas.size,
                    overdueCount = uiState.overdueIdeas.size,
                    selectedFilter = uiState.selectedFilter,
                    sortOrder = uiState.sortOrder,
                    onSelectFilter = viewModel::selectFilter,
                    onCycleSort = viewModel::cycleSortOrder
                )

                // Main scrollable list of ideas + reminder banner
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 18.dp,
                        end = 18.dp,
                        top = 6.dp,
                        bottom = 118.dp + bottomInset
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Forgotten ideas honey-amber banner (Image 1)
                    if (uiState.overdueIdeas.isNotEmpty() && !uiState.bannerDismissedForSession) {
                        item(key = "overdue_banner") {
                            AnimatedVisibility(
                                visible = true,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                ForgottenReminderBanner(
                                    overdueCount = uiState.overdueIdeas.size,
                                    onShowNow = {
                                        viewModel.selectFilter(IdeaFilter.OVERDUE)
                                    },
                                    onDismissBanner = viewModel::hideBannerForSession
                                )
                            }
                        }
                    }

                    if (!uiState.isLoading && uiState.filteredIdeas.isEmpty()) {
                        item(key = "empty_state") {
                            EmptyIdeasCard(
                                isSearchOrFilter = uiState.searchQuery.isNotBlank() ||
                                    uiState.selectedFilter != IdeaFilter.ALL,
                                onResetFilters = {
                                    viewModel.onSearchQueryChange("")
                                    viewModel.selectFilter(IdeaFilter.ALL)
                                },
                                onCreateIdea = { startCreateIdea(null) }
                            )
                        }
                    } else {
                        items(
                            items = uiState.filteredIdeas,
                            key = { it.idea.id }
                        ) { entry ->
                            val isOverdue = ReminderHelper.isIdeaOverdue(
                                entry.idea,
                                uiState.reminderThresholdDays
                            )
                            IdeaListCard(
                                entry = entry,
                                isOverdue = isOverdue,
                                mediaStorage = viewModel.mediaStorage,
                                playbackState = playbackState,
                                onToggleAudio = { audio ->
                                    viewModel.toggleAudioPreview(
                                        audio.id,
                                        audio.filePath,
                                        audio.durationMs
                                    )
                                },
                                onOpen = { onOpenIdea(entry.idea.id, null) },
                                onRename = { ideaToRename = entry },
                                onTogglePin = { viewModel.togglePin(entry.idea.id, entry.idea.isPinned) },
                                onDismissReminder = { viewModel.dismissReminder(entry.idea.id) },
                                onMarkReviewed = { viewModel.markReviewed(entry.idea.id) },
                                onDelete = { ideaToDelete = entry }
                            )
                        }
                    }
                }
            }

            // Floating Warm 3D Bottom Action Bar (Image 1)
            FloatingHomeDock(
                onTextClick = { startCreateIdea("text") },
                onCameraClick = { startCreateIdea("camera") },
                onNewIdeaClick = { startCreateIdea(null) },
                onVoiceClick = { startCreateIdea("audio") },
                onExportClick = launchExportZip,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = bottomInset)
            )
        }
    }

    // Create New Idea Dialog
    if (showCreateDialog) {
        IdeaTitleDialog(
            dialogTitle = when (pendingQuickAction) {
                "camera" -> "فكرة جديدة مع صورة"
                "audio" -> "فكرة جديدة بتسجيل صوتي"
                "text" -> "فكرة جديدة"
                else -> "إضافة فكرة جديدة"
            },
            confirmLabel = "إنشاء وفتح",
            onDismiss = {
                showCreateDialog = false
                pendingQuickAction = null
            },
            onConfirm = { title ->
                val action = pendingQuickAction
                showCreateDialog = false
                pendingQuickAction = null
                viewModel.createIdea(title) { id ->
                    onOpenIdea(id, action)
                }
            }
        )
    }

    // Rename Idea Dialog
    ideaToRename?.let { target ->
        IdeaTitleDialog(
            dialogTitle = "إعادة تسمية الفكرة",
            confirmLabel = "حفظ الاسم",
            initialValue = target.idea.title,
            onDismiss = { ideaToRename = null },
            onConfirm = { newTitle ->
                ideaToRename = null
                viewModel.renameIdea(target.idea.id, newTitle)
            }
        )
    }

    // Delete Confirmation Dialog
    ideaToDelete?.let { target ->
        ConfirmDeleteDialog(
            title = "حذف الفكرة؟",
            message = "سيتم حذف \"${target.idea.title}\" وكل الملاحظات والصور والتسجيلات والملفات بداخلها من الجهاز نهائياً.",
            onDismiss = { ideaToDelete = null },
            onConfirm = {
                ideaToDelete = null
                viewModel.deleteIdea(target.idea.id)
            }
        )
    }

    // Forgotten Ideas Dialog (Bell button)
    if (showForgottenDialog) {
        ForgottenIdeasDialog(
            overdueIdeas = uiState.overdueIdeas,
            onOpenIdea = { id -> onOpenIdea(id, null) },
            onDismissReminder = viewModel::dismissReminder,
            onMarkReviewed = viewModel::markReviewed,
            onClose = { showForgottenDialog = false }
        )
    }

    // Settings, Backup & Stability Log Dialog
    if (showSettingsDialog) {
        SettingsDialog(
            themeMode = themeMode,
            thresholdDays = uiState.reminderThresholdDays,
            notificationsEnabled = uiState.notificationsEnabled,
            crashLogText = crashLogCache,
            canPinWidget = viewModel.canPinWidget(),
            onChangeThemeMode = viewModel::setThemeMode,
            onChangeThreshold = viewModel::setReminderThreshold,
            onToggleNotifications = viewModel::setNotificationsEnabled,
            onPinWidget = {
                showSettingsDialog = false
                viewModel.requestPinWidget()
            },
            onExportBackupZip = {
                showSettingsDialog = false
                launchExportZip()
            },
            onImportBackupZip = {
                showSettingsDialog = false
                importBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
            },
            onClearCrashLog = {
                viewModel.clearCrashLog()
                crashLogCache = ""
            },
            onDismiss = { showSettingsDialog = false }
        )
    }
}

@Composable
private fun HomeHeader(
    overdueCount: Int,
    isDark: Boolean,
    onSettingsClick: () -> Unit,
    onExportClick: () -> Unit,
    onToggleTheme: () -> Unit,
    onBellClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // RTL Start (right side): Settings + Export buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Soft3DCircleButton(
                onClick = onSettingsClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "الإعدادات",
                    tint = AfkariColors.InkPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Soft3DCircleButton(
                onClick = onExportClick,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "نسخ احتياطي",
                    tint = AfkariColors.InkPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        // Center Title + Offline Badge
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "أفكاري",
                style = MaterialTheme.typography.displaySmall,
                color = AfkariColors.InkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier
                    .soft3DSurface(
                        shape = RoundedCornerShape(50),
                        elevation = 3.dp,
                        topColor = AfkariColors.OfflinePillBg,
                        bottomColor = AfkariColors.OfflinePillBottom,
                        borderColor = AfkariColors.HighlightLight.copy(alpha = 0.7f)
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = AfkariColors.OfflinePillInk,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "محلي بالكامل",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AfkariColors.OfflinePillInk
                )
            }
        }

        // RTL End (left side): Quick Theme Toggle + Notification Bell with unread dot
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Soft3DCircleButton(
                onClick = onToggleTheme,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (isDark) "الوضع النهاري" else "الوضع الليلي",
                    tint = if (isDark) AfkariColors.HoneyAccent else AfkariColors.InkPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                Soft3DCircleButton(
                    onClick = onBellClick,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (overdueCount > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                        contentDescription = "تنبيهات الأفكار المنسية",
                        tint = if (overdueCount > 0) AfkariColors.HoneyAccent else AfkariColors.InkPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (overdueCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-1).dp, y = 2.dp)
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(AfkariColors.NotificationRed)
                            .border(2.dp, AfkariColors.CanvasTop, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchWell(
    query: String,
    onQueryChange: (String) -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .soft3DInset(shape = RoundedCornerShape(25.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = AfkariColors.InkSecondary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = "ابحث في أفكارك...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = AfkariColors.InkTertiary
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = AfkariColors.InkPrimary),
                cursorBrush = SolidColor(AfkariColors.SageDeep),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            IconButton(
                onClick = { onQueryChange("") },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "مسح البحث",
                    tint = AfkariColors.InkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        } else {
            IconButton(
                onClick = onMicClick,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "بحث صوتي",
                    tint = AfkariColors.InkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterChipsRow(
    totalCount: Int,
    overdueCount: Int,
    selectedFilter: IdeaFilter,
    sortOrder: com.afkari.app.data.model.IdeaSortOrder,
    onSelectFilter: (IdeaFilter) -> Unit,
    onCycleSort: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip3D(
            label = "كل الأفكار ($totalCount)",
            icon = Icons.Rounded.AutoAwesome,
            selected = selectedFilter == IdeaFilter.ALL,
            onClick = { onSelectFilter(IdeaFilter.ALL) }
        )
        FilterChip3D(
            label = "القديمة للمراجعة ($overdueCount)",
            icon = Icons.Rounded.HourglassBottom,
            selected = selectedFilter == IdeaFilter.OVERDUE,
            onClick = { onSelectFilter(IdeaFilter.OVERDUE) }
        )
        Soft3DPillButton(
            contentPaddingHorizontal = 13.dp,
            contentPaddingVertical = 8.dp,
            onClick = onCycleSort
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                    contentDescription = null,
                    tint = AfkariColors.InkSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = sortOrder.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = AfkariColors.InkPrimary
                )
            }
        }
        FilterChip3D(
            label = "صوتيات",
            icon = Icons.Rounded.Mic,
            selected = selectedFilter == IdeaFilter.WITH_AUDIO,
            onClick = { onSelectFilter(IdeaFilter.WITH_AUDIO) }
        )
        FilterChip3D(
            label = "صور",
            icon = Icons.Rounded.PhotoCamera,
            selected = selectedFilter == IdeaFilter.WITH_IMAGES,
            onClick = { onSelectFilter(IdeaFilter.WITH_IMAGES) }
        )
        FilterChip3D(
            label = "ملفات",
            icon = Icons.Rounded.AttachFile,
            selected = selectedFilter == IdeaFilter.WITH_FILES,
            onClick = { onSelectFilter(IdeaFilter.WITH_FILES) }
        )
    }
}

@Composable
private fun FilterChip3D(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Soft3DPillButton(
        isAccent = selected,
        contentPaddingHorizontal = 14.dp,
        contentPaddingVertical = 8.dp,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else AfkariColors.InkSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else AfkariColors.InkPrimary
            )
        }
    }
}

@Composable
private fun ForgottenReminderBanner(
    overdueCount: Int,
    onShowNow: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val heading = when (overdueCount) {
        1 -> "فكرة واحدة لم تراجعها منذ فترة!"
        2 -> "فكرتان قديمتان لم تراجعهما منذ فترة!"
        else -> "$overdueCount أفكار قديمة لم تراجعها منذ فترة!"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .soft3DSurface(
                shape = RoundedCornerShape(22.dp),
                elevation = 8.dp,
                topColor = AfkariColors.HoneyTop,
                bottomColor = AfkariColors.HoneyBottom,
                borderColor = AfkariColors.HighlightLight.copy(alpha = 0.75f),
                shadowColor = AfkariColors.ShadowWarm
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = AfkariColors.HoneyAccent,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = heading,
                    style = MaterialTheme.typography.titleMedium,
                    color = AfkariColors.HoneyInk
                )
                Text(
                    text = "راجعها لتطويرها أو لتنظيم أفكارك بسهولة",
                    style = MaterialTheme.typography.bodySmall,
                    color = AfkariColors.HoneyInk.copy(alpha = 0.85f)
                )
            }
            IconButton(
                onClick = onDismissBanner,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "إخفاء التنبيه مؤقتاً",
                    tint = AfkariColors.HoneyInk.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Soft3DPillButton(
            topColor = AfkariColors.HoneyButtonTop,
            bottomColor = AfkariColors.HoneyButtonBottom,
            contentPaddingHorizontal = 24.dp,
            contentPaddingVertical = 7.dp,
            onClick = onShowNow
        ) {
            Text(
                text = "عرض الآن",
                style = MaterialTheme.typography.labelLarge,
                color = AfkariColors.HoneyInk
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IdeaListCard(
    entry: IdeaWithItems,
    isOverdue: Boolean,
    mediaStorage: MediaStorageManager,
    playbackState: AudioPlaybackState,
    onToggleAudio: (com.afkari.app.data.model.IdeaItemEntity) -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onTogglePin: () -> Unit,
    onDismissReminder: () -> Unit,
    onMarkReviewed: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val firstImage = entry.firstImageItem
    val firstAudio = entry.firstAudioItem

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .soft3DSurface(
                shape = RoundedCornerShape(22.dp),
                elevation = 7.dp,
                topColor = if (isOverdue) AfkariColors.CardOverdueTop else AfkariColors.CardTop,
                bottomColor = if (isOverdue) AfkariColors.CardOverdueBottom else AfkariColors.CardBottom
            )
            .combinedClickable(
                onClick = onOpen,
                onLongClick = { menuExpanded = true }
            )
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (entry.idea.isPinned) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "مثبّتة",
                                tint = AfkariColors.SageDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                        }
                        Text(
                            text = entry.idea.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.5.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isOverdue) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "قديمة للمراجعة",
                                tint = AfkariColors.HoneyAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = ReminderHelper.formatRelativeArabic(entry.idea.updatedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverdue) AfkariColors.HoneyInk else AfkariColors.InkSecondary
                    )

                    // Mini playable audio preview bar (Image 1)
                    if (firstAudio != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val isPlayingThis = playbackState.activeItemId == firstAudio.id && playbackState.isPlaying
                        val progress = if (playbackState.activeItemId == firstAudio.id && playbackState.durationMs > 0L) {
                            playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()
                        } else 0f

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .soft3DInset(shape = RoundedCornerShape(50), backgroundColor = AfkariColors.WellBackground)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .soft3DSurface(shape = CircleShape, elevation = 3.dp)
                                    .clickable { onToggleAudio(firstAudio) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlayingThis) "إيقاف مؤقت" else "تشغيل",
                                    tint = AfkariColors.InkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StaticWaveformView(
                                seed = firstAudio.id,
                                progress = progress,
                                activeColor = AfkariColors.SageDeep,
                                inactiveColor = AfkariColors.InkTertiary.copy(alpha = 0.55f),
                                barCount = 28,
                                height = 22.dp,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = ReminderHelper.formatDuration(firstAudio.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = AfkariColors.InkSecondary
                            )
                        }
                    }
                }

                // Image Thumbnail + overflow menu
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (firstImage != null) {
                        LocalImage(
                            mediaStorage = mediaStorage,
                            filePath = firstImage.filePath,
                            contentDescription = firstImage.displayName,
                            reqWidth = 320,
                            reqHeight = 320,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .padding(start = 10.dp)
                                .size(74.dp)
                                .shadow(4.dp, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, AfkariColors.HighlightLight, RoundedCornerShape(16.dp))
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "خيارات الفكرة",
                                tint = AfkariColors.InkSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = AfkariColors.CardTop
                        ) {
                            DropdownMenuItem(
                                text = { Text("إعادة التسمية") },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onRename()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (entry.idea.isPinned) "إلغاء التثبيت" else "تثبيت في الأعلى") },
                                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onTogglePin()
                                }
                            )
                            if (isOverdue) {
                                DropdownMenuItem(
                                    text = { Text("تمت المراجعة") },
                                    leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onMarkReviewed()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("تجاهل التنبيه") },
                                    leadingIcon = { Icon(Icons.Rounded.NotificationsOff, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onDismissReminder()
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("حذف الفكرة", color = AfkariColors.DangerInk) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = AfkariColors.DangerInk
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            if (entry.previewText.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = entry.previewText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AfkariColors.InkPrimary.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Attachment tag pills matching Image 1
            if (entry.audioCount > 0 || entry.imageCount > 0 || entry.fileCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (entry.audioCount > 0) {
                        AttachmentMiniTag(icon = Icons.Rounded.Mic, text = "صوت (${entry.audioCount})")
                    }
                    if (entry.imageCount > 0) {
                        AttachmentMiniTag(icon = Icons.Rounded.CameraAlt, text = "صورة (${entry.imageCount})")
                    }
                    if (entry.fileCount > 0) {
                        AttachmentMiniTag(icon = Icons.Rounded.AttachFile, text = "ملف (${entry.fileCount})")
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentMiniTag(icon: ImageVector, text: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AfkariColors.TagChipBg)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AfkariColors.TagChipInk,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = AfkariColors.TagChipInk
        )
    }
}

@Composable
private fun EmptyIdeasCard(
    isSearchOrFilter: Boolean,
    onResetFilters: () -> Unit,
    onCreateIdea: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .soft3DSurface(shape = RoundedCornerShape(24.dp), elevation = 6.dp)
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .sagePeachGradient(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Lightbulb,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = if (isSearchOrFilter) "لا توجد أفكار مطابقة" else "ابدأ بتدوين أول فكرة!",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isSearchOrFilter) {
                "جرّب تغيير كلمات البحث أو إزالة الفلتر لعرض جميع أفكارك."
            } else {
                "اجمع ملاحظاتك المكتوبة وصورك وتسجيلاتك الصوتية وملفاتك في صفحة واحدة بدون إنترنت."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = AfkariColors.InkSecondary
        )
        Spacer(modifier = Modifier.height(16.dp))
        Soft3DPillButton(
            isAccent = true,
            contentPaddingHorizontal = 22.dp,
            contentPaddingVertical = 10.dp,
            onClick = if (isSearchOrFilter) onResetFilters else onCreateIdea
        ) {
            Text(
                text = if (isSearchOrFilter) "عرض كل الأفكار" else "فكرة جديدة",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White
            )
        }
    }
}

@Composable
private fun FloatingHomeDock(
    onTextClick: () -> Unit,
    onCameraClick: () -> Unit,
    onNewIdeaClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onExportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Dock pill body
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .soft3DSurface(
                    shape = RoundedCornerShape(30.dp),
                    elevation = 14.dp,
                    topColor = AfkariColors.DockTop,
                    bottomColor = AfkariColors.DockBottom
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            DockActionItem(icon = Icons.Rounded.EditNote, label = "نص", onClick = onTextClick)
            DockActionItem(icon = Icons.Rounded.CameraAlt, label = "كاميرا", onClick = onCameraClick)
            // Spacer for protruding center FAB
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(78.dp)
                    .padding(top = 34.dp)
            ) {
                Text(
                    text = "فكرة جديدة",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = AfkariColors.InkPrimary
                )
            }
            DockActionItem(icon = Icons.Rounded.Mic, label = "صوت", onClick = onVoiceClick)
            DockActionItem(icon = Icons.Rounded.Upload, label = "تصدير", onClick = onExportClick)
        }

        // Protruding 3D gradient "+" button (Image 1)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-24).dp)
                .size(66.dp)
                .sagePeachGradient(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onNewIdeaClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "إضافة فكرة جديدة",
                tint = Color.White,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}

@Composable
private fun DockActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .soft3DSurface(
                    shape = RoundedCornerShape(12.dp),
                    elevation = 3.dp,
                    topColor = AfkariColors.CardTop,
                    bottomColor = AfkariColors.WellBackground
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = AfkariColors.InkPrimary.copy(alpha = 0.85f),
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = AfkariColors.InkSecondary
        )
    }
}
