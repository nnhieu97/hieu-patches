package app.hieu.patches.photos

import app.hieu.patches.shared.Constants.COMPATIBILITY_GOOGLE_PHOTOS
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch

@Suppress("unused")
val googlePhotosDcimBackupControlPatch = bytecodePatch(
    name = "Enable DCIM folders backup control",
    description = "Allows controlling Camera and other DCIM folder backup individually.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_GOOGLE_PHOTOS)

    execute {
        IsDcimFolderBackupControlDisabledFingerprint.method.addInstructions(
            0,
            """
                const/4 v0, 0x0
                return v0
            """.trimIndent(),
        )
    }
}
