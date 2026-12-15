package morningentree.morphe.patches.photok.pro

import app.morphe.patcher.Fingerprint

/**
 * ProConfig.getProFeaturesPurchased() reads the persisted Pro flag
 * ("purchases^isPro", default false) from SharedPreferences.
 */
internal object ProFeaturesPurchasedFingerprint : Fingerprint(
    returnType = "Z",
    parameters = emptyList(),
    strings = listOf("purchases^isPro"),
)

/**
 * PurchaseService.get() exposes the current in-memory Pro state.
 * Photok keeps its app class/method names un-obfuscated, so target the
 * concrete Play Billing implementation directly.
 */
internal object PurchaseServiceGetFingerprint : Fingerprint(
    custom = { method, classDef ->
        classDef.type == "Ldev/leonlatsch/photok/pro/purchases/PlayBillingPurchaseService;" &&
            method.name == "get" &&
            method.returnType == "Z" &&
            method.parameterTypes.isEmpty()
    },
)

/**
 * observe() combines isProFlow with the dev-settings override through this
 * coroutine transform. Force every emission to true.
 */
internal object ObserveProFlowFingerprint : Fingerprint(
    custom = { method, classDef ->
        classDef.type == "Ldev/leonlatsch/photok/pro/purchases/PlayBillingPurchaseService\$observe\$2;" &&
            method.name == "invokeSuspend" &&
            method.returnType == "Ljava/lang/Object;"
    },
)

/**
 * refreshProStatus(...) re-queries Play Billing on app start and resets the
 * stored/local Pro state to false when no purchase is found. Skip it.
 */
internal object RefreshProStatusFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Lkotlin/coroutines/jvm/internal/ContinuationImpl;"),
    strings = listOf("purchases^isPro"),
)

/**
 * Dev-settings Pro override getter ("overrideHasPro"), used by the observed
 * Pro flow. Force it true as a belt-and-suspenders measure.
 */
internal object DevSettingsOverrideHasProFingerprint : Fingerprint(
    returnType = "Z",
    parameters = emptyList(),
    strings = listOf("overrideHasPro"),
)
