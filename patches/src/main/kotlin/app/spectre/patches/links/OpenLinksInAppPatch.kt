package app.spectre.patches.links

import app.morphe.patcher.Fingerprint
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
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21s
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction
import com.android.tools.smali.dexlib2.util.MethodUtil
import java.util.logging.Logger

private val openLinksResourcePatch = resourcePatch {
    compatibleWith(COMPATIBILITY_MAL)

    execute {
        val manifestFile = get("AndroidManifest.xml")
        var content = manifestFile.readText(Charsets.UTF_8)
        val intentFilterXml = """            <intent-filter>
                <action android:name="android.intent.action.VIEW"/>
                <category android:name="android.intent.category.DEFAULT"/>
                <category android:name="android.intent.category.BROWSABLE"/>
                <data android:host="myanimelist.net" android:scheme="https"/>
                <data android:host="www.myanimelist.net" android:scheme="https"/>
                <data android:host="m.myanimelist.net" android:scheme="https"/>
                <data android:host="myanimelist.net" android:scheme="http"/>
                <data android:host="www.myanimelist.net" android:scheme="http"/>
                <data android:host="m.myanimelist.net" android:scheme="http"/>
            </intent-filter>"""

        if (!content.contains("<data android:host=\"myanimelist.net\" android:scheme=\"https\"/>")) {
            val target = "android:name=\"net.myanimelist.presentation.activity.HomeActivity\""
            val idx = content.indexOf(target)
            if (idx != -1) {
                val endAct = content.indexOf("</activity>", idx)
                if (endAct != -1) {
                    content = content.substring(0, endAct) + intentFilterXml + "\n        " + content.substring(endAct)
                    manifestFile.writeText(content, Charsets.UTF_8)
                }
            }
        }
    }
}

@Suppress("unused")
val openLinksInAppPatch = bytecodePatch(
    name = "Open links in app",
    description = "Opens myanimelist.net web links directly in the MyAnimeList app instead of an external browser.",
    default = true
) {
    compatibleWith(COMPATIBILITY_MAL)
    dependsOn(requiredFixesPatch, openLinksResourcePatch, sharedExtensionPatch)

    execute {
        val logger = Logger.getLogger("app.spectre.patches.OpenLinksInAppPatch")

        // 1. Rewrite external MAL URLs on HomeActivity intent handling with double-dispatch protection.
        val handleIntentMethod = matchSingleStrict(
            HandleIntentFingerprint,
            "HomeActivity intent handler"
        ).method
        val firstIntentInsn = handleIntentMethod.implementation?.instructions?.firstOrNull()
        var hookedIntent = false
        if (firstIntentInsn == null || !isMethodCall(firstIntentInsn, "Lapp/spectre/extension/MalUrlRouter;", "routeIntent")) {
            handleIntentMethod.addInstructions(
                0,
                """
                    invoke-static {p1}, Lapp/spectre/extension/MalUrlRouter;->routeIntent(Landroid/content/Intent;)V
                """.trimIndent()
            )
            hookedIntent = true
        }

        // 2. P1: Neutralize ContinuousRequestValidator 200ms post-construction MultiOpen window.
        val multiOpenMethod = matchSingleStrict(
            ContinuousRequestValidatorMultiOpenFingerprint,
            "ContinuousRequestValidator.MultiOpen"
        ).method
        val multiOpenImpl = multiOpenMethod.implementation
            ?: throw PatchException("ContinuousRequestValidator.MultiOpen has no implementation.")

        val delayIdx = multiOpenImpl.instructions.indexOfFirst { insn ->
            insn is WideLiteralInstruction && insn.wideLiteral == 200L
        }
        var patchedMultiOpen = false
        if (delayIdx >= 0) {
            val reg = (multiOpenImpl.instructions[delayIdx] as OneRegisterInstruction).registerA
            multiOpenImpl.replaceInstruction(delayIdx, BuilderInstruction21s(Opcode.CONST_WIDE_16, reg, 0))
            patchedMultiOpen = true
        } else {
            val alreadyZero = multiOpenImpl.instructions.any { insn ->
                insn is WideLiteralInstruction && insn.wideLiteral == 0L
            }
            if (!alreadyZero) {
                throw PatchException("Expected 200L constant in ContinuousRequestValidator.MultiOpen.")
            }
        }

        // 3. P2: Hook WebViewActivity detail/token API failure handlers to retry cleanly via recreate().
        val failureTargets: List<Pair<String, Fingerprint>> = listOf(
            "WebViewActivity\$fetchAnimeAndReloadUrl failure" to WebViewFetchAnimeAndReloadFailureFingerprint,
            "WebViewActivity\$fetchMangaAndReloadUrl failure" to WebViewFetchMangaAndReloadFailureFingerprint,
            "WebViewActivity\$loadUrlWithOneTimeToken failure" to WebViewLoadTokenFailureFingerprint,
            "WebViewActivity\$fetchAnimeInfo failure" to WebViewFetchAnimeInfoFailureFingerprint,
            "WebViewActivity\$fetchMangaInfo failure" to WebViewFetchMangaInfoFailureFingerprint,
        )

        var hookedFailureHandlers = 0
        for ((label, fp) in failureTargets) {
            val match = matchSingleStrict(fp, label)
            val method = match.method
            val impl = method.implementation
                ?: throw PatchException("$label has no implementation.")
            val paramRegs = MethodUtil.getParameterRegisterCount(method)
            val localRegs = impl.registerCount - paramRegs
            if (localRegs < 1) {
                throw PatchException("$label needs >=1 local register (found $localRegs).")
            }
            val activityField = match.classDef.fields.singleOrNull {
                it.type == "Lnet/myanimelist/presentation/activity/WebViewActivity;"
            } ?: throw PatchException("Could not locate WebViewActivity field in ${match.classDef.type}.")

            val insns = impl.instructions
            val alreadyHooked = insns.size >= 2 && isMethodCall(insns[1], "Lapp/spectre/extension/MalRetry;", "onFailure")
            if (!alreadyHooked) {
                method.addInstructions(
                    0,
                    """
                        iget-object v0, p0, ${match.classDef.type}->${activityField.name}:${activityField.type}
                        invoke-static {v0, p1}, Lapp/spectre/extension/MalRetry;->onFailure(Landroid/app/Activity;Ljava/lang/Throwable;)V
                    """.trimIndent()
                )
                hookedFailureHandlers++
            }
        }

        logger.info(
            "OpenLinksInAppPatch: hookedIntent=$hookedIntent, patchedMultiOpenDelay=$patchedMultiOpen, " +
                "hookedFailureHandlers=$hookedFailureHandlers/${failureTargets.size}"
        )
    }
}
