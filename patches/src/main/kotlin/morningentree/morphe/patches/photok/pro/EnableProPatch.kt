package morningentree.morphe.patches.photok.pro

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import morningentree.morphe.patches.photok.shared.Constants
import morningentree.morphe.util.returnEarly

@Suppress("unused")
val enableProPatch = bytecodePatch(
    name = "Unlock Photok Pro",
    description = "Unlocks Photok Pro features.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        // Seed / persisted Pro flag read.
        ProFeaturesPurchasedFingerprint.method.returnEarly(true)

        // Synchronous PurchaseService.get() gate (settings, onboarding, password attempts).
        PurchaseServiceGetFingerprint.method.returnEarly(true)

        // Reactive observe() flow: always emit true.
        ObserveProFlowFingerprint.method.addInstructions(
            0,
            """
                sget-object v0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;
                return-object v0
            """.trimIndent(),
        )

        // Prevent the Play Billing refresh from resetting Pro to false on launch.
        RefreshProStatusFingerprint.method.addInstructions(
            0,
            """
                sget-object v0, Lkotlin/Unit;->INSTANCE:Lkotlin/Unit;
                return-object v0
            """.trimIndent(),
        )

        // Dev-settings Pro override read used by the observed flow.
        DevSettingsOverrideHasProFingerprint.method.returnEarly(true)
    }
}
