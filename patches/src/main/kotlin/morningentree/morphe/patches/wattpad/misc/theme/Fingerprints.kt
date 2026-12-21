package morningentree.morphe.patches.wattpad.misc.theme

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.fieldAccess
import com.android.tools.smali.dexlib2.Opcode

internal const val COLOR_SCHEME_CLASS = "Lwp/wattpad/design/adl/tokens/color/ColorSchemeKt;"
private const val DARK_PAGE_COLOR = "neutral00Dark"
private const val DARK_SOLID_PAGE_COLOR = "neutral00SolidDark"

internal object ColorSchemeInitializerFingerprint : Fingerprint(
    definingClass = COLOR_SCHEME_CLASS,
    name = "<clinit>",
    filters = listOf(
        fieldAccess(definingClass = COLOR_SCHEME_CLASS, name = DARK_PAGE_COLOR, opcode = Opcode.SPUT_WIDE),
        fieldAccess(definingClass = COLOR_SCHEME_CLASS, name = DARK_SOLID_PAGE_COLOR, opcode = Opcode.SPUT_WIDE),
    ),
)
