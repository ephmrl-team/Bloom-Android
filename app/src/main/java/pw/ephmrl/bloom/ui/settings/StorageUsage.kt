package pw.ephmrl.bloom.ui.settings

import android.content.Context
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

data class StorageUsage(
    val documents: Long = 0,
    val temporary: Long = 0,
) {
    val total: Long
        get() = documents + temporary

    val formattedDocuments: String
        get() = formatBytes(documents)

    val formattedTemporary: String
        get() = formatBytes(temporary)

    val formattedTotal: String
        get() = formatBytes(total)
}

fun readStorageUsage(context: Context): StorageUsage = StorageUsage(
    documents = directorySize(context.filesDir),
    temporary = directorySize(context.cacheDir),
)

fun clearTemporaryFiles(context: Context) {
    context.cacheDir.listFiles()?.forEach { file ->
        runCatching { file.deleteRecursively() }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "0 KB"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var index = 0
    while (value >= 1024 && index < units.lastIndex) {
        value /= 1024
        index++
    }
    if (index == 0) return "$bytes B"
    val rounded = if (value >= 10) {
        value.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", value)
    }
    return "$rounded ${units[index]}"
}

private fun directorySize(directory: File): Long = runCatching {
    directory.walkTopDown()
        .filter { it.isFile }
        .sumOf { it.length() }
}.getOrDefault(0L)
