package app.template.patches.example

import com.android.tools.smali.dexlib2.Opcode
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.template.patches.shared.Constants.COMPATIBILITY_MESSENGER
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

// Load the runtime extension before injecting calls to MusicCaptureLogger.
private val musicCaptureExtension = patch(
    description = "Load Messenger music capture logger"
) {
    extendWith("extensions/extension.mpe")
}

@Suppress("unused", "DEPRECATION")
val messengerMusicCaptureFingerprints = bytecodePatch(
    name = "Messenger Music Capture",
    description = "Captures music-picker searches, song details, parsed song data, sender inputs and outgoing music-sticker XMA.",
    default = true
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    dependsOn(musicCaptureExtension)

    execute {
        val logger = "Lapp/template/extension/MusicCaptureLogger;"

        // Outgoing music sticker: serialized XMA JSON is v38 immediately after C1AM.A0t.
        val stickerMatch = OutgoingMusicStickerFingerprint.match(classDefBy("LX/2Ix;"))
        val stickerMethod = stickerMatch.method
        val stickerInstructions = stickerMethod.implementation?.instructions
            ?: error("Outgoing music-sticker method has no implementation")
        val stickerIndex = stickerInstructions.indexOfFirst { instruction ->
            if (instruction.opcode != Opcode.MOVE_RESULT_OBJECT ||
                (instruction as? OneRegisterInstruction)?.registerA != 38) false
            else {
                val index = stickerInstructions.indexOf(instruction)
                val previous = stickerInstructions.getOrNull(index - 1) as? ReferenceInstruction
                val reference = previous?.reference as? MethodReference
                previous?.opcode == Opcode.INVOKE_STATIC &&
                    reference?.definingClass == "LX/1AM;" && reference.name == "A0t"
            }
        }
        check(stickerIndex >= 0) { "Could not locate serialized music-sticker XMA result" }
        stickerMethod.addInstructionsAtControlFlowLabel(
            stickerIndex + 1,
            """
                move-object t0, v38
                invoke-static/range {t0 .. t0}, $logger->logSticker(Ljava/lang/String;)V
            """.trimIndent()
        )

        // Music-picker search. p3=query, p2=product, p5=page size, p6 selects this.A07 cursor.
        val searchMatch = MusicSearchFingerprint.match(classDefBy(
            "Lcom/facebook/presence/note/music/musicpicker/fetcher/MusicListGraphQLOptimalFetcher;"
        ))
        val searchMethod = searchMatch.method
        val searchInstructions = searchMethod.implementation?.instructions
            ?: error("Music-search method has no implementation")
        val searchIndex = searchInstructions.indexOfFirst { instruction ->
            instruction.opcode == Opcode.NEW_INSTANCE &&
                (instruction as? ReferenceInstruction)?.reference?.toString() == "LX/ilt;"
        }
        check(searchIndex >= 0) { "Could not locate fresh music-search coroutine allocation" }
        searchMethod.addInstructionsAtControlFlowLabel(
            searchIndex,
            """
                move-object t0, p3
                move-object t1, p2
                move/from16 t2, p5
                const/4 t3, 0x0
                if-eqz p6, :music_capture_cursor_ready
                move-object t3, p0
                iget-object t3, t3, Lcom/facebook/presence/note/music/musicpicker/fetcher/MusicListGraphQLOptimalFetcher;->A07:Ljava/lang/String;
                :music_capture_cursor_ready
                invoke-static/range {t0 .. t3}, $logger->logSearch(Ljava/lang/String;Ljava/lang/String;ILjava/lang/String;)V
            """.trimIndent()
        )

        // Song-details request. Log only the initial request path, before singletonList(songId).
        val detailsMatch = MusicSongDetailsFingerprint.match(classDefBy(
            "Lcom/facebook/xapp/messaging/feature/music/xma/datasource/MusicSongDetailsDataSourceImpl;"
        ))
        val detailsMethod = detailsMatch.method
        val detailsInstructions = detailsMethod.implementation?.instructions
            ?: error("Song-details method has no implementation")
        // This instance method has seven incoming registers including `this`;
        // p5 therefore maps to registerCount - 2.
        val detailsSongIdRegister = detailsMethod.implementation!!.registerCount - 2
        val detailsIndex = detailsInstructions.indexOfFirst { instruction ->
            if (instruction.opcode != Opcode.INVOKE_STATIC_RANGE) false
            else {
                val range = instruction as? RegisterRangeInstruction
                val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
                range?.startRegister == detailsSongIdRegister &&
                    range.registerCount == 1 &&
                    reference?.definingClass == "Ljava/util/Collections;" &&
                    reference.name == "singletonList"
            }
        }
        check(detailsIndex >= 0) {
            "Could not locate Collections.singletonList(p5 songId) in song-details method"
        }
        detailsMethod.addInstructionsAtControlFlowLabel(
            detailsIndex,
            """
                move-object t0, p3
                move-object t1, p4
                move-object t2, p5
                invoke-static {t0, t1, t2}, $logger->logSongDetailsRequest(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V
            """.trimIndent()
        )

        // MusicData is constructed for both picker search results and song-details results.
        val dataMatch = MusicDataFingerprint.match(classDefBy(
            "Lcom/facebook/presence/note/music/musicpicker/model/MusicData;"
        ))
        val dataMethod = dataMatch.method
        val dataInstructions = dataMethod.implementation?.instructions
            ?: error("MusicData constructor has no implementation")
        val dataReturnIndex = dataInstructions.indexOfLast {
            it.opcode == Opcode.RETURN_VOID
        }
        check(dataReturnIndex >= 0) { "Could not locate MusicData constructor return" }
        dataMethod.addInstructionsAtControlFlowLabel(
            dataReturnIndex,
            """
                move-object t0, p0
                invoke-static {t0}, $logger->logMusicData(Ljava/lang/Object;)V
            """.trimIndent()
        )

        // Sender inputs. The logger intentionally excludes R3O.A01 (ThreadKey).
        val senderMatch = MusicSenderFingerprint.match(classDefBy(
            "Lcom/facebook/messaging/music/xma/sender/msgr/MsgrMusicXmaSender;"
        ))
        val senderMethod = senderMatch.method
        val senderInstructions = senderMethod.implementation?.instructions
            ?: error("Music sender method has no implementation")
        check(senderInstructions.isNotEmpty()) { "Music sender method is empty" }
        senderMethod.addInstructionsAtControlFlowLabel(
            0,
            """
                move-object t0, p0
                move-object t1, p2
                invoke-static {t0, t1}, $logger->logSender(Ljava/lang/Object;Ljava/lang/String;)V
            """.trimIndent()
        )

        // Capture Java-side Mailbox callback fields before native dispatch.
        val mailboxMatch = MailboxDispatchFingerprint.match(classDefBy("LX/3vR;"))
        val mailboxMethod = mailboxMatch.method
        val mailboxInstructions = mailboxMethod.implementation?.instructions
            ?: error("Mailbox callback has no implementation")

        val dispatchIndex = mailboxInstructions.indexOfFirst { instruction ->
            if (instruction.opcode != Opcode.INVOKE_STATIC_RANGE) false
            else {
                val range = instruction as? RegisterRangeInstruction
                val reference = (instruction as? ReferenceInstruction)
                    ?.reference as? MethodReference
                range?.startRegister == 16 &&
                    range.registerCount == 45 &&
                    reference?.definingClass == "Lcom/facebook/core/mca/MailboxCoreJNI;" &&
                    reference.name == "dispatchVIIIJOOOOOOOOOOOOOOOOOOOOOOOOOOOOOOOOOOOOOOZ"
            }
        }

        check(dispatchIndex >= 0) {
            "Could not locate native Mailbox music dispatch"
        }

        mailboxMethod.addInstructionsAtControlFlowLabel(
            dispatchIndex,
            """
                move-object t0, p0
                invoke-static {t0}, $logger->logMailboxDispatch(Ljava/lang/Object;)V
                move-object t0, v22
                move-object t1, v59
                const/16 t2, 0x10
                invoke-static {t0, t1, t2}, $logger->logMailboxDispatchBoundary(Ljava/lang/Object;Ljava/lang/Object;I)V
            """.trimIndent()
        )

    }
}
