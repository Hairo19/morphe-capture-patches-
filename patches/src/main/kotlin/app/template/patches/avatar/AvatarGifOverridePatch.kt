package app.template.patches.avatar

import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.addInstructionsAtControlFlowLabel
import app.template.patches.shared.Constants.COMPATIBILITY_MESSENGER
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private val avatarGifExtension = patch(
    description = "Load external Messenger avatar GIF override"
) {
    extendWith("extensions/extension.mpe")
}

@Suppress("unused", "DEPRECATION")
val messengerAvatarGifOverride = bytecodePatch(
    name = "Messenger Avatar GIF Override",
    description = "Replaces Messenger avatar power-up GIFs with files stored in Downloads.",
    default = true
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    dependsOn(avatarGifExtension)

    execute {
        val match = AvatarPowerUpDecorationFingerprint.match(
            classDefBy(
                "Lcom/facebook/messaging/powerupsavatar/plugins/common/messagedecoration/AvatarPowerUpDecoration;"
            )
        )

        val method = match.method
        val instructions = method.implementation?.instructions
            ?: error("AvatarPowerUpDecoration method has no implementation")

        // Diagnostic at method entry, before Messenger's early-return checks.
        method.addInstructionsAtControlFlowLabel(
            0,
            "iget-object v0, p3, LX/1X0;->A0B:Landroid/content/Context;\n" +
            "invoke-static {v0}, Lapp/template/extension/AvatarGifOverride;->logEntry(Landroid/content/Context;)V"
        )

        val effectIndex = instructions.indexOfFirst { instruction ->
            if (instruction.opcode != Opcode.MOVE_RESULT_OBJECT ||
                (instruction as? OneRegisterInstruction)?.registerA != 5
            ) {
                false
            } else {
                val index = instructions.indexOf(instruction)
                val previous = instructions.getOrNull(index - 1)
                    as? ReferenceInstruction
                val reference = previous?.reference as? MethodReference

                previous?.opcode == Opcode.INVOKE_VIRTUAL &&
                    reference?.definingClass ==
                        "Lcom/facebook/messaging/powerups/model/MessagePowerup;" &&
                    reference.name == "A00" &&
                    reference.returnType == "LX/6rR;"
            }
        }

        check(effectIndex >= 0) {
            "Could not locate MessagePowerup.A00() result in AvatarPowerUpDecoration"
        }

        method.addInstructionsAtControlFlowLabel(
            effectIndex + 1,
            """
                iget-object v0, p3, LX/1X0;->A0B:Landroid/content/Context;
                invoke-static {v0, v5, v1}, Lapp/template/extension/AvatarGifOverride;->override(Landroid/content/Context;Ljava/lang/Enum;Landroid/net/Uri;)Landroid/net/Uri;
                move-result-object v1
            """.trimIndent()
        )
    }
}
