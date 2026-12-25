package app.hieu.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi

object Constants {
    val COMPATIBILITY_GOOGLE_PHOTOS = Compatibility(
        name = "Google Photos",
        packageName = "com.google.android.apps.photos",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x4285F4,
        targets = listOf(
            AppTarget(
                version = "8.4.0.1038368332",
                versionCodes = mapOf(
                    SupportedAbi.ARM64_V8A to 52841751,
                    SupportedAbi.ARMEABI_V7A to 52841733,
                    SupportedAbi.X86 to 52841733,
                    SupportedAbi.X86_64 to 52841733,
                ),
            ),
            AppTarget(
                version = "8.3.0.1035852144",
                versionCodes = mapOf(
                    SupportedAbi.ARM64_V8A to 52801725,
                    SupportedAbi.ARMEABI_V7A to 52801725,
                    SupportedAbi.X86 to 52801725,
                    SupportedAbi.X86_64 to 52801725,
                ),
            ),
            AppTarget(
                version = "7.98.0.1001971222",
                versionCodes = mapOf(
                    SupportedAbi.ARM64_V8A to 52589059,
                    SupportedAbi.ARMEABI_V7A to 52589059,
                    SupportedAbi.X86 to 52589059,
                    SupportedAbi.X86_64 to 52589059,
                ),
            ),
            AppTarget(
                version = null,
                isExperimental = true,
            ),
        ),
    )
}
