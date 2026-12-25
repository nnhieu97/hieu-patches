package app.hieu.patches.photos

import app.hieu.patches.shared.Constants.COMPATIBILITY_GOOGLE_PHOTOS
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode

private const val EXTENSION_CLASS = "Lapp/hieu/extension/PhotosDcimFolderPatch;"

@Suppress("unused")
val googlePhotosDcimFolderClassificationPatch = bytecodePatch(
    name = "Fix DCIM folder classification",
    description = "Prevents non-Camera DCIM folders from being grouped as Camera.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_GOOGLE_PHOTOS)
    extendWith("extensions/extension.mpe")

    execute {
        LocalMediaInCameraFolderSetterFingerprint.method.addInstructions(
            0,
            """
                invoke-static {p0, p1}, $EXTENSION_CLASS->fixInCameraFolder(Ljava/lang/Object;Z)Z
                move-result p1
            """.trimIndent(),
        )

        LegacyDcimCameraFolderFingerprint.methodOrNull?.let { method ->
            // Do not overwrite an early return already injected by DcimBackupControlPatch.
            val firstTwoOpcodes = method.implementation?.instructions?.take(2)?.map { it.opcode }
            if (firstTwoOpcodes == listOf(Opcode.CONST_4, Opcode.RETURN)) {
                return@let
            }

            val pathRegister = if (AccessFlags.STATIC.isSet(method.accessFlags)) "p0" else "p1"
            method.addInstructions(
                0,
                """
                    invoke-static {$pathRegister}, $EXTENSION_CLASS->isCameraFolderPath(Ljava/lang/String;)Z
                    move-result $pathRegister
                    return $pathRegister
                """.trimIndent(),
            )
        }
    }
}
