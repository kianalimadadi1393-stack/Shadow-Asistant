package com.example.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

data class SafFileItem(
    val uri: Uri,
    val documentId: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val isDirectory: Boolean
)

class FileAssistantManager(private val context: Context) {
    private val resolver = context.contentResolver

    fun persistTreePermission(treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { resolver.takePersistableUriPermission(treeUri, flags) }
    }

    suspend fun listChildren(treeUri: Uri, parentDocId: String? = null): Result<List<SafFileItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val docId = parentDocId ?: DocumentsContract.getTreeDocumentId(treeUri)
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
                val projection = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    DocumentsContract.Document.COLUMN_MIME_TYPE,
                    DocumentsContract.Document.COLUMN_SIZE,
                    DocumentsContract.Document.COLUMN_LAST_MODIFIED
                )
                val items = mutableListOf<SafFileItem>()
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext()) {
                        val cId = cursor.getString(idIdx)
                        val name = cursor.getString(nameIdx) ?: "unnamed"
                        val mime = cursor.getString(mimeIdx) ?: "application/octet-stream"
                        val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                        val modified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, cId)
                        items.add(
                            SafFileItem(
                                uri = docUri,
                                documentId = cId,
                                name = name,
                                mimeType = mime,
                                sizeBytes = size,
                                lastModifiedMs = modified,
                                isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR
                            )
                        )
                    }
                }
                items.sortedWith(compareByDescending<SafFileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
            }
        }

    suspend fun createFolder(treeUri: Uri, parentDocId: String?, folderName: String): Result<SafFileItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val docId = parentDocId ?: DocumentsContract.getTreeDocumentId(treeUri)
                val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                val created = DocumentsContract.createDocument(
                    resolver,
                    parentUri,
                    DocumentsContract.Document.MIME_TYPE_DIR,
                    folderName.trim()
                ) ?: throw IllegalStateException("Could not create folder")
                val createdId = DocumentsContract.getDocumentId(created)
                SafFileItem(created, createdId, folderName.trim(), DocumentsContract.Document.MIME_TYPE_DIR, 0L, System.currentTimeMillis(), true)
            }
        }

    suspend fun createTextFile(
        treeUri: Uri,
        parentDocId: String?,
        fileName: String,
        mimeType: String,
        content: String
    ): Result<SafFileItem> = withContext(Dispatchers.IO) {
        runCatching {
            val docId = parentDocId ?: DocumentsContract.getTreeDocumentId(treeUri)
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val created = DocumentsContract.createDocument(resolver, parentUri, mimeType, fileName.trim())
                ?: throw IllegalStateException("Could not create file")
            resolver.openOutputStream(created, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Cannot open output stream for file")
            val createdId = DocumentsContract.getDocumentId(created)
            SafFileItem(
                created,
                createdId,
                fileName.trim(),
                mimeType,
                content.toByteArray(Charsets.UTF_8).size.toLong(),
                System.currentTimeMillis(),
                false
            )
        }
    }

    suspend fun writeTextToUri(fileUri: Uri, content: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            resolver.openOutputStream(fileUri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: throw IllegalStateException("Cannot write to selected file")
        }
    }

    suspend fun readTextPreview(fileUri: Uri, maxChars: Int = 24_000): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = resolver.openInputStream(fileUri)
                    ?: throw IllegalStateException("Cannot open file")
                input.use { stream ->
                    val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
                    val buffer = StringBuilder()
                    val chunk = CharArray(1024)
                    var total = 0
                    while (total < maxChars) {
                        val read = reader.read(chunk)
                        if (read <= 0) break
                        val take = minOf(read, maxChars - total)
                        buffer.append(chunk, 0, take)
                        total += take
                    }
                    buffer.toString()
                }
            }
        }

    suspend fun renameDocument(itemUri: Uri, newName: String): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            DocumentsContract.renameDocument(resolver, itemUri, newName.trim())
                ?: throw IllegalStateException("Rename not supported by this provider")
        }
    }

    suspend fun deleteDocument(itemUri: Uri): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            DocumentsContract.deleteDocument(resolver, itemUri)
        }
    }

    suspend fun copyFileToFolder(
        source: SafFileItem,
        treeUri: Uri,
        targetFolderDocId: String,
        newName: String = source.name
    ): Result<SafFileItem> = withContext(Dispatchers.IO) {
        runCatching {
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, targetFolderDocId)
            val created = DocumentsContract.createDocument(resolver, parentUri, source.mimeType, newName)
                ?: throw IllegalStateException("Could not create destination file")
            resolver.openInputStream(source.uri)?.use { input ->
                resolver.openOutputStream(created)?.use { output ->
                    input.copyTo(output)
                } ?: throw IllegalStateException("Cannot write destination file")
            } ?: throw IllegalStateException("Cannot read source file")
            val createdId = DocumentsContract.getDocumentId(created)
            SafFileItem(created, createdId, newName, source.mimeType, source.sizeBytes, System.currentTimeMillis(), false)
        }
    }

    fun openFileWithSystem(item: SafFileItem): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(item.uri, item.mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
