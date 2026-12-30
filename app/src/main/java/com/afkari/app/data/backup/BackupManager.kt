package com.afkari.app.data.backup

import android.content.Context
import android.net.Uri
import com.afkari.app.data.db.IdeaDao
import com.afkari.app.data.media.MediaStorageManager
import com.afkari.app.data.model.IdeaEntity
import com.afkari.app.data.model.IdeaItemEntity
import com.afkari.app.data.model.IdeaItemType
import com.afkari.app.data.model.IdeaWithItems
import com.afkari.app.reminder.ReminderHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupRestoreResult(
    val importedIdeas: Int,
    val importedItems: Int
)

class BackupManager(
    private val context: Context,
    private val dao: IdeaDao,
    private val mediaStorage: MediaStorageManager
) {
    private val appContext = context.applicationContext

    /**
     * Serializes all ideas and attached media files into a single offline ZIP archive.
     */
    suspend fun exportFullBackupZip(destinationUri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val allIdeas = dao.getAllIdeasWithItemsOnce()
            val jsonBytes = serializeIdeasToJson(allIdeas).toByteArray(Charsets.UTF_8)

            val outputStream = appContext.contentResolver.openOutputStream(destinationUri)
                ?: throw IllegalStateException("تعذّر فتح مكان الحفظ المحدد")

            ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
                zip.putNextEntry(ZipEntry(MANIFEST_NAME))
                zip.write(jsonBytes)
                zip.closeEntry()

                val addedPaths = mutableSetOf<String>()
                allIdeas.forEach { entry ->
                    entry.items.forEach { item ->
                        val relPath = item.filePath ?: return@forEach
                        val file = mediaStorage.resolveFile(relPath) ?: return@forEach
                        if (!file.exists() || !file.isFile) return@forEach
                        val safeEntryName = "media/${relPath.trimStart('/')}"
                        if (!addedPaths.add(safeEntryName)) return@forEach
                        zip.putNextEntry(ZipEntry(safeEntryName))
                        file.inputStream().buffered().use { ins -> ins.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
            allIdeas.size
        }
    }

    /**
     * Restores ideas and media from a ZIP archive previously created by Afkari.
     * Guards against zip-slip paths and never wipes existing ideas.
     */
    suspend fun importFullBackupZip(sourceUri: Uri): Result<BackupRestoreResult> = withContext(Dispatchers.IO) {
        runCatching {
            val inputStream = appContext.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalStateException("تعذّر قراءة ملف النسخة الاحتياطية")

            val tempRestoreDir = File(appContext.cacheDir, "restore_${System.currentTimeMillis()}").apply { mkdirs() }
            try {
                var manifestJson: String? = null
                val extractedMedia = mutableMapOf<String, File>()

                ZipInputStream(BufferedInputStream(inputStream)).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        val name = entry.name
                        if (entry.isDirectory || name.contains("..") || name.startsWith("/")) {
                            zip.closeEntry()
                            continue
                        }
                        if (name == MANIFEST_NAME) {
                            manifestJson = zip.readBytes().toString(Charsets.UTF_8)
                        } else if (name.startsWith("media/")) {
                            val rel = name.removePrefix("media/")
                            val outFile = File(tempRestoreDir, rel)
                            val canonicalRoot = tempRestoreDir.canonicalPath + File.separator
                            if (!outFile.canonicalPath.startsWith(canonicalRoot)) {
                                zip.closeEntry()
                                continue
                            }
                            outFile.parentFile?.mkdirs()
                            FileOutputStream(outFile).use { outs -> zip.copyTo(outs) }
                            extractedMedia[rel] = outFile
                        }
                        zip.closeEntry()
                    }
                }

                val rawJson = manifestJson
                    ?: throw IllegalStateException("ملف النسخة الاحتياطية لا يحتوي على بيانات أفكاري")

                val parsed = deserializeIdeasFromJson(rawJson)
                var ideasCount = 0
                var itemsCount = 0
                val mediaRoot = mediaStorage.getMediaRoot()

                parsed.forEach { ideaWithItems ->
                    val newIdeaId = dao.insertIdea(ideaWithItems.idea.copy(id = 0L))
                    ideasCount++
                    ideaWithItems.items.forEach { item ->
                        val restoredRelPath = item.filePath?.let { rel ->
                            val extracted = extractedMedia[rel]
                            if (extracted != null && extracted.exists()) {
                                val target = File(mediaRoot, rel)
                                val canonicalMediaRoot = mediaRoot.canonicalPath + File.separator
                                if (target.canonicalPath.startsWith(canonicalMediaRoot)) {
                                    target.parentFile?.mkdirs()
                                    val finalTarget = if (target.exists()) {
                                        val ext = target.extension
                                        val prefix = target.nameWithoutExtension
                                        val uniqueName = if (ext.isNotEmpty()) "${prefix}_r${System.nanoTime()}.$ext" else "${prefix}_r${System.nanoTime()}"
                                        File(target.parentFile, uniqueName)
                                    } else {
                                        target
                                    }
                                    extracted.copyTo(finalTarget, overwrite = false)
                                    mediaStorage.toRelativePath(finalTarget)
                                } else null
                            } else null
                        }

                        if (item.type != IdeaItemType.TEXT && restoredRelPath == null) {
                            return@forEach
                        }
                        dao.insertItem(
                            item.copy(
                                id = 0L,
                                ideaId = newIdeaId,
                                filePath = restoredRelPath
                            )
                        )
                        itemsCount++
                    }
                }

                BackupRestoreResult(importedIdeas = ideasCount, importedItems = itemsCount)
            } finally {
                runCatching { tempRestoreDir.deleteRecursively() }
            }
        }
    }

    fun formatIdeaAsText(ideaWithItems: IdeaWithItems): String {
        val sb = StringBuilder()
        sb.appendLine(ideaWithItems.idea.title)
        sb.appendLine("آخر تعديل: ${ReminderHelper.formatRelativeArabic(ideaWithItems.idea.updatedAt)}")
        sb.appendLine("—".repeat(24))
        ideaWithItems.sortedItems.forEach { item ->
            when (item.type) {
                IdeaItemType.TEXT -> {
                    sb.appendLine()
                    sb.appendLine(item.content.trim())
                }
                IdeaItemType.IMAGE -> {
                    sb.appendLine()
                    sb.appendLine("[صورة] ${item.displayName ?: "صورة مرفقة"}")
                }
                IdeaItemType.AUDIO -> {
                    sb.appendLine()
                    sb.appendLine("[تسجيل صوتي] ${item.displayName ?: "ملاحظة صوتية"} (${ReminderHelper.formatDuration(item.durationMs)})")
                }
                IdeaItemType.FILE -> {
                    sb.appendLine()
                    sb.appendLine("[ملف] ${item.displayName ?: "ملف مرفق"} (${ReminderHelper.formatFileSize(item.fileSizeBytes)})")
                }
            }
        }
        sb.appendLine()
        sb.append("تم التصدير من تطبيق أفكاري (محلي بالكامل بدون إنترنت)")
        return sb.toString()
    }

    suspend fun exportIdeaTextToUri(ideaWithItems: IdeaWithItems, destinationUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = formatIdeaAsText(ideaWithItems)
                val out = appContext.contentResolver.openOutputStream(destinationUri)
                    ?: throw IllegalStateException("تعذّر حفظ الملف النصي")
                out.bufferedWriter(Charsets.UTF_8).use { writer ->
                    writer.write(text)
                }
            }
        }

    companion object {
        const val MANIFEST_NAME = "afkari_backup.json"

        fun serializeIdeasToJson(ideas: List<IdeaWithItems>): String {
            val root = JSONObject()
            root.put("version", 1)
            root.put("exportedAt", System.currentTimeMillis())
            val ideasArray = JSONArray()
            ideas.forEach { entry ->
                val ideaObj = JSONObject()
                ideaObj.put("title", entry.idea.title)
                ideaObj.put("createdAt", entry.idea.createdAt)
                ideaObj.put("updatedAt", entry.idea.updatedAt)
                ideaObj.put("lastReviewedAt", entry.idea.lastReviewedAt)
                if (entry.idea.reminderDismissedAt != null) {
                    ideaObj.put("reminderDismissedAt", entry.idea.reminderDismissedAt)
                }
                ideaObj.put("reminderEnabled", entry.idea.reminderEnabled)
                ideaObj.put("isPinned", entry.idea.isPinned)

                val itemsArray = JSONArray()
                entry.sortedItems.forEach { item ->
                    val itemObj = JSONObject()
                    itemObj.put("type", item.type)
                    itemObj.put("content", item.content)
                    if (!item.filePath.isNullOrBlank()) itemObj.put("filePath", item.filePath)
                    if (!item.displayName.isNullOrBlank()) itemObj.put("displayName", item.displayName)
                    if (!item.mimeType.isNullOrBlank()) itemObj.put("mimeType", item.mimeType)
                    itemObj.put("fileSizeBytes", item.fileSizeBytes)
                    itemObj.put("durationMs", item.durationMs)
                    itemObj.put("sortOrder", item.sortOrder)
                    itemObj.put("createdAt", item.createdAt)
                    itemObj.put("updatedAt", item.updatedAt)
                    itemsArray.put(itemObj)
                }
                ideaObj.put("items", itemsArray)
                ideasArray.put(ideaObj)
            }
            root.put("ideas", ideasArray)
            return root.toString(2)
        }

        fun deserializeIdeasFromJson(rawJson: String): List<IdeaWithItems> {
            val root = JSONObject(rawJson)
            val ideasArray = root.optJSONArray("ideas") ?: return emptyList()
            val result = mutableListOf<IdeaWithItems>()
            for (i in 0 until ideasArray.length()) {
                val obj = ideasArray.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim().ifEmpty { "فكرة مستعادة" }
                val now = System.currentTimeMillis()
                val idea = IdeaEntity(
                    title = title,
                    createdAt = obj.optLong("createdAt", now),
                    updatedAt = obj.optLong("updatedAt", now),
                    lastReviewedAt = obj.optLong("lastReviewedAt", now),
                    reminderDismissedAt = if (obj.has("reminderDismissedAt") && !obj.isNull("reminderDismissedAt")) {
                        obj.optLong("reminderDismissedAt")
                    } else null,
                    reminderEnabled = obj.optBoolean("reminderEnabled", true),
                    isPinned = obj.optBoolean("isPinned", false)
                )
                val items = mutableListOf<IdeaItemEntity>()
                val itemsArray = obj.optJSONArray("items")
                if (itemsArray != null) {
                    for (j in 0 until itemsArray.length()) {
                        val io = itemsArray.optJSONObject(j) ?: continue
                        val type = io.optString("type", IdeaItemType.TEXT)
                        if (type !in setOf(IdeaItemType.TEXT, IdeaItemType.IMAGE, IdeaItemType.AUDIO, IdeaItemType.FILE)) {
                            continue
                        }
                        items.add(
                            IdeaItemEntity(
                                ideaId = 0L,
                                type = type,
                                content = io.optString("content", ""),
                                filePath = io.optString("filePath", "").ifBlank { null },
                                displayName = io.optString("displayName", "").ifBlank { null },
                                mimeType = io.optString("mimeType", "").ifBlank { null },
                                fileSizeBytes = io.optLong("fileSizeBytes", 0L),
                                durationMs = io.optLong("durationMs", 0L),
                                sortOrder = io.optInt("sortOrder", j),
                                createdAt = io.optLong("createdAt", now),
                                updatedAt = io.optLong("updatedAt", now)
                            )
                        )
                    }
                }
                result.add(IdeaWithItems(idea = idea, items = items))
            }
            return result
        }
    }
}
