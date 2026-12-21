package morningentree.morphe.patches.symfonium.misc.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction
import morningentree.morphe.patches.symfonium.shared.Constants
import morningentree.morphe.util.returnEarly

@Suppress("unused")
val unlockPremiumPatch = bytecodePatch(
    name = "Unlock premium",
    description = "Unlocks all premium features.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        val licensedStateLiteral = IsLicensedFingerprint.instructionMatches.first()
        val licensedState = licensedStateLiteral.getInstruction<WideLiteralInstruction>()
            .wideLiteral

        LicenseStateWriterFingerprint.method
            .addInstructions(0, "const-wide p1, ${licensedState}L")

        LicenseKeyCheckFingerprint.method.addInstructions(
            0,
            """
                sget-object v0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;
                return-object v0
            """.trimIndent(),
        )

        TrialExpiryTextFingerprint.method.returnEarly(null)

        NativeVerdictHandlerFingerprint.method.returnEarly()
    }
}
