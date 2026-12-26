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
