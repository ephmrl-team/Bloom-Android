package pw.ephmrl.bloom.sdk

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import pw.ephmrl.bloom.sdk.internal.BloomJson
import pw.ephmrl.bloom.sdk.internal.decodeObject
import pw.ephmrl.bloom.sdk.model.EditRequest
import pw.ephmrl.bloom.sdk.model.MediaAttachment
import pw.ephmrl.bloom.sdk.model.MediaUploadInput
import java.time.Instant

class MockBloomApiTest {
    private val fixedClock = { Instant.parse("2026-01-02T03:04:05Z") }

    @Test
    fun emptyScenarioStartsWithoutChatsAndAuthenticates() = runTest {
        val api = MockBloomApi(MockScenario.Empty, fixedClock)
        assertTrue(api.getChats().isEmpty())
        assertEquals("me", api.getMe().id)
        assertNotNull(api.login("key").userJson)
        assertTrue(api.searchUsers("any").isEmpty())
    }

    @Test
    fun largeScenarioBuildsChatsAndMessages() = runTest {
        val api = MockBloomApi(MockScenario.Large, fixedClock)
        assertEquals(30, api.getChats().size)
        val chat = api.getChats().first()
        assertFalse(api.loadMessages(chat.id).isEmpty())
        assertEquals(30, api.searchUsers("friend").size)
    }

    @Test
    fun errorScenarioFailsOperations() = runTest {
        val api = MockBloomApi(MockScenario.Error, fixedClock)
        try {
            api.getChats()
            fail("expected error")
        } catch (expected: BloomSdkException.OperationFailed) {
            assertNotNull(expected.cause)
        }
        assertFalse(api.isWebSocketConnected())
    }

    @Test
    fun sendMessageUpdatesHistoryAndNotifiesListener() = runTest {
        val api = MockBloomApi(MockScenario.Empty, fixedClock)
        val chat = api.createChat("peer-1")
        var delivered = 0
        api.registerMessagesListener { delivered++ }
        val sent = api.sendMessage(chat.id, -1, "hello", "client-1")
        assertEquals("hello", sent.content)
        assertEquals("me", sent.authorId)
        assertEquals(1, delivered)
        assertEquals(1, api.loadMessages(chat.id).size)
        assertEquals(sent.id, api.loadMessages(chat.id).first().id)
    }

    @Test
    fun draftsUnsentAndDeletionFlow() = runTest {
        val api = MockBloomApi(MockScenario.Empty, fixedClock)
        val chat = api.createChat("peer-1")
        assertEquals("draft", api.saveDraft(chat.id, "draft").content)
        assertEquals("draft", api.getDraft(chat.id).content)
        api.saveDraft(chat.id, "")
        assertEquals("", api.getDraft(chat.id).content)

        val sent = api.sendMessage(chat.id, -1, "bye", "c1")
        var deletedId = 0
        api.registerMessagesDeletedListener { deletedId = it.messageIds.first() }
        val event = api.deleteMessage(sent.id, "me")
        assertEquals(sent.id, event.messageIds.first())
        assertEquals(sent.id, deletedId)
        assertTrue(api.loadMessages(chat.id).isEmpty())

        val attachment = api.uploadMedia(MediaUploadInput(path = "/tmp/a", name = "a.jpg", kind = "image"))
        assertEquals("image", attachment.kind)
        assertNotNull(api.getMediaQuota())
        assertTrue(api.listMediaFiles().items.isEmpty())
    }

    @Test
    fun pinMuteBlockAndProfileEdit() = runTest {
        val api = MockBloomApi(MockScenario.Empty, fixedClock)
        val chat = api.createChat("peer-1")
        assertTrue(api.pinChat(chat.id).isPinned)
        assertFalse(api.unpinChat(chat.id).isPinned)
        assertTrue(api.muteChat(chat.id).isMuted)
        assertFalse(api.unmuteChat(chat.id).isMuted)
        assertTrue(api.blockUser("peer-1").isBlocked)
        assertTrue(api.isUserBlocked("peer-1"))
        assertEquals(1, api.getBlockedUsers().size)
        assertFalse(api.unblockUser("peer-1").isBlocked)
        val edited = api.editUser(EditRequest(hasDisplayName = true, displayName = "New"))
        assertEquals("New", edited.user?.displayName)
        assertEquals("New", api.getMe().displayName)
    }

    @Test
    fun boundedDecodingRejectsOversizedAndEmptyPayloads() {
        try {
            BloomJson.objectFrom(ByteArray(BloomJson.MAX_PAYLOAD_BYTES + 1))
            fail("expected size rejection")
        } catch (expected: IllegalArgumentException) {
            assertEquals("payload too large", expected.message)
        }
        try {
            decodeObject(null) { it }
            fail("expected missing payload")
        } catch (expected: BloomSdkException.MissingPayload) {
            // expected
        }
    }
}
