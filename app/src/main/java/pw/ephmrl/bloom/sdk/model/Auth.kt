package pw.ephmrl.bloom.sdk.model

import org.json.JSONObject
import pw.ephmrl.bloom.sdk.internal.instantOrNull
import pw.ephmrl.bloom.sdk.internal.intOrNull
import pw.ephmrl.bloom.sdk.internal.objectOrNull
import pw.ephmrl.bloom.sdk.internal.stringOrNull
import java.time.Instant

data class RegisterResult(
    val userJson: ByteArray? = null,
    val rawRecoveryKey: String = "",
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RegisterResult) return false
        return userJson.contentEquals(other.userJson) && rawRecoveryKey == other.rawRecoveryKey
    }

    override fun hashCode(): Int = 31 * (userJson?.contentHashCode() ?: 0) + rawRecoveryKey.hashCode()
}

data class LoginResult(
    val userJson: ByteArray? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LoginResult) return false
        return userJson.contentEquals(other.userJson)
    }

    override fun hashCode(): Int = userJson?.contentHashCode() ?: 0
}

data class Session(
    val id: Int = 0,
    val token: String = "",
    val userId: String = "",
    val revokedAt: Instant? = null,
    val createdAt: Instant? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): Session = Session(
            id = json.intOrNull("id") ?: 0,
            token = json.stringOrNull("token") ?: "",
            userId = json.stringOrNull("user_id") ?: "",
            revokedAt = json.instantOrNull("revoked_at"),
            createdAt = json.instantOrNull("created_at"),
        )
    }
}

data class RegisterResponse(
    val token: String = "",
    val user: User? = null,
    val session: Session? = null,
) {
    companion object {
        fun fromJson(json: JSONObject): RegisterResponse = RegisterResponse(
            token = json.stringOrNull("token") ?: "",
            user = json.objectOrNull("user")?.let(User::fromJson),
            session = json.objectOrNull("session")?.let(Session::fromJson),
        )
    }
}

data class LoginChallenge(
    val challenge: String = "",
    val userId: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): LoginChallenge = LoginChallenge(
            challenge = json.stringOrNull("challenge") ?: "",
            userId = json.stringOrNull("user_id") ?: "",
        )
    }
}

data class BeginLoginResponse(
    val userId: String = "",
    val keys: KeysRequest? = null,
    val challenge: String = "",
) {
    companion object {
        fun fromJson(json: JSONObject): BeginLoginResponse = BeginLoginResponse(
            userId = json.stringOrNull("user_id") ?: "",
            keys = json.objectOrNull("keys")?.let(KeysRequest::fromJson),
            challenge = json.stringOrNull("challenge") ?: "",
        )
    }
}

data class FinishLoginRequest(
    val userId: String = "",
    val signature: String = "",
)
