package app.hieu.patches.photos

import app.hieu.patches.shared.Constants.COMPATIBILITY_GOOGLE_PHOTOS
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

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
    }
}
