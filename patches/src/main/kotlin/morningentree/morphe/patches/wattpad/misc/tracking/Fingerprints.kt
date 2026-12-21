package morningentree.morphe.patches.wattpad.misc.tracking

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags

internal object PlayBillingLoggerFingerprint : Fingerprint(
    name = "<init>",
    parameters = listOf("Landroid/content/Context;"),
    filters = listOf(string("PLAY_BILLING_LIBRARY")),
)

internal object PlayBillingLogFingerprint : Fingerprint(
    classFingerprint = PlayBillingLoggerFingerprint,
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L"),
)

private const val COMSCORE_ANALYTICS = "Lcom/comscore/Analytics;"

internal object ComScoreStartFingerprint : Fingerprint(
    definingClass = COMSCORE_ANALYTICS,
    returnType = "V",
    filters = listOf(methodCall(definingClass = COMSCORE_ANALYTICS, name = "startNative")),
)
