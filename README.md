# Bloom Android

Kotlin-проект с Android-обёрткой вокруг Go-SDK `bloom-kit` (модуль
`github.com/ephmrl-team/bloom-root`). AAR собран через `gomobile bind` из того же
пакета `client`, который используется в iOS-приложении `~/dev/bloom-ios`.

## Что внутри

- `app/libs/BloomRoot.aar` — Android-биндинги Go-SDK (`gomobile bind -target=android`).
- `pw.ephmrl.bloom.sdk.BloomClient` — Kotlin-фасад над `client.BloomClient`.
- `pw.ephmrl.bloom.sdk.model.*` — модели, повторяющие
  `Bloom/State/Models/BloomRoot` из iOS (User, Chat, Message, события, ключи, запросы).
- `pw.ephmrl.bloom.sdk.BloomConfiguration` / `BloomStorage` — конфигурация и хранение
  32-байтового ключа БД в Android Keystore (аналог Keychain в iOS).
- `BloomSdk` + `BloomApplication` — инициализация один раз при старте процесса.
- `MainActivity` — минимальный экран, показывающий результат инициализации.

## Требования

- JDK 17
- Android SDK 36 (`compileSdk = 36`, `minSdk = 26`)
- Go 1.26+ и `gomobile` для пересборки AAR
- Android NDK (берётся последний из `$ANDROID_HOME/ndk`)

## Сборка AAR из bloom-kit

```bash
./scripts/build-sdk.sh
```

Скрипт использует `BLOOM_KIT_DIR` (по умолчанию `~/dev/bloom-kit`),
`ANDROID_HOME` (по умолчанию `~/Library/Android/sdk`) и последний NDK.
AAR уже лежит в репозитории, пересобирать нужно только после изменений Go-SDK.

## Сборка приложения

```bash
./gradlew :app:assembleDebug
```

`local.properties` с `sdk.dir` создаётся локально и не коммитится.

## Инициализация

`BloomApplication.onCreate()` уже вызывает:

```kotlin
BloomSdk.initialize(this)
```

Дальше клиент доступен как `BloomSdk.client`. Если инициализация не удалась,
причина лежит в `BloomSdk.initializationError`.

Ручной вариант:

```kotlin
val configuration = BloomConfiguration.production(context)
val client = BloomClient.create(configuration)
client.initialize()
```

`initialize()` синхронный, как в iOS: открывает зашифрованную SQLite-базу и логгер.
Если база от старой версии не открывается (`sqlite`/`schema`/`database` в ошибке),
она один раз удаляется и создаётся заново — как `BloomRootClient.initialize()` в iOS.

## Использование

Все сетевые методы — `suspend`, выполняются на `Dispatchers.IO`:

```kotlin
val client = BloomSdk.client ?: return

val result = client.register()          // RegisterResult(userJson, rawRecoveryKey)
val me = client.getMe()
val chats = client.getChats()
val messages = client.loadMessages(chatId = chats.first().id)

client.registerMessagesListener { message ->
    // вызывается на главном потоке
}
client.registerConnectionListener(object : BloomConnectionListener {
    override fun onConnected() = Unit
    override fun onDisconnected() = Unit
})
client.startChatsSync()
```

### Методы

| Группа | Методы |
| --- | --- |
| Auth | `register`, `login`, `restoreSession`, `updateCredentials`, `setToken`, `clearCredentials` |
| Users | `getMe`, `getOrFetchMe`, `getUser`, `searchUsers`, `editUser` |
| Chats | `createChat`, `getChats`, `getChatsData`, `getLocalChats`, `startChatsSync`, `stopChatsSync` |
| Messages | `loadMessages`, `syncMessages`, `loadThreadMessages`, `sendMessage`, `markMessagesSeen` |
| Presence | `openChat`, `closeChat`, `startTyping`, `stopTyping` |
| Exchange | `startExchangeSession`, `exchange`, `cancelExchange`, `generateExchangeFingerprint` |
| Push | `registerPushToken`, `unregisterPushToken` |
| Connection | `isWebSocketConnected`, `logFilePath`, `freeMemory`, `memoryUsage` |
| Listeners | `registerChatsListener`, `registerUserListener`, `registerMessagesListener`, `registerMessagesSeenListener`, `registerTypingListener`, `registerConnectionListener`, `registerReconnectListener`, `registerBackgroundErrorListener` |

### Модели

`User`, `RawChat`, `Chat`, `ChatReadState`, `ChatResponse`, `ChatNewEvent`,
`RawMessage`, `RawMessageWithReply`, `DecryptedMessage`, `MessageThreadInfo`,
`DecryptedMessageWithReply`, `MessageNewEvent`, `MessageSeenEvent`,
`TypingUpdateEvent`, `PresenceUpdateEvent`, `WsEvent`, `Handshake`,
`EncryptedSyncKey`, `EncryptedGroupKey`, `EncryptedKey`, `EncryptedKeys`,
`GetKeysResponse`, `PublicKeys`, `IdentityPublicKeys`, `IdentityKeysRequest`,
`KeysRequest`, `Session`, `RegisterResponse`, `RegisterResult`, `LoginResult`,
`LoginChallenge`, `BeginLoginResponse`, `FinishLoginRequest`, `EditRequest`,
`EditUserRequest`, `EditUserResponse`, `CreateChatRequest`, `CreateChatPayload`,
`GroupMember`, `GroupMemberRequest`, `SendMessageRequest`,
`MarkMessagesSeenRequest`, `MarkMessagesSeenResponse`, `ExchangeSession`,
`StartExchangeSessionResponse`, `BloomMemory`.

Модели парсят JSON вручную через `org.json`, потому что `gomobile` отдаёт
`byte[]` с JSON, а не типизированные объекты. Даты — `java.time.Instant?`,
необязательные поля не роняют разбор списка.

## Известные ограничения

- `client.RegisterPushToken` в Go-SDK пока жёстко отправляет `platform: "ios"`.
  Для FCM понадобится доработка `bloom-kit` (передать платформу параметром).
- `BloomRoot.aar` содержит нативные библиотеки под 4 ABI и весит ~49 МБ.
- Release-подпись в проекте не настроена; `assembleRelease` собирает unsigned APK.
- Визуального UI, кроме экрана статуса, пока нет: задача — рабочий фундамент SDK.
