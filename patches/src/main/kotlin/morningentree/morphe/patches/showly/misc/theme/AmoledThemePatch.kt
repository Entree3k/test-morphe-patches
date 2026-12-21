package morningentree.morphe.patches.showly.misc.theme

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourcePatch
import morningentree.morphe.patches.showly.shared.Constants
import org.w3c.dom.Element

private const val BLACK = "#000000"

private val COLOR_RESOURCE_NAMES = setOf(
    "colorBackground",
    "colorPrimaryDark",
)

private val APP_THEME_ITEM_NAMES = setOf(
    "colorCardBackground",
    "colorPlaceholderBackground",
)

@Suppress("unused")
val amoledThemePatch = resourcePatch(
    name = "AMOLED dark theme",
    description = "Replaces the dark theme background with pure black.",
) {
    compatibleWith(Constants.COMPATIBILITY)

    execute {
        var matched = 0

        document("res/values/colors.xml").use { document ->
            val resources = document.getElementsByTagName("resources").item(0) as Element
            val children = resources.childNodes
            for (i in 0 until children.length) {
                val node = children.item(i) as? Element ?: continue
                if (node.getAttribute("name") in COLOR_RESOURCE_NAMES) {
                    node.textContent = BLACK
                    matched++
                }
            }
        }

        document("res/values/styles.xml").use { document ->
            val resources = document.getElementsByTagName("resources").item(0) as Element
            val styles = resources.childNodes
            for (i in 0 until styles.length) {
                val style = styles.item(i) as? Element ?: continue
                if (style.nodeName != "style" || style.getAttribute("name") != "AppTheme") continue

                val items = style.childNodes
                for (j in 0 until items.length) {
                    val item = items.item(j) as? Element ?: continue
                    if (item.getAttribute("name") in APP_THEME_ITEM_NAMES) {
                        item.textContent = BLACK
                        matched++
                    }
                }
            }
        }

        if (matched == 0) {
            throw PatchException("No AMOLED theme color resources matched")
        }
    }
}
