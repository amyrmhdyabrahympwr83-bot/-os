package com.example.orion.system

import android.content.Context
import android.webkit.MimeTypeMap
import java.io.File

data class WorkspaceEntry(
    val name: String,
    val absolutePath: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val mimeType: String,
    val childCount: Int = 0
)

class WorkspaceStorage(context: Context) {
    val rootDir: File = File(context.filesDir, "orion_workspace").apply { mkdirs() }

    val sections = listOf("Desktop", "Downloads", "Documents", "Pictures", "Music", "Videos")

    init {
        sections.forEach { File(rootDir, it).mkdirs() }
        seedStarterFilesIfMissing()
    }

    private fun seedStarterFilesIfMissing() {
        val welcomeDoc = File(rootDir, "Documents/README_ORION.txt")
        if (!welcomeDoc.exists()) {
            welcomeDoc.writeText(
                """
                ORION OS 12 Workspace
                =====================
                This folder lives inside ORION's authorized app-private storage.
                You can freely create, edit, copy, move, rename, and delete files here
                using File Explorer, Text Editor, or ORION Terminal.

                To browse external folders (Downloads, SD Card, etc.), click
                "Link SAF Folder" in File Explorer to grant scoped Android access.

                Hardware Note:
                Redmi 14C and similar devices vary in RAM, storage, and external
                display capabilities. Check Settings > About ORION OS and
                Settings > External Displays for live runtime diagnostics.
                """.trimIndent()
            )
        }
        val notesTemplate = File(rootDir, "Documents/Quick_Checklist.md")
        if (!notesTemplate.exists()) {
            notesTemplate.writeText(
                """
                # Daily Workspace Checklist
                - Review desktop widgets and performance profile
                - Connect USB/Bluetooth keyboard or mouse if available
                - Save important notes locally in ORION Notes
                - Try window snapping (drag to edges or use title-bar snap icon)
                """.trimIndent()
            )
        }
        val desktopShortcutInfo = File(rootDir, "Desktop/Workspace_Info.txt")
        if (!desktopShortcutInfo.exists()) {
            desktopShortcutInfo.writeText("Desktop workspace folder synced with ORION File Explorer.\n")
        }
    }

    fun resolveSafe(relativePath: String): File {
        val cleaned = relativePath.trim().trimStart('/').replace("..", "")
        val target = if (cleaned.isEmpty()) rootDir else File(rootDir, cleaned)
        val rootCanonical = rootDir.canonicalPath
        val targetCanonical = target.canonicalPath
        return if (targetCanonical == rootCanonical || targetCanonical.startsWith("$rootCanonical${File.separator}")) {
            target
        } else {
            rootDir
        }
    }

    fun relativeOf(file: File): String {
        val rootCanonical = rootDir.canonicalPath
        val targetCanonical = file.canonicalPath
        return if (targetCanonical == rootCanonical) ""
        else targetCanonical.removePrefix(rootCanonical).trimStart(File.separatorChar).replace(File.separatorChar, '/')
    }

    fun listDirectory(relativePath: String): List<WorkspaceEntry> {
        val dir = resolveSafe(relativePath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        val files = dir.listFiles() ?: return emptyList()
        return files.map { file ->
            WorkspaceEntry(
                name = file.name,
                absolutePath = file.absolutePath,
                relativePath = relativeOf(file),
                isDirectory = file.isDirectory,
                sizeBytes = if (file.isDirectory) 0L else file.length(),
                lastModified = file.lastModified(),
                mimeType = guessMimeType(file),
                childCount = if (file.isDirectory) file.listFiles()?.size ?: 0 else 0
            )
        }.sortedWith(compareByDescending<WorkspaceEntry> { it.isDirectory }.thenBy { it.name.lowercase() })
    }

    fun searchRecursive(query: String): List<WorkspaceEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val results = mutableListOf<WorkspaceEntry>()
        rootDir.walkTopDown().maxDepth(5).forEach { file ->
            if (file != rootDir && file.name.lowercase().contains(q)) {
                results.add(
                    WorkspaceEntry(
                        name = file.name,
                        absolutePath = file.absolutePath,
                        relativePath = relativeOf(file),
                        isDirectory = file.isDirectory,
                        sizeBytes = if (file.isDirectory) 0L else file.length(),
                        lastModified = file.lastModified(),
                        mimeType = guessMimeType(file),
                        childCount = if (file.isDirectory) file.listFiles()?.size ?: 0 else 0
                    )
                )
            }
        }
        return results
    }

    fun createFolder(parentRel: String, name: String): Result<WorkspaceEntry> {
        val safeName = name.trim().replace("/", "_").replace("\\", "_")
        if (safeName.isEmpty()) return Result.failure(IllegalArgumentException("Folder name cannot be empty"))
        val parent = resolveSafe(parentRel)
        val target = File(parent, safeName)
        if (target.exists()) return Result.failure(IllegalStateException("'$safeName' already exists"))
        return if (target.mkdirs()) {
            Result.success(toEntry(target))
        } else Result.failure(IllegalStateException("Could not create folder"))
    }

    fun createFile(parentRel: String, name: String, content: String = ""): Result<WorkspaceEntry> {
        val safeName = name.trim().replace("/", "_").replace("\\", "_")
        if (safeName.isEmpty()) return Result.failure(IllegalArgumentException("File name cannot be empty"))
        val parent = resolveSafe(parentRel)
        parent.mkdirs()
        val target = File(parent, safeName)
        if (target.exists()) return Result.failure(IllegalStateException("'$safeName' already exists"))
        return try {
            target.writeText(content)
            Result.success(toEntry(target))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun readText(relativePath: String): Result<String> {
        val file = resolveSafe(relativePath)
        if (!file.exists() || !file.isFile) return Result.failure(IllegalArgumentException("File not found"))
        return try {
            Result.success(file.readText())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun writeText(relativePath: String, content: String): Result<WorkspaceEntry> {
        val file = resolveSafe(relativePath)
        return try {
            file.parentFile?.mkdirs()
            file.writeText(content)
            Result.success(toEntry(file))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun rename(relativePath: String, newName: String): Result<WorkspaceEntry> {
        val safeName = newName.trim().replace("/", "_").replace("\\", "_")
        if (safeName.isEmpty()) return Result.failure(IllegalArgumentException("Name cannot be empty"))
        val src = resolveSafe(relativePath)
        if (!src.exists()) return Result.failure(IllegalArgumentException("Item does not exist"))
        val dst = File(src.parentFile ?: rootDir, safeName)
        if (dst.exists()) return Result.failure(IllegalStateException("'$safeName' already exists"))
        return if (src.renameTo(dst)) Result.success(toEntry(dst))
        else Result.failure(IllegalStateException("Rename failed"))
    }

    fun copyInto(srcRel: String, destFolderRel: String): Result<WorkspaceEntry> {
        val src = resolveSafe(srcRel)
        val destDir = resolveSafe(destFolderRel)
        if (!src.exists() || !destDir.isDirectory) return Result.failure(IllegalArgumentException("Invalid source or destination"))
        var candidate = File(destDir, src.name)
        var counter = 1
        while (candidate.exists()) {
            val base = src.nameWithoutExtension
            val ext = if (src.extension.isNotEmpty() && src.isFile) ".${src.extension}" else ""
            candidate = File(destDir, "$base ($counter)$ext")
            counter++
        }
        return try {
            src.copyRecursively(candidate, overwrite = false)
            Result.success(toEntry(candidate))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun moveInto(srcRel: String, destFolderRel: String): Result<WorkspaceEntry> {
        val src = resolveSafe(srcRel)
        val destDir = resolveSafe(destFolderRel)
        if (!src.exists() || !destDir.isDirectory) return Result.failure(IllegalArgumentException("Invalid source or destination"))
        val target = File(destDir, src.name)
        if (target.canonicalPath == src.canonicalPath) return Result.success(toEntry(src))
        if (target.canonicalPath.startsWith(src.canonicalPath + File.separator)) {
            return Result.failure(IllegalArgumentException("Cannot move a folder into itself"))
        }
        return try {
            if (src.renameTo(target)) {
                Result.success(toEntry(target))
            } else {
                src.copyRecursively(target, overwrite = true)
                src.deleteRecursively()
                Result.success(toEntry(target))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun delete(relativePath: String): Boolean {
        val target = resolveSafe(relativePath)
        if (target == rootDir || !target.exists()) return false
        return target.deleteRecursively()
    }

    fun totalWorkspaceSizeBytes(): Long {
        return try {
            rootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } catch (_: Exception) {
            0L
        }
    }

    fun folderSizeBytes(relativePath: String): Long {
        val target = resolveSafe(relativePath)
        return if (target.isFile) target.length()
        else target.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun toEntry(file: File) = WorkspaceEntry(
        name = file.name,
        absolutePath = file.absolutePath,
        relativePath = relativeOf(file),
        isDirectory = file.isDirectory,
        sizeBytes = if (file.isDirectory) 0L else file.length(),
        lastModified = file.lastModified(),
        mimeType = guessMimeType(file),
        childCount = if (file.isDirectory) file.listFiles()?.size ?: 0 else 0
    )

    companion object {
        fun guessMimeType(file: File): String {
            if (file.isDirectory) return "inode/directory"
            val ext = file.extension.lowercase()
            return when (ext) {
                "md", "txt", "log", "json", "xml", "kt", "py", "js", "html", "css", "csv" -> "text/plain"
                "jpg", "jpeg", "png", "webp", "gif" -> "image/$ext"
                "mp3", "wav", "ogg", "m4a", "flac" -> "audio/$ext"
                "mp4", "mkv", "webm", "mov" -> "video/$ext"
                else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
            }
        }

        fun formatBytes(bytes: Long): String {
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return "%.1f KB".format(kb)
            val mb = kb / 1024.0
            if (mb < 1024.0) return "%.1f MB".format(mb)
            return "%.2f GB".format(mb / 1024.0)
        }
    }
}
