package pw.ephmrl.bloom.sdk

import client.BloomClient as GoBloomClient
import pw.ephmrl.bloom.sdk.internal.decodeList
import pw.ephmrl.bloom.sdk.internal.decodeObject
import pw.ephmrl.bloom.sdk.internal.sdkCall
import pw.ephmrl.bloom.sdk.model.MediaAttachment
import pw.ephmrl.bloom.sdk.model.MediaDownloadResult
import pw.ephmrl.bloom.sdk.model.MediaFileList
import pw.ephmrl.bloom.sdk.model.MediaQuota
import pw.ephmrl.bloom.sdk.model.MediaUploadInput
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.sdk.model.UserBlockState

/** Media, avatar and user moderation wrappers over the Go SDK. */
internal class BloomParityMedia(private val sdk: GoBloomClient) {
    suspend fun uploadMedia(input: MediaUploadInput): MediaAttachment = sdkCall {
        decodeObject(sdk.uploadMediaJSON(null, input.toJson().toString()), MediaAttachment::fromJson)
    }

    suspend fun downloadMedia(
        attachment: MediaAttachment,
        destinationPath: String,
    ): MediaDownloadResult = sdkCall {
        decodeObject(
            sdk.downloadMediaJSON(null, attachment.toJson().toString(), destinationPath),
            MediaDownloadResult::fromJson,
        )
    }

    suspend fun getMediaQuota(): MediaQuota = sdkCall {
        decodeObject(sdk.getMediaQuota(null), MediaQuota::fromJson)
    }

    suspend fun listMediaFiles(limit: Int, beforeId: Long): MediaFileList = sdkCall {
        decodeObject(
            sdk.listMediaFiles(null, limit.toLong(), beforeId),
            MediaFileList::fromJson,
        )
    }

    suspend fun deleteMediaFile(uploadId: Long) = sdkCall {
        sdk.deleteMediaFile(null, uploadId)
        Unit
    }

    suspend fun deleteMediaAttachment(attachment: MediaAttachment) = sdkCall {
        sdk.deleteMediaAttachmentJSON(null, attachment.toJson().toString())
        Unit
    }

    suspend fun uploadAvatar(
        data: ByteArray,
        contentType: String,
        thumbhash: String?,
    ): User = sdkCall {
        val bytes = if (thumbhash.isNullOrBlank()) {
            sdk.uploadAvatar(null, data, contentType)
        } else {
            sdk.uploadAvatarWithThumbhash(null, data, contentType, thumbhash)
        }
        decodeObject(bytes, User::fromJson)
    }

    suspend fun deleteAvatar(): User = sdkCall {
        decodeObject(sdk.deleteAvatar(null), User::fromJson)
    }

    suspend fun getUserByUsername(username: String): User = sdkCall {
        decodeObject(sdk.getUserByUsername(null, username), User::fromJson)
    }

    suspend fun blockUser(userId: String): UserBlockState = sdkCall {
        decodeObject(sdk.blockUser(null, userId), UserBlockState::fromJson)
    }

    suspend fun unblockUser(userId: String): UserBlockState = sdkCall {
        decodeObject(sdk.unblockUser(null, userId), UserBlockState::fromJson)
    }

    suspend fun getBlockedUsers(): List<User> = sdkCall {
        decodeList(sdk.getBlockedUsers(null), User::fromJson)
    }

    suspend fun isUserBlocked(userId: String): Boolean = sdkCall {
        decodeObject(sdk.isUserBlocked(null, userId), UserBlockState::fromJson).isBlocked
    }

    suspend fun reportUser(userId: String, reason: String, details: String?) = sdkCall {
        sdk.reportUserReason(null, userId, reason)
        Unit
    }

    suspend fun deleteAccount() = sdkCall {
        sdk.deleteAccount(null)
    }
}
