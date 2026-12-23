package pw.ephmrl.bloom.sdk.model

import org.json.JSONArray
import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.arrayOrNull
import pw.ephmrl.bloom.sdk.internal.booleanOrNull
import pw.ephmrl.bloom.sdk.internal.instantOrNull
import pw.ephmrl.bloom.sdk.internal.intOrNull
import pw.ephmrl.bloom.sdk.internal.longOrNull
import pw.ephmrl.bloom.sdk.internal.objectOrNull
import pw.ephmrl.bloom.sdk.internal.objects
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import java.time.Instant

data class MediaAttachment(
    val id: String = "",
    val kind: String = "",
    val name: String = "",
    val mimeType: String = "",
    val size: Long = 0,
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Long = 0,
    val thumbhash: String = "",
    val waveform: List<Int> = emptyList(),
    val fileUrl: String = "",
    val encryptedSize: Long = 0,
    val chunkSize: Int = 0,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("kind", kind)
        put("name", name)
        put("mime_type", mimeType)
        put("size", size)
        put("width", width)
        put("height", height)
        put("duration_ms", durationMs)
        put("thumbhash", thumbhash)
        if (waveform.isNotEmpty()) put("waveform", JSONArray(waveform))
        put("file_url", fileUrl)
        put("encrypted_size", encryptedSize)
        put("chunk_size", chunkSize)
    }

    companion object {
        fun fromJson(json: JSONObject): MediaAttachment = MediaAttachment(
            id = json.stringOrNull("id") ?: "",
            kind = json.stringOrNull("kind") ?: "",
            name = json.stringOrNull("name") ?: "",
            mimeType = json.stringOrNull("mime_type") ?: "",
            size = json.longOrNull("size") ?: 0,
            width = json.intOrNull("width") ?: 0,
            height = json.intOrNull("height") ?: 0,
            durationMs = json.longOrNull("duration_ms") ?: 0,
            thumbhash = json.stringOrNull("thumbhash") ?: "",
            waveform = json.arrayOrNull("waveform")?.let(::intList) ?: emptyList(),
            fileUrl = json.stringOrNull("file_url") ?: "",
            encryptedSize = json.longOrNull("encrypted_size") ?: 0,
            chunkSize = json.intOrNull("chunk_size") ?: 0,
        )

        private fun intList(array: JSONArray): List<Int> = buildList {
            for (index in 0 until array.length()) {
                when (val value = array.opt(index)) {
                    is Number -> add(value.toInt())
                    is String -> value.toIntOrNull()?.let(::add)
                }
            }
        }
    }
}

data class MediaUploadInput(
    val path: String,
    val name: String = "",
    val mimeType: String = "",
    val kind: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val durationMs: Long = 0,
    val thumbhash: String = "",
    val thumbnailData: String = "",
    val waveform: List<Int> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("path", path)
        put("name", name)
        put("mime_type", mimeType)
        put("kind", kind)
        put("width", width)
        put("height", height)
        put("duration_ms", durationMs)
        put("thumbhash", thumbhash)
        put("thumbnail_data", thumbnailData)
        if (waveform.isNotEmpty()) put("waveform", JSONArray(waveform))
    }
}

data class MediaQuotaPeriod(
    val limit: Long = 0,
    val used: Long = 0,
    val reserved: Long = 0,
    val remaining: Long = 0,
) {
    companion object {
        fun fromJson(json: JSONObject) = MediaQuotaPeriod(
            limit = json.longOrNull("limit") ?: 0,
            used = json.longOrNull("used") ?: 0,
            reserved = json.longOrNull("reserved") ?: 0,
            remaining = json.longOrNull("remaining") ?: 0,
        )
    }
}

data class MediaQuota(
    val total: MediaQuotaPeriod = MediaQuotaPeriod(),
    val pending: Int = 0,
    val maxFileSize: Long = 0,
    val maxBlobSize: Long = 0,
    val maxPending: Int = 0,
) {
    companion object {
        fun fromJson(json: JSONObject) = MediaQuota(
            total = json.objectOrNull("total")?.let(MediaQuotaPeriod::fromJson)
                ?: MediaQuotaPeriod(),
            pending = json.intOrNull("pending") ?: 0,
            maxFileSize = json.longOrNull("max_file_size") ?: 0,
            maxBlobSize = json.longOrNull("max_blob_size") ?: 0,
            maxPending = json.intOrNull("max_pending") ?: 0,
        )
    }
}

data class MediaFile(
    val id: Long = 0,
    val fileUrl: String = "",
    val size: Long = 0,
    val attachment: MediaAttachment? = null,
    val createdAt: Instant? = null,
    val confirmedAt: Instant? = null,
) {
    companion object {
        fun fromJson(json: JSONObject) = MediaFile(
            id = json.longOrNull("id") ?: 0,
            fileUrl = json.stringOrNull("file_url") ?: "",
            size = json.longOrNull("size") ?: 0,
            attachment = json.objectOrNull("attachment")?.let(MediaAttachment::fromJson),
            createdAt = json.instantOrNull("created_at"),
            confirmedAt = json.instantOrNull("confirmed_at"),
        )
    }
}

data class MediaFileList(
    val items: List<MediaFile> = emptyList(),
    val nextCursor: Long = 0,
    val hasMore: Boolean = false,
) {
    companion object {
        fun fromJson(json: JSONObject) = MediaFileList(
            items = json.arrayOrNull("items")?.objects()?.map(MediaFile::fromJson)
                ?: emptyList(),
            nextCursor = json.longOrNull("next_cursor") ?: 0,
            hasMore = json.booleanOrNull("has_more") ?: false,
        )
    }
}

data class MediaDownloadResult(
    val path: String = "",
    val size: Long = 0,
    val cached: Boolean = false,
) {
    companion object {
        fun fromJson(json: JSONObject) = MediaDownloadResult(
            path = json.stringOrNull("path") ?: "",
            size = json.longOrNull("size") ?: 0,
            cached = json.booleanOrNull("cached") ?: false,
        )
    }
}
