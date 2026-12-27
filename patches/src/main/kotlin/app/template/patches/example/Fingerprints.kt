package app.template.patches.example

import app.morphe.patcher.Fingerprint

object OutgoingMusicStickerFingerprint : Fingerprint(
    definingClass = "LX/2Ix;",
    name = "A06",
    returnType = "Lcom/google/common/util/concurrent/SettableFuture;",
    parameters = listOf(
        "LX/6sN;",
        "Lcom/facebook/messaging/model/messages/Message;",
        "LX/QuV;",
        "LX/5SW;",
        "Z",
        "Z"
    )
)

object MusicSearchFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/presence/note/music/musicpicker/fetcher/MusicListGraphQLOptimalFetcher;",
    name = "A00",
    returnType = "Ljava/lang/Object;",
    parameters = listOf(
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "LX/4It;",
        "I",
        "Z"
    )
)

object MusicSongDetailsFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/xapp/messaging/feature/music/xma/datasource/MusicSongDetailsDataSourceImpl;",
    name = "A00",
    returnType = "Ljava/lang/Object;",
    parameters = listOf(
        "Landroid/content/Context;",
        "Lcom/facebook/auth/usersession/FbUserSession;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "LX/4It;"
    )
)

object MusicDataFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/presence/note/music/musicpicker/model/MusicData;",
    name = "<init>",
    returnType = "V",
    parameters = listOf(
        "Ljava/lang/Long;",
        "Ljava/lang/Long;",
        "Ljava/lang/Long;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "Ljava/util/List;",
        "J",
        "J",
        "Z",
        "Z",
        "Z"
    )
)

object MusicSenderFingerprint : Fingerprint(
    definingClass = "Lcom/facebook/messaging/music/xma/sender/msgr/MsgrMusicXmaSender;",
    name = "A01",
    returnType = "V",
    parameters = listOf(
        "LX/R3O;",
        "Lcom/facebook/messaging/music/xma/sender/msgr/MsgrMusicXmaSender;",
        "Ljava/lang/String;"
    )
)


object MailboxDispatchFingerprint : Fingerprint(
    definingClass = "LX/3vR;",
    name = "onCompletion",
    returnType = "V",
    parameters = listOf("Ljava/lang/Object;")
)
