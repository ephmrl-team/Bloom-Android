package pw.ephmrl.bloom.sdk

import client.BloomClient as GoBloomClient
import org.json.JSONArray
import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.decodeList
import pw.ephmrl.bloom.sdk.internal.decodeObject
import pw.ephmrl.bloom.sdk.internal.sdkCall
import pw.ephmrl.bloom.sdk.model.ChatMuteState
import pw.ephmrl.bloom.sdk.model.ChatPinState
import pw.ephmrl.bloom.sdk.model.DecryptedMessageWithReply
import pw.ephmrl.bloom.sdk.model.Draft
import pw.ephmrl.bloom.sdk.model.LinkPreviewState
import pw.ephmrl.bloom.sdk.model.MediaAttachment
import pw.ephmrl.bloom.sdk.model.MessageDeletedEvent
import pw.ephmrl.bloom.sdk.model.UnsentMessage
import pw.ephmrl.bloom.sdk.model.UnsentResendResult

/** Chat, message, draft, unsent and link-preview wrappers over the Go SDK. */
internal class BloomParityChat(private val sdk: GoBloomClient) {
    suspend fun deleteChat(chatId: Int, scope: String) = sdkCall {
        sdk.deleteChat(null, chatId.toLong(), scope)
        Unit
    }

    suspend fun pinChat(chatId: Int): ChatPinState = sdkCall {
        decodeObject(sdk.pinChat(null, chatId.toLong()), ChatPinState::fromJson)
    }

    suspend fun unpinChat(chatId: Int): ChatPinState = sdkCall {
        decodeObject(sdk.unpinChat(null, chatId.toLong()), ChatPinState::fromJson)
    }

    suspend fun muteChat(chatId: Int): ChatMuteState = sdkCall {
        decodeObject(sdk.muteChat(null, chatId.toLong()), ChatMuteState::fromJson)
    }

    suspend fun unmuteChat(chatId: Int): ChatMuteState = sdkCall {
        decodeObject(sdk.unmuteChat(null, chatId.toLong()), ChatMuteState::fromJson)
    }

    suspend fun sendWithAttachments(
        chatId: Int,
        replyToId: Int,
        caption: String,
        attachments: List<MediaAttachment>,
        clientMessageId: String,
    ): DecryptedMessageWithReply = sdkCall {
        val array = JSONArray().apply { attachments.forEach { put(it.toJson()) } }
        decodeObject(
            sdk.sendMessageWithAttachmentsJSON(
                null,
                chatId.toLong(),
                replyToId.toLong(),
                caption,
                array.toString(),
                clientMessageId,
            ),
            DecryptedMessageWithReply::fromJson,
        )
    }

    suspend fun deleteMessage(messageId: Int, scope: String): MessageDeletedEvent = sdkCall {
        decodeObject(
            sdk.deleteMessage(null, messageId.toLong(), scope),
            MessageDeletedEvent::fromJson,
        )
    }

    suspend fun syncMessageDeletions(chatId: Int) = sdkCall {
        sdk.syncMessageDeletions(null, chatId.toLong())
        Unit
    }

    suspend fun getDraft(chatId: Int): Draft = sdkCall {
        decodeObject(sdk.getDraft(chatId.toLong()), Draft::fromJson)
    }

    suspend fun saveDraft(chatId: Int, content: String): Draft = sdkCall {
        decodeObject(sdk.saveDraft(chatId.toLong(), content), Draft::fromJson)
    }

    suspend fun deleteDraft(chatId: Int) = sdkCall {
        sdk.deleteDraft(chatId.toLong())
        Unit
    }

    suspend fun getUnsentMessages(chatId: Int): List<UnsentMessage> = sdkCall {
        decodeList(sdk.getUnsentMessages(chatId.toLong()), UnsentMessage::fromJson)
    }

    suspend fun deleteUnsentMessage(id: Long) = sdkCall {
        sdk.deleteUnsentMessage(id)
        Unit
    }

    suspend fun resendUnsentMessage(id: Long): DecryptedMessageWithReply = sdkCall {
        decodeObject(sdk.resendUnsentMessage(null, id), DecryptedMessageWithReply::fromJson)
    }

    suspend fun resendUnsentMessages(chatId: Int): UnsentResendResult = sdkCall {
        decodeObject(
            sdk.resendUnsentMessages(null, chatId.toLong()),
            UnsentResendResult::fromJson,
        )
    }

    suspend fun updateLinkPreview(chatId: Int, url: String): LinkPreviewState = sdkCall {
        decodeObject(
            sdk.updateLinkPreview(chatId.toLong(), url),
            LinkPreviewState::fromJson,
        )
    }

    suspend fun getLinkPreview(chatId: Int): LinkPreviewState = sdkCall {
        decodeObject(sdk.getLinkPreview(chatId.toLong()), LinkPreviewState::fromJson)
    }

    suspend fun cancelLinkPreview(chatId: Int): LinkPreviewState = sdkCall {
        decodeObject(sdk.cancelLinkPreview(chatId.toLong()), LinkPreviewState::fromJson)
    }
}
