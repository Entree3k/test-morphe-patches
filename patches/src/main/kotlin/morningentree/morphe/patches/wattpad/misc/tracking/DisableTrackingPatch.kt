package morningentree.morphe.patches.wattpad.misc.tracking

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import morningentree.morphe.patches.wattpad.shared.Constants
import morningentree.morphe.util.returnEarly
import org.w3c.dom.Element

private const val APPS_FLYER_LIB = "Lcom/appsflyer/AppsFlyerLib;"

private val trackingManifestPatch = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { doc ->
            val app = doc.getElementsByTagName("application").item(0) as Element
            for ((name, value) in mapOf(
                "firebase_crashlytics_collection_enabled" to "false",
                "firebase_sessions_enabled" to "false",
                "firebase_analytics_collection_enabled" to "false",
                "firebase_analytics_collection_deactivated" to "true",
                "google_analytics_adid_collection_enabled" to "false",
            )) {
                val metas = app.getElementsByTagName("meta-data")
                var existing: Element? = null
                for (i in 0 until metas.length) {
                    val m = metas.item(i) as? Element ?: continue
                    if (m.parentNode == app && m.getAttribute("android:name") == name) {
                        existing = m
                        break
                    }
                }
                val meta = existing ?: doc.createElement("meta-data").also {
                    it.setAttribute("android:name", name)
                    app.appendChild(it)
                }
                meta.removeAttribute("android:resource")
                meta.setAttribute("android:value", value)
            }
        }
    }
}

@Suppress("unused")
val disableTrackingPatch = bytecodePatch(
    name = "Disable tracking",
    description = "Stops Crashlytics, Firebase Sessions, AppsFlyer, comScore and Play Billing logging " +
        "from collecting usage data.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    dependsOn(trackingManifestPatch)

    execute {
        // AppsFlyer: the SDK init returns the instance unchanged, and start/logEvent become no-ops
        // on every AppsFlyerLib subclass.
        classDefForEach { classDef ->
            if (classDef.superclass != APPS_FLYER_LIB) return@classDefForEach
            mutableClassDefBy(classDef).methods.forEach { method ->
                if (method.implementation == null) return@forEach
                when {
                    method.name == "init" && method.returnType == APPS_FLYER_LIB ->
                        method.addInstruction(0, "return-object p0")
                    method.name == "start" && method.returnType == "V" ->
                        method.returnEarly()
                    method.name == "logEvent" && method.returnType == "V" ->
                        method.returnEarly()
                }
            }
        }

        // comScore startNative -> no-op.
        ComScoreStartFingerprint.method.returnEarly()

        // Play Billing logger -> no-op.
        PlayBillingLogFingerprint.method.returnEarly()
    }
}
