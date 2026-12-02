package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.MemoryItem
import java.io.File

object MemoryShareHelper {

    fun shareMemory(context: Context, memory: MemoryItem): Result<Unit> = runCatching {
        val summaryText = buildString {
            appendLine(memory.title)
            appendLine("${VaultFormatters.formatDateFull(memory.dateEpochDay)} · ${memory.category.label}")
            if (memory.description.isNotBlank()) {
                appendLine()
                appendLine(memory.description)
            }
            appendLine()
            append("Shared from Keepsake")
        }

        val authority = "${context.packageName}.fileprovider"
        val uris = ArrayList<Uri>()
        var singleMimeType: String? = null
        var mixedTypes = false

        memory.attachments.forEach { att ->
            val file = File(att.filePath)
            if (file.exists()) {
                val uri = FileProvider.getUriForFile(context, authority, file)
                uris.add(uri)
                val baseType = att.mimeType.substringBefore('/')
                if (singleMimeType == null) {
                    singleMimeType = att.mimeType
                } else if (singleMimeType!!.substringBefore('/') != baseType) {
                    mixedTypes = true
                }
            }
        }

        val intent = when {
            uris.isEmpty() -> {
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, memory.title)
                    putExtra(Intent.EXTRA_TEXT, summaryText)
                }
            }
            uris.size == 1 -> {
                Intent(Intent.ACTION_SEND).apply {
                    type = singleMimeType ?: "*/*"
                    putExtra(Intent.EXTRA_SUBJECT, memory.title)
                    putExtra(Intent.EXTRA_TEXT, summaryText)
                    putExtra(Intent.EXTRA_STREAM, uris.first())
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            else -> {
                Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = if (mixedTypes) "*/*" else "${singleMimeType!!.substringBefore('/')}/*"
                    putExtra(Intent.EXTRA_SUBJECT, memory.title)
                    putExtra(Intent.EXTRA_TEXT, summaryText)
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        }

        val chooser = Intent.createChooser(intent, "Share Memory").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
