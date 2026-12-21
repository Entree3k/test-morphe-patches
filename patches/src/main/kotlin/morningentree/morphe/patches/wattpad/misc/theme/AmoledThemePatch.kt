package morningentree.morphe.patches.wattpad.misc.theme

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import morningentree.morphe.patches.wattpad.shared.Constants
import org.w3c.dom.Element
import org.w3c.dom.NodeList

private const val BLACK = "#ff000000"
private const val BLACK_ARGB = "0xff000000L"
private const val DAY_COLORS = "res/values/colors.xml"
private const val NIGHT_COLORS = "res/values-night/colors.xml"
private const val STYLES = "res/values/styles.xml"
private const val APP_THEME = "Theme.Wattpad.Base"
private val PAGE_COLORS = listOf("neutral_00", "neutral_00_solid", "currency_card_background_new")
private const val WINDOW_BACKGROUND_COLOR = "hx_amoled_window_background"
private const val DAY_WINDOW_BACKGROUND = "@android:color/background_material_light"
private const val COMPOSE_COLOR_FACTORY = "Landroidx/compose/ui/graphics/ColorKt;->Color(J)J"

private fun NodeList.findByName(name: String): Element {
    for (i in 0 until length) {
        val element = item(i) as? Element ?: continue
        if (element.getAttribute("name") == name) return element
    }
    throw PatchException("Could not find element with name: $name")
}

private fun appendColor(document: org.w3c.dom.Document, name: String, value: String) {
    val color = document.createElement("color") as Element
    color.setAttribute("name", name)
    color.textContent = value
    document.documentElement.appendChild(color)
}

private val amoledThemeResourcesPatch = resourcePatch {
    execute {
        document(NIGHT_COLORS).use { document ->
            val colors = document.getElementsByTagName("color")
            PAGE_COLORS.forEach { name ->
                colors.findByName(name).textContent = BLACK
            }
            appendColor(document, WINDOW_BACKGROUND_COLOR, BLACK)
        }

        document(DAY_COLORS).use { document ->
            appendColor(document, WINDOW_BACKGROUND_COLOR, DAY_WINDOW_BACKGROUND)
        }

        document(STYLES).use { document ->
            val style = document.getElementsByTagName("style").findByName(APP_THEME)
            val item = document.createElement("item") as Element
            item.setAttribute("name", "android:windowBackground")
            item.textContent = "@color/$WINDOW_BACKGROUND_COLOR"
            style.appendChild(item)
        }
    }
}

@Suppress("unused")
val amoledThemePatch = bytecodePatch(
    name = "AMOLED dark theme",
    description = "Replaces the dark theme background with pure black.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(amoledThemeResourcesPatch)

    execute {
        val method = ColorSchemeInitializerFingerprint.method
        val indices = ColorSchemeInitializerFingerprint.instructionMatches
            .map { it.index }
            .distinct()
            .sortedDescending()

        indices.forEach { index ->
            val register = method.getInstruction<OneRegisterInstruction>(index).registerA
            // The matched instruction is a sput-wide writing a Compose Color (J). Overwrite the
            // value register pair it consumes with pure black just before the store.
            method.addInstructions(
                index,
                """
                    const-wide v$register, $BLACK_ARGB
                    invoke-static/range { v$register .. v${register + 1} }, $COMPOSE_COLOR_FACTORY
                    move-result-wide v$register
                """.trimIndent(),
            )
        }
    }
}
