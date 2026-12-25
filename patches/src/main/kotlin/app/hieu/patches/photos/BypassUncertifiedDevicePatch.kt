package app.hieu.patches.photos

import app.hieu.patches.shared.Constants.COMPATIBILITY_GOOGLE_PHOTOS
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction

@Suppress("unused")
val bypassUncertifiedDevicePatch = patch(
    name = "Bypass Uncertified Device Check",
    description = "Disables IP protection / Play Protect uncertified enforcement in Google Photos.",
    default = true
) {
    compatibleWith(COMPATIBILITY_GOOGLE_PHOTOS)

    execute {
        val matches = IpProtectionEnforcementFingerprint.matchAll()
        if (matches.isEmpty()) {
            throw IllegalStateException("IpProtectionEnforcementFingerprint did not match any method.")
        }

        matches.forEach { match ->
            val moveResultMatch = match.instructionMatches[2]
            val register = moveResultMatch.getInstruction<OneRegisterInstruction>().registerA
            val constFalse = if (register < 16) {
                "const/4 v$register, 0x0"
            } else {
                "const/16 v$register, 0x0"
            }

            match.method.replaceInstruction(moveResultMatch.index, constFalse)
        }

        IpProtectionCheckFingerprint.let {
            val match = it.matchOrNull() ?: return@let
            val immediateFutureReference =
                (match.instructionMatches.last().instruction as ReferenceInstruction).reference
            match.method.addInstructions(
                0,
                """
                    sget-object v0, Ljava/lang/Boolean;->FALSE:Ljava/lang/Boolean;
                    invoke-static { v0 }, $immediateFutureReference
                    move-result-object v0
                    return-object v0
                """.trimIndent(),
            )
        }
    }
}
