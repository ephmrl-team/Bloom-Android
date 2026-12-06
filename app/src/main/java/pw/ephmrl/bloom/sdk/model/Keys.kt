package pw.ephmrl.bloom.sdk.model

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.objectOrNull
import pw.ephmrl.bloom.sdk.internal.stringOrNull

data class EncryptedSyncKey(
    val ciphertext: String = "",
    val nonce: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): EncryptedSyncKey = EncryptedSyncKey(
            ciphertext = json.stringOrNull("ciphertext") ?: "",
            nonce = json.stringOrNull("nonce") ?: "",
        )
    }
}

data class EncryptedKey(
    val version: String = "",
    val ciphertext: String = "",
    val nonce: String = "",
    val salt: String = "",
    val signature: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): EncryptedKey = EncryptedKey(
            version = json.stringOrNull("version") ?: "",
            ciphertext = json.stringOrNull("ciphertext") ?: "",
            nonce = json.stringOrNull("nonce") ?: "",
            salt = json.stringOrNull("salt") ?: "",
            signature = json.stringOrNull("signature") ?: "",
        )
    }
}

data class EncryptedGroupKey(
    val version: String = "",
    val ciphertext: String = "",
    val nonce: String = "",
    val salt: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): EncryptedGroupKey = EncryptedGroupKey(
            version = json.stringOrNull("version") ?: "",
            ciphertext = json.stringOrNull("ciphertext") ?: "",
            nonce = json.stringOrNull("nonce") ?: "",
            salt = json.stringOrNull("salt") ?: "",
        )
    }
}

data class Handshake(
    val version: String = "",
    val receiverCiphertext: String = "",
    val senderEphemeralX448: String = "",
    val senderSignature: String = "",
    val encryptedSyncKey: EncryptedSyncKey? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): Handshake = Handshake(
            version = json.stringOrNull("version") ?: "",
            receiverCiphertext = json.stringOrNull("receiver_ciphertext") ?: "",
            senderEphemeralX448 = json.stringOrNull("sender_ephemeral_x448") ?: "",
            senderSignature = json.stringOrNull("sender_signature") ?: "",
            encryptedSyncKey = json.objectOrNull("encrypted_sync_key")
                ?.let(EncryptedSyncKey::fromJson),
        )
    }
}

data class EncryptedKeys(
    val encryptedKey: EncryptedKey,
    val id: Int = 0,
    val type: String = "",
    val userId: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): EncryptedKeys = EncryptedKeys(
            encryptedKey = EncryptedKey.fromJson(json),
            id = json.optInt("id", 0),
            type = json.stringOrNull("type") ?: "",
            userId = json.stringOrNull("user_id") ?: "",
        )
    }
}

data class GetKeysResponse(
    val encryptedKey: EncryptedKey,
    val userId: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): GetKeysResponse = GetKeysResponse(
            encryptedKey = EncryptedKey.fromJson(json),
            userId = json.stringOrNull("user_id") ?: "",
        )
    }
}

data class PublicKeys(
    val mlKem768PublicKey: String = "",
    val x448PublicKey: String = "",
    val ed448PublicKey: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): PublicKeys = PublicKeys(
            mlKem768PublicKey = json.stringOrNull("ml_kem768_public_key") ?: "",
            x448PublicKey = json.stringOrNull("x448_public_key") ?: "",
            ed448PublicKey = json.stringOrNull("ed448_public_key") ?: "",
        )
    }
}

data class IdentityPublicKeys(
    val mlKem768PublicKey: String = "",
    val x448PublicKey: String = "",
    val ed448PublicKey: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): IdentityPublicKeys = IdentityPublicKeys(
            mlKem768PublicKey = json.stringOrNull("ml_kem768_public_key") ?: "",
            x448PublicKey = json.stringOrNull("x448_public_key") ?: "",
            ed448PublicKey = json.stringOrNull("ed448_public_key") ?: "",
        )
    }
}

data class IdentityKeysRequest(
    val encryptedSecretKeys: EncryptedKey,
    val publicKeys: IdentityPublicKeys,
) {
    companion object {
        fun fromJson(json: JSONObject): IdentityKeysRequest? {
            val encrypted = json.objectOrNull("encrypted_secret_keys") ?: return null
            val public = json.objectOrNull("public_keys") ?: return null
            return IdentityKeysRequest(
                encryptedSecretKeys = EncryptedKey.fromJson(encrypted),
                publicKeys = IdentityPublicKeys.fromJson(public),
            )
        }
    }
}

data class KeysRequest(
    val authLookupId: String = "",
    val identityKeys: IdentityKeysRequest? = null,
    val encryptedKey: EncryptedKey? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): KeysRequest = KeysRequest(
            authLookupId = json.stringOrNull("auth_lookup_id") ?: "",
            identityKeys = json.objectOrNull("identity_keys")
                ?.let(IdentityKeysRequest::fromJson),
            encryptedKey = json.objectOrNull("encrypted_master_key")
                ?.let(EncryptedKey::fromJson),
        )
    }
}
