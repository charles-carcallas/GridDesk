package io.github.artcraftandroid.gridcraft.engine

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/** A user-pinned local or provider folder granted via SAF (`ACTION_OPEN_DOCUMENT_TREE`). */
data class PinnedFolder(
    val treeUri: String,
    val name: String,
    val subtitle: String,
    val added: Long,
)

/** One subfolder or supported document inside a browsed SAF folder. */
data class FolderEntry(
    val documentId: String,
    val uri: String,
    val name: String,
    val isDirectory: Boolean,
    val lastModified: Long,
    val sizeBytes: Long,
)

/** One breadcrumb segment inside the active folder tree. */
data class FolderCrumb(
    val documentId: String,
    val name: String,
)

/**
 * Persistence and SAF directory querying for pinned folders shown in GridDesk's Browse panel.
 * Kept as a small JSON file in app-private storage (same pattern as [RecentFiles]).
 */
class PinnedFolders(private val file: File, private val limit: Int = 12) {
    fun list(): List<PinnedFolder> = runCatching {
        if (!file.exists()) return emptyList()
        val arr = JSONArray(file.readText())
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val uri = o.optString("treeUri")
            val name = o.optString("name")
            if (uri.isBlank() || name.isBlank()) null
            else PinnedFolder(uri, name, o.optString("subtitle"), o.optLong("added"))
        }
    }.getOrDefault(emptyList())

    fun pin(folder: PinnedFolder): List<PinnedFolder> {
        val next = applyPin(list(), folder, limit)
        write(next)
        return next
    }

    fun unpin(treeUri: String): List<PinnedFolder> {
        val next = applyUnpin(list(), treeUri)
        write(next)
        return next
    }

    private fun write(items: List<PinnedFolder>) {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject()
                    .put("treeUri", item.treeUri)
                    .put("name", item.name)
                    .put("subtitle", item.subtitle)
                    .put("added", item.added),
            )
        }
        val tmp = File(file.parentFile, "${file.name}.tmp")
        tmp.writeText(arr.toString())
        check(tmp.renameTo(file)) { "Unable to store pinned folders" }
    }

    companion object {
        private val SUPPORTED_EXTENSIONS = setOf("xlsx", "xls", "ods", "csv", "tsv")
        private val SUPPORTED_MIMES = setOf(
            WorkbookFiles.XLSX_TYPE,
            "application/vnd.ms-excel",
            "application/vnd.oasis.opendocument.spreadsheet",
            "text/csv",
            "text/comma-separated-values",
            "text/tab-separated-values",
        )

        fun rootId(uri: Uri): String? {
            if (uri.scheme != "content" || uri.authority.isNullOrBlank() || !DocumentsContract.isTreeUri(uri)) return null
            return runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()?.takeIf { it.isNotBlank() }
        }

        fun applyPin(existing: List<PinnedFolder>, folder: PinnedFolder, limit: Int = 12): List<PinnedFolder> =
            (listOf(folder) + existing.filter { it.treeUri != folder.treeUri }).take(limit)

        fun applyUnpin(existing: List<PinnedFolder>, treeUri: String): List<PinnedFolder> =
            existing.filter { it.treeUri != treeUri }

        /** Whether a file inside a browsed folder is a document GridDesk can open. */
        fun isSupportedDocument(name: String, mimeType: String?): Boolean {
            if (name.isBlank() || name.startsWith(".") || name.startsWith("~$")) return false
            val ext = name.substringAfterLast('.', "").lowercase()
            if (ext.isNotEmpty()) return ext in SUPPORTED_EXTENSIONS
            return mimeType?.lowercase() in SUPPORTED_MIMES
        }

        /** Sort subfolders first (A–Z), then documents newest-first (tie-break A–Z). */
        fun sortEntries(entries: List<FolderEntry>): List<FolderEntry> =
            entries.sortedWith(
                compareByDescending<FolderEntry> { it.isDirectory }
                    .thenBy { if (it.isDirectory) it.name.lowercase() else "" }
                    .thenByDescending { if (it.isDirectory) 0L else it.lastModified }
                    .thenBy { it.name.lowercase() },
            )

        /** Resolve a friendly folder title and location subtitle for a SAF tree URI. */
        fun resolveFolderMeta(context: Context, treeUri: Uri): Pair<String, String> {
            val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            val queriedName = treeDocId?.let { id ->
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                runCatching {
                    context.contentResolver.query(
                        docUri,
                        arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                        null,
                        null,
                        null,
                    )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                }.getOrNull()
            }
            val pathFromId = treeDocId?.substringAfter(':', "")?.trim('/')
            val fallbackName = pathFromId?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "Folder"
            val name = queriedName?.takeIf { it.isNotBlank() } ?: fallbackName
            val place = RecentFiles.placeOf(context, treeUri)
            val parentPath = pathFromId?.substringBeforeLast('/', "")?.takeIf { it.isNotBlank() }?.replace("/", " » ")
            val subtitle = listOfNotNull(place, parentPath).joinToString(" » ").ifBlank { "This device" }
            return name to subtitle
        }

        /** List subfolders and supported documents under [parentDocumentId] inside [treeUri]. */
        fun listChildren(context: Context, treeUri: Uri, parentDocumentId: String): List<FolderEntry> {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
                DocumentsContract.Document.COLUMN_SIZE,
            )
            val out = mutableListOf<FolderEntry>()
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                val iId = c.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val iName = c.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val iMime = c.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val iMod = c.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val iSize = c.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                while (c.moveToNext()) {
                    val docId = if (iId >= 0) c.getString(iId) else continue
                    val name = if (iName >= 0) c.getString(iName) else continue
                    if (docId.isNullOrBlank() || name.isNullOrBlank() || name.startsWith(".")) continue
                    val mime = if (iMime >= 0) c.getString(iMime) else null
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    if (!isDir && !isSupportedDocument(name, mime)) continue
                    val modified = if (iMod >= 0 && !c.isNull(iMod)) c.getLong(iMod) else 0L
                    val size = if (iSize >= 0 && !c.isNull(iSize)) c.getLong(iSize) else 0L
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId).toString()
                    out.add(FolderEntry(docId, docUri, name, isDir, modified, size))
                }
            }
            ?: error("Folder provider unavailable")
            return sortEntries(out.distinctBy { it.documentId })
        }
    }
}
