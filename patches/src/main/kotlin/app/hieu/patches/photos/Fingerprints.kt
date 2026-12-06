package app.hieu.patches.photos

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.InstructionLocation.MatchAfterWithin
import app.morphe.patcher.methodCall
import app.morphe.patcher.opcode
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.Opcode

internal object IpProtectionEnforcementFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string("should_enforce_ip_protection"),
        methodCall(
            name = "getBoolean",
            parameters = listOf("Ljava/lang/String;"),
            returnType = "Z",
            location = MatchAfterWithin(5)
        ),
        opcode(Opcode.MOVE_RESULT, MatchAfterImmediately())
    )
)
