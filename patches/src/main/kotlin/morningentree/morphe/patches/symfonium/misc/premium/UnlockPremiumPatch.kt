package morningentree.morphe.patches.symfonium.misc.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructionsOrNull
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import morningentree.morphe.patches.symfonium.shared.Constants
import morningentree.morphe.util.getReference
import morningentree.morphe.util.returnEarly
import java.util.logging.Logger

@Suppress("unused")
val unlockPremiumPatch = bytecodePatch(
    name = "Unlock premium",
    description = "Unlocks all premium features and removes trial and beta expiration prompts.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        val logger = Logger.getLogger(this::class.java.name)

        val isLicensedMethod = IsLicensedFingerprint.method
        val isLicensedType = isLicensedMethod.definingClass

        val licensedState = IsLicensedFingerprint.instructionMatches.first()
            .getInstruction<WideLiteralInstruction>()
            .wideLiteral

        // Keep the persisted license-state flow pinned to the "licensed" value.
        LicenseStateWriterFingerprint.method
            .addInstructions(0, "const-wide p1, ${licensedState}L")

        // The encrypted key check is the online gate; report success immediately.
        LicenseKeyCheckFingerprint.method.addInstructions(
            0,
            """
                sget-object v0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;
                return-object v0
            """.trimIndent(),
        )

        // Hide the "Probably soon" trial expiration date in settings.
        TrialExpiryTextFingerprint.method.returnEarly(null)

        // Ignore the native verdict callback so it cannot flip the trial state.
        NativeVerdictHandlerFingerprint.method.returnEarly()

        // Locate the LicenseManager class: the only class outside FirebaseManager that calls
        // FirebaseManager.o()Z (LicenseManager.e() -> FirebaseManager.o()).
        var managerType: String? = null
        classDefForEach { classDef ->
            if (classDef.type == isLicensedType || managerType != null) return@classDefForEach
            val callsIsLicensed = classDef.methods.any { method ->
                method.implementation?.instructions?.any { instruction ->
                    val reference = instruction.getReference<MethodReference>()
                    reference != null &&
                        reference.definingClass == isLicensedType &&
                        reference.name == "o" &&
                        reference.parameterTypes.isEmpty() &&
                        reference.returnType == "Z"
                } == true
            }
            if (callsIsLicensed) managerType = classDef.type
        }
        val managerClassType = managerType
            ?: throw PatchException("Symfonium: license manager class not found")

        // Central "is licensed" check used by every premium gate and trial-expired check.
        // Returning true also prevents the initial unloaded state (-1) from showing a trial prompt.
        isLicensedMethod.returnEarly(true)

        // LicenseManager stores the build's "is beta" flag in its constructor. Force it to false
        // so Startup can never navigate to the "ExpiredBeta" screen ("This beta version has
        // expired. You need to update the application to continue to use it.").
        var betaFlagPatched = false
        classDefForEach { classDef ->
            if (classDef.type != managerClassType || betaFlagPatched) return@classDefForEach
            val constructor = mutableClassDefBy(classDef).methods.firstOrNull { it.name == "<init>" }
                ?: return@classDefForEach
            val instructions = constructor.instructionsOrNull?.toList() ?: return@classDefForEach
            val booleanStores = instructions.withIndex()
                .filter { it.value.opcode == Opcode.IPUT_BOOLEAN }
            if (booleanStores.size == 1) {
                val index = booleanStores.single().index
                val register = (instructions[index] as TwoRegisterInstruction).registerA
                val constOpcode = if (register < 16) "const/4" else "const/16"
                constructor.addInstruction(index, "$constOpcode v$register, 0x0")
                betaFlagPatched = true
            }
        }
        if (!betaFlagPatched) {
            throw PatchException("Symfonium: beta flag in license manager constructor not found")
        }

        // LicenseManager.a()/b() (trial availability / canStartNewPurchases) always true.
        TrialAvailabilityFingerprint.method.returnEarly(true)

        // Welcome screen trial buttons: after forcing "licensed" true they would still call the
        // online trial-start endpoint, which can answer EXPIRED and show the
        // "start.trial.expired" dialog. Pin the stored license-type comparison to 0x2e so the
        // handler takes the already-licensed path and navigates on without any trial request.
        val welcomeAction = WelcomeTrialActionFingerprint.method
        val welcomeInstructions = welcomeAction.instructionsOrNull?.toList()
            ?: throw PatchException("Symfonium: welcome trial action has no instructions")
        val licenseTypeGuardIndex = welcomeInstructions.indices.firstOrNull { index ->
            val instruction = welcomeInstructions[index]
            instruction.opcode == Opcode.CONST_16 &&
                (instruction as? NarrowLiteralInstruction)?.narrowLiteral == 0x2e &&
                welcomeInstructions.getOrNull(index + 1)?.opcode == Opcode.IF_NE
        } ?: throw PatchException("Symfonium: welcome trial license type guard not found")
        val comparedRegister =
            (welcomeInstructions[licenseTypeGuardIndex + 1] as TwoRegisterInstruction).registerA
        welcomeAction.addInstruction(
            licenseTypeGuardIndex + 1,
            "const/16 v$comparedRegister, 0x2e",
        )

        logger.info("Symfonium: premium unlocked; trial and beta expiration checks neutralized.")
    }
}
