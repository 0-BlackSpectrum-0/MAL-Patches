package app.spectre.patches.theme

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.spectre.patches.misc.fixes.requiredFixesPatch
import app.spectre.patches.shared.Constants.COMPATIBILITY_MAL
import app.spectre.patches.shared.isMethodCall
import app.spectre.patches.shared.matchSingleStrict
import app.spectre.patches.shared.sharedExtensionPatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.util.logging.Logger

private const val MAL_WEB_DARK_CLASS = "Lapp/spectre/extension/MalWebDark;"

private data class NightColorSpec(
    val name: String,
    val expectedOldValue: String,
    val newValue: String,
)

/**
 * Single centralized palette table for AMOLED dark mode overrides.
 * Light theme (res/values/) is never modified; all edits target values-night/.
 */
private object Palette {
    const val PURE_BLACK = "#000000"
    const val HAIRLINE_DIVIDER = "#1a1a1a"
    const val SELECTED_STATE = "#2a2a2a"

    val existingNightColors = listOf(
        NightColorSpec("colorPrimaryDark", "#222222", PURE_BLACK),
        NightColorSpec("white", "#121212", PURE_BLACK),
        NightColorSpec("malOffWhite", "#171717", PURE_BLACK),
        NightColorSpec("listBackground", "#070707", PURE_BLACK),
        NightColorSpec("grayBackground", "#202020", PURE_BLACK),
        NightColorSpec("drawerBackground", "#272727", PURE_BLACK),
        NightColorSpec("elevatedHeaderBackground", "#272727", PURE_BLACK),
        NightColorSpec("settingsGroupBackground", "#272727", PURE_BLACK),
        NightColorSpec("settingsItemBackground", "#1e1e1e", PURE_BLACK),
        NightColorSpec("bottomNavBackground", "@color/colorPrimaryDark", PURE_BLACK),
        NightColorSpec("white50", "#80121212", "#80000000"),
        NightColorSpec("filter", "#801e1e1e", "#80000000"),
        NightColorSpec("forum_post_footer_background", "#454545", PURE_BLACK),
        NightColorSpec("forum_post_quote_background", "#383838", PURE_BLACK),
        NightColorSpec("divider", "#2e2e2e", HAIRLINE_DIVIDER),
        NightColorSpec("privacySettingSelected", "#656565", SELECTED_STATE),
    )

    /**
     * Colors defined only in values/colors.xml that leak dark grey onto Material/AppCompat
     * dark surfaces unless given explicit values-night/ overrides.
     */
    val missingNightSurfaceOverrides = linkedMapOf(
        "design_dark_default_color_background" to PURE_BLACK,
        "design_dark_default_color_surface" to PURE_BLACK,
        "cardview_dark_background" to PURE_BLACK,
        "background_material_dark" to PURE_BLACK,
        "background_floating_material_dark" to PURE_BLACK,
        "design_snackbar_background_color" to PURE_BLACK,
        "list_score_background" to "#f2000000",
        "profile_edit_icon_background" to "#99000000",
    )

    val materialDayNightStylesToFlatten = listOf(
        "Theme.MaterialComponents.DayNight",
        "Theme.MaterialComponents.DayNight.BottomSheetDialog",
        "Theme.MaterialComponents.DayNight.Dialog",
        "Theme.MaterialComponents.DayNight.Dialog.Alert",
        "Theme.MaterialComponents.DayNight.NoActionBar",
        "Theme.MaterialComponents.DayNight.NoActionBar.Bridge",
        "ThemeOverlay.MaterialComponents.DayNight.BottomSheetDialog",
    )

    val appCompatDayNightDialogStyles = listOf(
        "Theme.AppCompat.DayNight.Dialog",
        "Theme.AppCompat.DayNight.Dialog.Alert",
    )
}

private val amoledResourcePatch = resourcePatch {
    execute {
        val logger = Logger.getLogger("app.spectre.patches.AmoledThemePatch")

        // 1. Verify every candidate missing-night override exists in base res/values/colors.xml.
        val baseColorNames = HashSet<String>()
        document("res/values/colors.xml").use { baseDoc ->
            for (el in elementsByTag(baseDoc, "color")) {
                val n = el.getAttribute("name")
                if (n.isNotEmpty()) baseColorNames.add(n)
            }
        }
        for (name in Palette.missingNightSurfaceOverrides.keys) {
            if (name !in baseColorNames) {
                throw PatchException(
                    "Expected color '$name' missing from res/values/colors.xml."
                )
            }
        }

        var updatedExisting = 0
        var insertedMissing = 0
        document("res/values-night/colors.xml").use { nightDoc ->
            val root = nightDoc.documentElement
                ?: throw PatchException("res/values-night/colors.xml has no root element.")
            val byName = LinkedHashMap<String, Element>()
            for (el in elementsByTag(nightDoc, "color")) {
                val name = el.getAttribute("name")
                if (name.isNotEmpty()) byName[name] = el
            }

            // 2. Replace existing night colors with loud assertions.
            for (spec in Palette.existingNightColors) {
                val el = byName[spec.name]
                    ?: throw PatchException(
                        "Expected night color '${spec.name}' missing from res/values-night/colors.xml."
                    )
                val current = el.textContent?.trim() ?: ""
                if (current != spec.expectedOldValue && current != spec.newValue) {
                    throw PatchException(
                        "Night color '${spec.name}' had unexpected value '$current' " +
                            "(expected '${spec.expectedOldValue}' or '${spec.newValue}')."
                    )
                }
                if (current != spec.newValue) {
                    el.textContent = spec.newValue
                    updatedExisting++
                }
            }

            // 3. Insert/update Material & AppCompat dark surface overrides (night only).
            for ((name, newVal) in Palette.missingNightSurfaceOverrides) {
                val existing = byName[name]
                if (existing != null) {
                    if (existing.textContent?.trim() != newVal) {
                        existing.textContent = newVal
                        insertedMissing++
                    }
                } else {
                    val created = nightDoc.createElement("color")
                    created.setAttribute("name", name)
                    created.textContent = newVal
                    root.appendChild(created)
                    insertedMissing++
                }
            }
        }

        // 4. Disable Material elevation overlay greying in night DayNight styles only.
        var updatedStyles = 0
        document("res/values-night/styles.xml").use { stylesDoc ->
            val stylesByName = HashMap<String, Element>()
            for (el in elementsByTag(stylesDoc, "style")) {
                val n = el.getAttribute("name")
                if (n.isNotEmpty()) stylesByName[n] = el
            }

            for (styleName in Palette.materialDayNightStylesToFlatten) {
                val styleEl = stylesByName[styleName]
                    ?: throw PatchException(
                        "Expected DayNight style '$styleName' missing from res/values-night/styles.xml."
                    )
                var changed = false
                if (upsertStyleItem(stylesDoc, styleEl, "elevationOverlayEnabled", "false")) changed = true
                if (upsertStyleItem(stylesDoc, styleEl, "elevationOverlayColor", Palette.PURE_BLACK)) changed = true
                if (upsertStyleItem(stylesDoc, styleEl, "colorBackgroundFloating", Palette.PURE_BLACK)) changed = true
                if (changed) updatedStyles++
            }

            for (styleName in Palette.appCompatDayNightDialogStyles) {
                val styleEl = stylesByName[styleName]
                    ?: throw PatchException(
                        "Expected AppCompat DayNight style '$styleName' missing from res/values-night/styles.xml."
                    )
                if (upsertStyleItem(stylesDoc, styleEl, "colorBackgroundFloating", Palette.PURE_BLACK)) {
                    updatedStyles++
                }
            }
        }

        logger.info(
            "AmoledThemePatch(resources): updatedColors=$updatedExisting, " +
                "addedNightOverrides=$insertedMissing, updatedNightStyles=$updatedStyles"
        )
    }
}

@Suppress("unused")
val amoledThemePatch = bytecodePatch(
    name = "AMOLED black theme",
    description = "Replaces dark mode surfaces and MAL WebView pages with solid pure black (#000000), leaving light mode unchanged.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MAL)
    dependsOn(requiredFixesPatch, amoledResourcePatch, sharedExtensionPatch)

    execute {
        val logger = Logger.getLogger("app.spectre.patches.AmoledThemePatch")

        // 1. WebViewActivity.onCreate -> MalWebDark.prepareWebView(webView)
        val onCreateMatch = matchSingleStrict(WebViewActivityOnCreateFingerprint, "WebViewActivity.onCreate")
        val onCreateMethod = onCreateMatch.method
        val onCreateImpl = onCreateMethod.implementation
            ?: throw PatchException("WebViewActivity.onCreate has no implementation.")

        val setClientIdx = onCreateImpl.instructions.indexOfFirst { insn ->
            insn.opcode == Opcode.INVOKE_VIRTUAL &&
                isMethodCall(insn, "Landroid/webkit/WebView;", "setWebViewClient")
        }
        if (setClientIdx < 0) {
            throw PatchException("Could not locate WebView.setWebViewClient call in WebViewActivity.onCreate.")
        }

        val prepareRef = ImmutableMethodReference(
            MAL_WEB_DARK_CLASS,
            "prepareWebView",
            listOf("Landroid/webkit/WebView;"),
            "V"
        )
        val nextInsn = onCreateImpl.instructions.getOrNull(setClientIdx + 1)
        val alreadyPrepared = nextInsn != null &&
            isMethodCall(nextInsn, MAL_WEB_DARK_CLASS, "prepareWebView")
        if (!alreadyPrepared) {
            val webViewReg = (onCreateImpl.instructions[setClientIdx] as FiveRegisterInstruction).registerC
            val prepareInsn = if (webViewReg < 16) {
                BuilderInstruction35c(Opcode.INVOKE_STATIC, 1, webViewReg, 0, 0, 0, 0, prepareRef)
            } else {
                BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE, webViewReg, 1, prepareRef)
            }
            onCreateImpl.addInstruction(setClientIdx + 1, prepareInsn)
        }

        // 2. WebViewClient.onPageStarted & onPageFinished -> MalWebDark.inject(p1)
        val startedMatch = matchSingleStrict(
            WebViewClientOnPageStartedFingerprint,
            "WebViewActivity WebViewClient.onPageStarted"
        )
        val finishedMatch = matchSingleStrict(
            WebViewClientOnPageFinishedFingerprint,
            "WebViewActivity WebViewClient.onPageFinished"
        )

        var injectedCallbacks = 0
        for (match in listOf(startedMatch, finishedMatch)) {
            val method = match.method
            val first = method.implementation?.instructions?.firstOrNull()
            if (first != null && isMethodCall(first, MAL_WEB_DARK_CLASS, "inject")) {
                continue
            }
            method.addInstructions(
                0,
                """
                    invoke-static {p1}, $MAL_WEB_DARK_CLASS->inject(Landroid/webkit/WebView;)V
                """.trimIndent()
            )
            injectedCallbacks++
        }

        logger.info(
            "AmoledThemePatch(bytecode): hooked WebViewActivity.onCreate=${!alreadyPrepared}, " +
                "injectedWebCallbacks=$injectedCallbacks"
        )
    }
}

private fun elementsByTag(doc: Document, tag: String): List<Element> {
    val list = doc.getElementsByTagName(tag)
    val result = ArrayList<Element>(list.length)
    for (i in 0 until list.length) {
        val node = list.item(i)
        if (node is Element) result.add(node)
    }
    return result
}

private fun upsertStyleItem(doc: Document, styleEl: Element, itemName: String, value: String): Boolean {
    val items = styleEl.getElementsByTagName("item")
    for (i in 0 until items.length) {
        val node = items.item(i)
        if (node is Element && node.getAttribute("name") == itemName) {
            if (node.textContent?.trim() == value) {
                return false
            }
            node.textContent = value
            return true
        }
    }
    val item = doc.createElement("item")
    item.setAttribute("name", itemName)
    item.textContent = value
    styleEl.appendChild(item)
    return true
}
