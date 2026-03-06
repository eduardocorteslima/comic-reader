package com.comicreader.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

object UriUtils {

    fun getDisplayName(context: Context, uri: Uri): String {
        return when (uri.scheme) {
            "content" -> {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && idx >= 0) {
                        cursor.getString(idx)
                    } else null
                } ?: uri.lastPathSegment ?: "Unknown"
            }
            else -> uri.lastPathSegment ?: "Unknown"
        }
    }

    fun stripExtension(name: String): String {
        val dotIndex = name.lastIndexOf('.')
        return if (dotIndex > 0) name.substring(0, dotIndex) else name
    }
}
