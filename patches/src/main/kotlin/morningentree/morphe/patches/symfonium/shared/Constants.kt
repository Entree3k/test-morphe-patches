package morningentree.morphe.patches.symfonium.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

internal object Constants {
    val COMPATIBILITY = Compatibility(
        name = "Symfonium",
        packageName = "app.symfonik.music.player",
        apkFileType = ApkFileType.APKS,
        appIconColor = 0xE22728,
        targets = listOf(
            AppTarget("15.0.1"),
            AppTarget("15.1.0"),
            AppTarget("16.0.0"),
            AppTarget("14.0.0 TV"),
            AppTarget("15.1.0 TV"),
        ),
    )
}
