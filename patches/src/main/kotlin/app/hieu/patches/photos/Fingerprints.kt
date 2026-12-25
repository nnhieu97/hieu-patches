package app.hieu.patches.photos

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.InstructionLocation.MatchAfterWithin
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import app.morphe.patcher.opcode
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private fun Method.referencesString(value: String) =
    implementation?.instructions?.any {
        ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == value
    } == true

private fun Method.referencesMethod(returnType: String, parameters: List<String>? = null) =
    implementation?.instructions?.any {
        ((it as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref ->
            ref.returnType == returnType && (parameters == null || ref.parameterTypes.toList() == parameters)
        } == true
    } == true

private fun Method.referencesVoidMethodWithSingleObjectParameter() =
    implementation?.instructions?.any {
        ((it as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref ->
            ref.returnType == "V" && ref.parameterTypes.size == 1 && ref.parameterTypes.first().startsWith("L")
        } == true
    } == true

private fun Method.referencesIntLiteral(value: Int) =
    implementation?.instructions?.any { it is NarrowLiteralInstruction && it.narrowLiteral == value } == true

private fun ClassDef.hasMethodReferencingString(value: String) = methods.any { it.referencesString(value) }

private fun ClassDef.findInCameraFolderBitmask(): Int {
    val buildMethod = methods.firstOrNull {
        it.referencesString("Missing required properties:") && it.referencesString(" inCameraFolder")
    } ?: return 32

    val instructions = buildMethod.implementation?.instructions?.toList().orEmpty()
    val stringIndex = instructions.indexOfFirst {
        ((it as? ReferenceInstruction)?.reference as? StringReference)?.string == " inCameraFolder"
    }
    if (stringIndex <= 0) return 32

    for (index in stringIndex - 1 downTo maxOf(0, stringIndex - 5)) {
        val literal = (instructions[index] as? NarrowLiteralInstruction)?.narrowLiteral
        if (literal != null && literal > 0 && (literal and (literal - 1)) == 0) {
            return literal
        }
    }

    return 32
}

internal object IpProtectionEnforcementFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string("should_enforce_ip_protection"),
        methodCall(
            name = "getBoolean",
            parameters = listOf("Ljava/lang/String;"),
            returnType = "Z",
            location = MatchAfterWithin(5),
        ),
        opcode(Opcode.MOVE_RESULT, MatchAfterImmediately()),
    ),
)

internal object IpProtectionManagerImplFingerprint : Fingerprint(
    name = "<clinit>",
    filters = listOf(
        string("IpProtectionManagerImpl"),
    ),
)

internal object IpProtectionCheckFingerprint : Fingerprint(
    classFingerprint = IpProtectionManagerImplFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "L",
    parameters = listOf("L"),
    filters = listOf(
        methodCall(
            parameters = listOf(),
            returnType = "Z",
            opcode = Opcode.INVOKE_INTERFACE,
        ),
        fieldAccess(
            definingClass = "Ljava/lang/Boolean;",
            name = "FALSE",
            opcode = Opcode.SGET_OBJECT,
        ),
        methodCall(
            parameters = listOf("Ljava/lang/Object;"),
            opcode = Opcode.INVOKE_STATIC,
            location = MatchAfterImmediately(),
        ),
    ),
)

internal object IsDcimFolderBackupControlDisabledFingerprint : Fingerprint(
    returnType = "Z",
    strings = listOf("/dcim", "/mars_files/"),
)

internal object LocalMediaInCameraFolderSetterFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Z"),
    custom = { method, classDef ->
        !classDef.type.startsWith("Lapp/hieu/extension/") &&
            classDef.hasMethodReferencingString("Missing required properties:") &&
            classDef.hasMethodReferencingString(" inCameraFolder") &&
            method.referencesIntLiteral(classDef.findInCameraFolderBitmask())
    },
)

internal object LegacyDcimCameraFolderFingerprint : Fingerprint(
    returnType = "Z",
    custom = { method, classDef ->
        !classDef.type.startsWith("Lapp/hieu/extension/") &&
            method.parameterTypes.firstOrNull() == "Ljava/lang/String;" &&
            method.referencesString("/dcim/")
    },
)

internal object InitializeFeaturesEnumFingerprint : Fingerprint(
    strings = listOf("com.google.android.apps.photos.NEXUS_PRELOAD"),
    custom = { _, classDef ->
        !classDef.type.startsWith("Lapp/hieu/extension/")
    },
)

internal object AccountValidityMonitorCheckFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf(),
    custom = { method, classDef ->
        classDef.hasMethodReferencingString("AccountValidityMonitor") &&
            classDef.hasMethodReferencingString("com.google.android.apps.photos.login.AccountValidityMonitor.CheckAccountTask") &&
            method.implementation?.instructions?.let { instructions ->
                instructions.any {
                    ((it as? ReferenceInstruction)?.reference as? FieldReference)?.let { ref ->
                        ref.name == "a" && ref.type == "I"
                    } == true
                } && method.referencesVoidMethodWithSingleObjectParameter()
            } == true
    },
)

internal object FrictionlessEligibilityFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "Z",
    parameters = listOf(),
    custom = { method, classDef ->
        classDef.hasMethodReferencingString("checkPlayServices") &&
            classDef.hasMethodReferencingString("ProvideFrctAccountTask") &&
            method.referencesMethod("Z", emptyList()) &&
            method.referencesMethod("V", listOf("I")) &&
            method.referencesIntLiteral(-1)
    },
)
