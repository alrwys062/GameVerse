package com.example.data.offline

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.ImportedGameEntity
import com.example.data.model.OfflineGameType
import com.example.data.repository.GameRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipInputStream

object GameImporter {

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        repository: GameRepository
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = queryFileName(context, uri) ?: "imported_game_${System.currentTimeMillis()}"
            val ext = fileName.substringAfterLast('.', "").lowercase()
            val cleanTitle = fileName.substringBeforeLast('.').ifBlank { fileName }
            val gameId = "imp_${UUID.randomUUID().toString().take(8)}"
            val targetDir = File(context.filesDir, "imported_games/$gameId").apply { mkdirs() }

            when (ext) {
                "zip" -> {
                    // Inspect & extract ZIP safely (prevent Zip-Slip)
                    val tempZip = File(targetDir, "archive.zip")
                    copyUriToFile(context, uri, tempZip)
                    val entries = unzipSafely(tempZip, targetDir)
                    val indexHtml = entries.firstOrNull {
                        it.equals("index.html", ignoreCase = true) ||
                            it.endsWith("/index.html", ignoreCase = true)
                    }
                    if (indexHtml != null) {
                        tempZip.delete()
                        val entity = ImportedGameEntity(
                            id = gameId,
                            title = cleanTitle,
                            gameType = OfflineGameType.IMPORTED_HTML5.name,
                            localPath = gameId,
                            entryFile = indexHtml.trimStart('/'),
                            fileSizeBytes = dirSize(targetDir)
                        )
                        repository.insertImportedGame(entity)
                        cleanTitle
                    } else {
                        // Treat as DOS bundle if it has DOS executables (.exe/.com/.bat), otherwise error unless valid
                        val hasDosExec = entries.any {
                            val lower = it.lowercase()
                            lower.endsWith(".exe") || lower.endsWith(".com") || lower.endsWith(".bat")
                        }
                        if (!hasDosExec) {
                            targetDir.deleteRecursively()
                            throw IllegalArgumentException(
                                "ملف ZIP لا يحتوي على index.html أو ملفات DOS (.exe/.bat)"
                            )
                        }
                        // Keep archive.zip for js-dos to mount directly, remove extracted preview files
                        targetDir.listFiles()?.forEach {
                            if (it.name != "archive.zip") it.deleteRecursively()
                        }
                        val entity = ImportedGameEntity(
                            id = gameId,
                            title = cleanTitle,
                            gameType = OfflineGameType.DOS_JSDOS.name,
                            localPath = gameId,
                            entryFile = "archive.zip",
                            fileSizeBytes = tempZip.length()
                        )
                        repository.insertImportedGame(entity)
                        cleanTitle
                    }
                }

                "jsdos" -> {
                    val destFile = File(targetDir, sanitizeFileName(fileName))
                    copyUriToFile(context, uri, destFile)
                    val entity = ImportedGameEntity(
                        id = gameId,
                        title = cleanTitle,
                        gameType = OfflineGameType.DOS_JSDOS.name,
                        localPath = gameId,
                        entryFile = destFile.name,
                        fileSizeBytes = destFile.length()
                    )
                    repository.insertImportedGame(entity)
                    cleanTitle
                }

                "swf" -> {
                    val destFile = File(targetDir, sanitizeFileName(fileName))
                    copyUriToFile(context, uri, destFile)
                    val entity = ImportedGameEntity(
                        id = gameId,
                        title = cleanTitle,
                        gameType = OfflineGameType.SWF_RUFFLE.name,
                        localPath = gameId,
                        entryFile = destFile.name,
                        fileSizeBytes = destFile.length()
                    )
                    repository.insertImportedGame(entity)
                    cleanTitle
                }

                "nes", "fds", "unif" -> saveRom(context, uri, targetDir, gameId, cleanTitle, fileName, OfflineGameType.ROM_NES, repository)
                "smc", "sfc", "fig", "swc" -> saveRom(context, uri, targetDir, gameId, cleanTitle, fileName, OfflineGameType.ROM_SNES, repository)
                "gba" -> saveRom(context, uri, targetDir, gameId, cleanTitle, fileName, OfflineGameType.ROM_GBA, repository)
                "md", "gen", "smd", "sms" -> saveRom(context, uri, targetDir, gameId, cleanTitle, fileName, OfflineGameType.ROM_GENESIS, repository)
                "iso", "chd", "pbp", "cue", "bin", "img" -> saveRom(context, uri, targetDir, gameId, cleanTitle, fileName, OfflineGameType.ROM_PS1, repository)

                else -> {
                    targetDir.deleteRecursively()
                    throw IllegalArgumentException(
                        "صيغة غير مدعومة (.$ext). الصيغ المدعومة: ZIP, SWF, JSDOS, NES, SMC/SFC, GBA, MD/GEN, ISO/CHD/PBP"
                    )
                }
            }
        }
    }

    private suspend fun saveRom(
        context: Context,
        uri: Uri,
        targetDir: File,
        gameId: String,
        cleanTitle: String,
        fileName: String,
        type: OfflineGameType,
        repository: GameRepository
    ): String {
        val destFile = File(targetDir, sanitizeFileName(fileName))
        copyUriToFile(context, uri, destFile)
        val entity = ImportedGameEntity(
            id = gameId,
            title = cleanTitle,
            gameType = type.name,
            localPath = gameId,
            entryFile = destFile.name,
            fileSizeBytes = destFile.length()
        )
        repository.insertImportedGame(entity)
        return cleanTitle
    }

    private fun copyUriToFile(context: Context, uri: Uri, dest: File) {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("تعذر قراءة الملف المحدد")
        input.use { inStream ->
            FileOutputStream(dest).use { outStream ->
                inStream.copyTo(outStream, bufferSize = 32 * 1024)
            }
        }
    }

    private fun unzipSafely(zipFile: File, destDir: File): List<String> {
        val extractedPaths = mutableListOf<String>()
        val canonicalDest = destDir.canonicalPath
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val outFile = File(destDir, entry.name)
                val canonicalOut = outFile.canonicalPath
                if (!canonicalOut.startsWith(canonicalDest + File.separator)) {
                    throw SecurityException("Invalid ZIP entry path: ${entry.name}")
                }
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        zis.copyTo(fos)
                    }
                    extractedPaths.add(entry.name)
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return extractedPaths
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun sanitizeFileName(name: String): String {
        return name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
    }

    private fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }
}
