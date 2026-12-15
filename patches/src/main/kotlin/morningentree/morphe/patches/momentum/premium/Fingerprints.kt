package morningentree.morphe.patches.momentum.premium

import app.morphe.patcher.Fingerprint

/**
 * Momentum's RevenueCat premium repository method. In 1.9.2 the RevenueCat SDK classes are
 * obfuscated, so anchor on the stable entitlement id "plus" and the method shape instead of
 * SDK class names: this is the suspend method returning Object, taking one object parameter,
 * and looking up `"plus"` in the entitlements map.
 *
 * The sibling boolean gate (`a(Continuation)`) calls this method and exposes the result to the
 * app's premium consumers - forcing that gate to return Boolean.TRUE unlocks every consumer.
 */
internal object IsPlusEntitlementFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    parameters = listOf("L"),
    strings = listOf("plus"),
)
