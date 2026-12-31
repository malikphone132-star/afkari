package com.afkari.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.afkari.app.data.model.IdeaWithItems
import com.afkari.app.data.prefs.ThemeMode
import com.afkari.app.reminder.ReminderHelper
import com.afkari.app.ui.theme.AfkariColors

@Composable
fun IdeaTitleDialog(
    dialogTitle: String,
    confirmLabel: String,
    initialValue: String = "",
    placeholder: String = "مثال: تصليح السيارة، مشروع متجر...",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialValue) { mutableStateOf(initialValue) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .soft3DSurface(shape = RoundedCornerShape(26.dp), elevation = 12.dp)
                .padding(20.dp)
        ) {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(14.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(placeholder, color = AfkariColors.InkTertiary) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AfkariColors.SageStart,
                    unfocusedBorderColor = AfkariColors.BorderWarm,
                    focusedContainerColor = AfkariColors.CardFlat,
                    unfocusedContainerColor = AfkariColors.WellBackground.copy(alpha = 0.6f),
                    cursorColor = AfkariColors.SageDeep
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                Soft3DPillButton(onClick = onDismiss) {
                    Text("إلغاء", style = MaterialTheme.typography.labelLarge, color = AfkariColors.InkSecondary)
                }
                Soft3DPillButton(
                    isAccent = true,
                    onClick = {
                        val trimmed = text.trim()
                        if (trimmed.isNotEmpty()) {
                            onConfirm(trimmed)
                        }
                    }
                ) {
                    Text(confirmLabel, style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun EditTextItemDialog(
    dialogTitle: String = "تعديل الملاحظة",
    initialText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .soft3DSurface(shape = RoundedCornerShape(26.dp), elevation = 12.dp)
                .padding(20.dp)
        ) {
            Text(text = dialogTitle, style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("اكتب ملاحظتك هنا...", color = AfkariColors.InkTertiary) },
                minLines = 3,
                maxLines = 8,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AfkariColors.SageStart,
                    unfocusedBorderColor = AfkariColors.BorderWarm,
                    focusedContainerColor = AfkariColors.CardFlat,
                    unfocusedContainerColor = AfkariColors.WellBackground.copy(alpha = 0.6f),
                    cursorColor = AfkariColors.SageDeep
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                Soft3DPillButton(onClick = onDismiss) {
                    Text("إلغاء", style = MaterialTheme.typography.labelLarge, color = AfkariColors.InkSecondary)
                }
                Soft3DPillButton(
                    isAccent = true,
                    onClick = {
                        val trimmed = text.trim()
                        if (trimmed.isNotEmpty()) {
                            onConfirm(trimmed)
                        }
                    }
                ) {
                    Text("حفظ", style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String = "حذف",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .soft3DSurface(shape = RoundedCornerShape(26.dp), elevation = 12.dp)
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AfkariColors.DangerBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = AfkariColors.DangerInk
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(text = title, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                Soft3DPillButton(onClick = onDismiss) {
                    Text("إلغاء", style = MaterialTheme.typography.labelLarge, color = AfkariColors.InkSecondary)
                }
                Soft3DPillButton(
                    topColor = Color(0xFFDB6F62),
                    bottomColor = Color(0xFFC45143),
                    onClick = onConfirm
                ) {
                    Text(confirmLabel, style = MaterialTheme.typography.labelLarge, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    themeMode: ThemeMode,
    thresholdDays: Int,
    notificationsEnabled: Boolean,
    crashLogText: String,
    canPinWidget: Boolean,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onChangeThreshold: (Int) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onPinWidget: () -> Unit,
    onExportBackupZip: () -> Unit,
    onImportBackupZip: () -> Unit,
    onClearCrashLog: () -> Unit,
    onDismiss: () -> Unit
) {
    var showLog by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .soft3DSurface(shape = RoundedCornerShape(28.dp), elevation = 14.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("الإعدادات والخصوصية", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = AfkariColors.InkSecondary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Offline guarantee card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .soft3DSurface(
                        shape = RoundedCornerShape(18.dp),
                        elevation = 3.dp,
                        topColor = AfkariColors.OfflinePillBg,
                        bottomColor = AfkariColors.OfflinePillBottom
                    )
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = AfkariColors.OfflinePillInk,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "التطبيق يعمل بدون إنترنت ولا حسابات. جميع أفكارك وصورك وتسجيلاتك محفوظة على جهازك فقط.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AfkariColors.OfflinePillInk
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("المظهر (الوضع الليلي والنهاري):", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(ThemeMode.LIGHT, "نهاري", Icons.Rounded.LightMode),
                    Triple(ThemeMode.DARK, "ليلي", Icons.Rounded.DarkMode),
                    Triple(ThemeMode.SYSTEM, "تلقائي", Icons.Rounded.BrightnessAuto)
                ).forEach { (mode, label, icon) ->
                    val selected = themeMode == mode
                    Soft3DPillButton(
                        isAccent = selected,
                        contentPaddingHorizontal = 8.dp,
                        contentPaddingVertical = 7.dp,
                        onClick = { onChangeThemeMode(mode) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else AfkariColors.InkPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else AfkariColors.InkPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("التذكير بالأفكار القديمة بعد:", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(3, 7, 14, 30).forEach { days ->
                    val selected = thresholdDays == days
                    Soft3DPillButton(
                        isAccent = selected,
                        contentPaddingHorizontal = 12.dp,
                        contentPaddingVertical = 7.dp,
                        onClick = { onChangeThreshold(days) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (days == 30) "شهر" else "$days أيام",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else AfkariColors.InkPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("إشعارات التذكير المحلية", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "تنبيه لطيف من الجهاز نفسه إذا مرت فترة دون مراجعة فكرة.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = notificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = AfkariColors.SageStart
                    )
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text("النسخ الاحتياطي المحلي (ZIP)", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Soft3DPillButton(
                    isAccent = true,
                    onClick = onExportBackupZip,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Archive,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ نسخة", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
                Soft3DPillButton(
                    onClick = onImportBackupZip,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = AfkariColors.InkPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("استعادة", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (canPinWidget) {
                Spacer(modifier = Modifier.height(14.dp))
                Soft3DPillButton(
                    onClick = onPinWidget,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = AfkariColors.SageDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إضافة ويدجت الاختصارات للشاشة الرئيسية", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showLog = !showLog }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.BugReport,
                        contentDescription = null,
                        tint = AfkariColors.InkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("سجل الاستقرار المحلي", style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    text = if (crashLogText.isBlank()) "مستقر ✓" else "عرض السجل",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (crashLogText.isBlank()) AfkariColors.SageDeep else AfkariColors.DangerInk
                )
            }

            if (showLog) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 150.dp)
                        .soft3DInset(shape = RoundedCornerShape(14.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    Text(
                        text = crashLogText.ifBlank { "لا توجد أخطاء مسجلة. التطبيق يعمل باستقرار." },
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp
                    )
                }
                if (crashLogText.isNotBlank()) {
                    TextButton(onClick = onClearCrashLog) {
                        Text("مسح السجل", color = AfkariColors.DangerInk)
                    }
                }
            }
        }
    }
}

@Composable
fun ForgottenIdeasDialog(
    overdueIdeas: List<IdeaWithItems>,
    onOpenIdea: (Long) -> Unit,
    onDismissReminder: (Long) -> Unit,
    onMarkReviewed: (Long) -> Unit,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .soft3DSurface(shape = RoundedCornerShape(28.dp), elevation = 14.dp)
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = AfkariColors.HoneyAccent
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("أفكار قديمة للمراجعة", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (overdueIdeas.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = AfkariColors.SageStart,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("ممتاز! لا توجد أفكار منسية حالياً.", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "سنذكرك هنا تلقائياً إذا مرت فترة دون مراجعة فكرة.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(overdueIdeas, key = { it.idea.id }) { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .soft3DSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    elevation = 4.dp,
                                    topColor = AfkariColors.HoneyTop.copy(alpha = 0.7f),
                                    bottomColor = AfkariColors.CardBottom
                                )
                                .clickable {
                                    onClose()
                                    onOpenIdea(item.idea.id)
                                }
                                .padding(12.dp)
                        ) {
                            Text(
                                text = item.idea.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "آخر تعديل: ${ReminderHelper.formatRelativeArabic(item.idea.updatedAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AfkariColors.HoneyInk
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Soft3DPillButton(
                                    isAccent = true,
                                    contentPaddingHorizontal = 12.dp,
                                    contentPaddingVertical = 5.dp,
                                    onClick = {
                                        onClose()
                                        onOpenIdea(item.idea.id)
                                    }
                                ) {
                                    Text("فتح", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                Soft3DPillButton(
                                    contentPaddingHorizontal = 12.dp,
                                    contentPaddingVertical = 5.dp,
                                    onClick = { onMarkReviewed(item.idea.id) }
                                ) {
                                    Text("راجعتها", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Soft3DPillButton(
                                    contentPaddingHorizontal = 10.dp,
                                    contentPaddingVertical = 5.dp,
                                    onClick = { onDismissReminder(item.idea.id) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.NotificationsOff,
                                            contentDescription = null,
                                            tint = AfkariColors.InkSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("تجاهل", fontSize = 12.sp, color = AfkariColors.InkSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExportIdeaDialog(
    ideaTitle: String,
    textCount: Int,
    imageCount: Int,
    audioCount: Int,
    fileCount: Int,
    onExportToFolder: () -> Unit,
    onShareAllFiles: () -> Unit,
    onExportTextOnly: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .soft3DSurface(shape = RoundedCornerShape(28.dp), elevation = 14.dp)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("تصدير محلي للفكرة", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = AfkariColors.InkSecondary)
                }
            }

            Text(
                text = "سيتم تصدير محتويات \"$ideaTitle\" كل عنصر بصيغته الأصلية:\n" +
                    "• نصوص (.txt): $textCount  • صور: $imageCount  • صوتيات (.m4a): $audioCount  • ملفات: $fileCount",
                style = MaterialTheme.typography.bodySmall,
                color = AfkariColors.InkSecondary
            )

            Soft3DPillButton(
                isAccent = true,
                onClick = onExportToFolder,
                contentPaddingHorizontal = 16.dp,
                contentPaddingVertical = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.FolderCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(21.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("حفظ في مجلد (كل عنصر بصيغته)", style = MaterialTheme.typography.labelLarge, color = Color.White)
                        Text("ينشئ مجلداً باسم الفكرة ويضع النص والصورة والصوت والملفات منفصلة", fontSize = 11.sp, color = Color.White.copy(alpha = 0.9f))
                    }
                }
            }

            Soft3DPillButton(
                onClick = onShareAllFiles,
                contentPaddingHorizontal = 16.dp,
                contentPaddingVertical = 11.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = AfkariColors.SageDeep, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("مشاركة جميع الملفات معاً", style = MaterialTheme.typography.labelLarge)
                        Text("إرسال النص كملف .txt والصوت كـ .m4a والصور كصور لتطبيق آخر", fontSize = 11.sp, color = AfkariColors.InkSecondary)
                    }
                }
            }

            Soft3DPillButton(
                onClick = onExportTextOnly,
                contentPaddingHorizontal = 16.dp,
                contentPaddingVertical = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = AfkariColors.InkSecondary, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("حفظ ملخص نصي فقط (.txt)", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

