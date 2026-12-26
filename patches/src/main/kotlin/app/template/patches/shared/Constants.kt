package app.template.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.SupportedAbi

object Constants {
    val COMPATIBILITY_MESSENGER = Compatibility(
        name = "Messenger",
        packageName = "com.facebook.orca",
        apkFileType = ApkFileType.APK,
        appIconColor = 0xFF1877F2.toInt(),
        targets = listOf(
            AppTarget(
                version = "591.1.0.72.94",
                versionCodes = mapOf(SupportedAbi.ARMEABI_V7A to 348119580)
            )
        )
    )
}
