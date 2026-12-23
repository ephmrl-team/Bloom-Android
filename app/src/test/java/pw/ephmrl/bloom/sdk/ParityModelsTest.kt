package pw.ephmrl.bloom.sdk

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pw.ephmrl.bloom.core.UsernameRules
import pw.ephmrl.bloom.sdk.model.ChatMuteState
import pw.ephmrl.bloom.sdk.model.ChatPinState
import pw.ephmrl.bloom.sdk.model.Draft
import pw.ephmrl.bloom.sdk.model.LinkPreviewState
import pw.ephmrl.bloom.sdk.model.MediaAttachment
import pw.ephmrl.bloom.sdk.model.MediaDownloadResult
import pw.ephmrl.bloom.sdk.model.MediaFileList
import pw.ephmrl.bloom.sdk.model.MediaQuota
import pw.ephmrl.bloom.sdk.model.MessageDeletedEvent
import pw.ephmrl.bloom.sdk.model.UnsentMessage
import pw.ephmrl.bloom.sdk.model.UnsentResendResult
import pw.ephmrl.bloom.sdk.model.User
import pw.ephmrl.bloom.sdk.model.UserBlockState
import java.time.Instant

class ParityModelsTest {
    @Test
    fun draftParsesFieldsAndMissingUpdatedAt() {
        val draft = Draft.fromJson(JSONObject("""{"chat_id":7,"content":"hello"}"""))
        assertEquals(7, draft.chatId)
        assertEquals("hello", draft.content)
        assertEquals(null, draft.updatedAt)
        val timed = Draft.fromJson(
            JSONObject("""{"chat_id":7,"content":"x","updated_at":"2026-01-02T03:04:05Z"}"""),
        )
        assertEquals(Instant.parse("2026-01-02T03:04:05Z"), timed.updatedAt)
    }

    @Test
    fun mediaAttachmentRoundTripsThroughJson() {
        val attachment = MediaAttachment(
            id = "abc",
            kind = "image",
            name = "photo.jpg",
            mimeType = "image/jpeg",
            size = 1024,
            width = 800,
            height = 600,
            thumbhash = "hash",
            waveform = listOf(1, 2, 3),
            fileUrl = "https://example.test/file",
            encryptedSize = 1040,
            chunkSize = 1024,
        )
        val parsed = MediaAttachment.fromJson(attachment.toJson())
        assertEquals(attachment, parsed)
        assertEquals(1024L, parsed.size)
        assertEquals(listOf(1, 2, 3), parsed.waveform)
    }

    @Test
    fun unsentMessageParsesAttachmentsAndPreview() {
        val json = JSONObject(
            """
            {
              "id": 42,
              "chat_id": 3,
              "reply_to": 9,
              "content": "caption",
              "client_message_id": "client-1",
              "timestamp": 1700000000000,
              "created_at": "2026-01-02T03:04:05Z",
              "attachments": [{"id":"m1","kind":"image","name":"a.jpg","mime_type":"image/jpeg","size":10,"file_url":"u"}],
              "preview": {"url":"https://example.test","title":"Title","site_name":"Site"}
            }
            """.trimIndent(),
        )
        val unsent = UnsentMessage.fromJson(json)
        assertEquals(42L, unsent.id)
        assertEquals(9, unsent.replyToId)
        assertEquals(1, unsent.attachments.size)
        assertEquals("Title", unsent.preview?.title)
        assertEquals("client-1", unsent.clientMessageId)
    }

    @Test
    fun linkPreviewStateParsesNestedPreviewImage() {
        val json = JSONObject(
            """
            {
              "chat_id": 5,
              "url": "https://example.test",
              "status": "ready",
              "preview": {
                "url": "https://example.test",
                "title": "T",
                "description": "D",
                "site_name": "S",
                "image": {"id":"img","kind":"image","name":"i.jpg","mime_type":"image/jpeg","size":5,"file_url":"u"}
              }
            }
            """.trimIndent(),
        )
        val state = LinkPreviewState.fromJson(json)
        assertEquals(LinkPreviewState.STATUS_READY, state.status)
        assertNotNull(state.preview?.image)
        assertEquals("img", state.preview?.image?.id)
    }

    @Test
    fun deletionEventParsesMessageIds() {
        val event = MessageDeletedEvent.fromJson(
            JSONObject(
                """{"type":"message.deleted","id":4,"chat_id":2,"message_ids":[10,11],"for_everyone":true,"deleted_at":"2026-01-02T03:04:05Z"}""",
            ),
        )
        assertEquals(listOf(10, 11), event.messageIds)
        assertTrue(event.forEveryone)
        assertNotNull(event.deletedAt)
    }

    @Test
    fun chatStateModelsParse() {
        assertTrue(ChatPinState.fromJson(JSONObject("""{"chat_id":1,"is_pinned":true}""")).isPinned)
        assertTrue(ChatMuteState.fromJson(JSONObject("""{"chat_id":1,"is_muted":true}""")).isMuted)
        val block = UserBlockState.fromJson(JSONObject("""{"user_id":"u1","is_blocked":true}"""))
        assertEquals("u1", block.userId)
        assertTrue(block.isBlocked)
    }

    @Test
    fun mediaQuotaAndFileListParse() {
        val quota = MediaQuota.fromJson(
            JSONObject(
                """{"total":{"limit":100,"used":30,"reserved":5,"remaining":65},"pending":1,"max_file_size":25,"max_blob_size":26,"max_pending":2}""",
            ),
        )
        assertEquals(65L, quota.total.remaining)
        assertEquals(26L, quota.maxBlobSize)
        val list = MediaFileList.fromJson(
            JSONObject(
                """{"items":[{"id":9,"file_url":"u","size":12,"attachment":{"id":"a","kind":"file","name":"n","mime_type":"text/plain","size":12,"file_url":"u"}}],"next_cursor":9,"has_more":true}""",
            ),
        )
        assertEquals(1, list.items.size)
        assertEquals("a", list.items.first().attachment?.id)
        assertTrue(list.hasMore)
        val download = MediaDownloadResult.fromJson(
            JSONObject("""{"path":"/tmp/a","size":12,"cached":true}"""),
        )
        assertTrue(download.cached)
        assertEquals(12L, download.size)
    }

    @Test
    fun unsentResendResultParsesSentAndFailed() {
        val result = UnsentResendResult.fromJson(
            JSONObject(
                """{"sent":[{"id":5,"chat_id":1,"content":"hi","author_id":"me","timestamp":1}],"failed":[{"id":6,"chat_id":1,"error":"offline"}]}""",
            ),
        )
        assertEquals(1, result.sent.size)
        assertEquals(5, result.sent.first().id)
        assertEquals("offline", result.failed.first().error)
    }

    @Test
    fun userParsesAvatarAndBlockedFields() {
        val user = User.fromJson(
            JSONObject("""{"id":"u","username":"name","avatar":"https://a","avatar_thumbhash":"h","is_blocked":true}"""),
        )
        assertEquals("https://a", user.avatar)
        assertEquals("h", user.avatarThumbhash)
        assertTrue(user.isBlocked)
        assertFalse(User().isBlocked)
    }

    @Test
    fun usernameRulesValidateAndNormalize() {
        assertEquals("bloom_user", UsernameRules.normalizeUsername("  @Bloom_User "))
        assertTrue(UsernameRules.isValidUsername("@Bloom_User"))
        assertFalse(UsernameRules.isValidUsername("ab"))
        assertFalse(UsernameRules.isValidUsername("bad name"))
        assertTrue(UsernameRules.isValidDisplayName("Bloom"))
        assertFalse(UsernameRules.isValidDescription("x".repeat(301)))
    }
}
