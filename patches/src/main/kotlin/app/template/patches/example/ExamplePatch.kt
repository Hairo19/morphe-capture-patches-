package app.template.patches.example

import com.android.tools.smali.dexlib2.Opcode
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.template.patches.shared.Constants.COMPATIBILITY_MESSENGER
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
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
    description = "Appends outgoing music-sticker XMA and music-picker search parameters to the Downloads capture log.",
    default = true
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    dependsOn(musicCaptureExtension)

    execute {
        val logger = "Lapp/template/extension/MusicCaptureLogger;"

        // Outgoing music sticker: the serialized XMA JSON is v38 immediately after C1AM.A0t.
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

        // Fresh search path. p3=query, p2=product, p5=page size, p6 selects this.A07 as cursor.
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
    }
}
