package morningentree.morphe.patches.splitwise.premium

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import morningentree.morphe.patches.splitwise.shared.Constants
import morningentree.morphe.util.clearBody
import morningentree.morphe.util.returnEarly

// Splitwise - Unlock Pro - v26.7.3
//
// All targets use fully-qualified non-obfuscated class paths.
//
// Layer 1: Core Pro entitlement (Person.isPro, onboarding isProUser)
// Layer 2: Central pro-feature gate (accessFeature -> grantFeatureAccess directly)
// Layer 3: Secondary feature flag gate (isSimpleFeatureEnabled, except admin/testing_tools)
// Layer 4: Receipt scanning + itemization feature status
// Layer 5: Upsell / paywall suppression (banner ads, account cards, settings upsells,
//          carousel chips, web paywall routing)

@Suppress("unused")
val splitwiseUnlockProPatch = bytecodePatch(
    name = "Unlock Pro",
    description = "Unlocks Splitwise Pro features (charts, receipt scanning, itemization, " +
        "default splits, transaction import), forces Person.isPro()=true, and suppresses " +
        "all upsell banners and paywall prompts in the Account, Activity, and Balances tabs.",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        // Layer 1: Core Pro entitlement.
        PersonIsProFingerprint.method.returnEarly(true)
        ImportedTransactionSourceOnboardingIsProUserFingerprint.method.returnEarly(true)

        // Layer 2: Central pro-feature gate.
        // Inject after setBaseFeatureName(p1) and setBaseNavigationKey(p2) so
        // grantFeatureAccess() sees both fields populated.
        AccessFeatureFingerprint.method.addInstructions(
            4,
            """
                invoke-direct {p0}, Lcom/Splitwise/SplitwiseMobile/features/shared/views/FeatureAdViewModel;->grantFeatureAccess()V
                return-void
            """.trimIndent(),
        )

        // Layer 3: Secondary boolean flag gate.
        // "admin" and "testing_tools" must stay false so the debug section stays hidden.
        IsSimpleFeatureEnabledFingerprint.method.apply {
            clearBody()
            addInstructions(
                0,
                """
                    const-string v0, "admin"
                    invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                    move-result v0
                    if-nez v0, :block
                    const-string v0, "testing_tools"
                    invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                    move-result v0
                    if-nez v0, :block
                    const/4 v0, 0x1
                    return v0
                    :block
                    const/4 v0, 0x0
                    return v0
                """.trimIndent(),
            )
        }

        // Layer 3b: Pro Account Card config -> null hides both upsell/pro cards.
        ProAccountCardGetProAdConfigurationFingerprint.method.returnEarly(null)
        ProAccountCardGetProSubscriptionConfigurationFingerprint.method.returnEarly(null)

        // Layer 4: Feature unlocks.
        ReceiptScanningGetEnabledFingerprint.method.returnEarly(true)
        ReceiptScanningGetVisibleFingerprint.method.returnEarly(true)
        ReceiptScanningGetScanFabVisibleFingerprint.method.returnEarly(true)
        ReceiptScanningGetHasScanTechniquesFingerprint.method.returnEarly(true)
        ReceiptScanningIsNativeScanFingerprint.method.returnEarly(true)
        ReceiptScanningIsServerScanFingerprint.method.returnEarly(true)

        ItemizationGetEnabledFingerprint.method.returnEarly(true)
        ItemizationGetVisibleFingerprint.method.returnEarly(true)

        // Layer 5: Upsell & paywall suppression.

        // Intercept getAdFeature(String): return a blank AdFeatureStatus (visible=false)
        // for known banner-ad feature names, otherwise fall through to normal loading.
        GetAdFeatureFingerprint.method.addInstructions(
            0,
            """
                const-string v0, "pro_root_screen_ad"
                invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :cond_0
                new-instance v0, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;
                invoke-direct { v0 }, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;-><init>()V
                return-object v0
                :cond_0
                const-string v0, "recent_activity_ad"
                invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :cond_1
                new-instance v0, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;
                invoke-direct { v0 }, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;-><init>()V
                return-object v0
                :cond_1
                const-string v0, "post_add_bill_ad"
                invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :cond_2
                new-instance v0, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;
                invoke-direct { v0 }, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;-><init>()V
                return-object v0
                :cond_2
                const-string v0, "pro_settings_ad"
                invoke-virtual { p1, v0 }, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :cond_3
                new-instance v0, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;
                invoke-direct { v0 }, Lcom/Splitwise/SplitwiseMobile/data/AdFeatureStatus;-><init>()V
                return-object v0
                :cond_3
            """.trimIndent(),
        )

        // Pro Account Card ("Get Splitwise Pro" upsell in Account tab).
        ProAccountCardGetVisibleFingerprint.method.returnEarly(false)

        // Pro/Duo Settings upsell banner.
        ProDuoSettingsUpsellGetVisibleFingerprint.method.returnEarly(false)

        // Pro/Duo Carousel upsell chips in friendship/group carousels.
        ProDuoCarouselGetVisibleFingerprint.method.returnEarly(false)
        ProDuoCarouselGetEnabledFingerprint.method.returnEarly(false)

        // Web paywall routing.
        WebViewNavigationKeyIsProFeatureFingerprint.method.returnEarly(false)
    }
}
