package app.spectre.patches.theme

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val WEB_VIEW_ACTIVITY = "Lnet/myanimelist/presentation/activity/WebViewActivity;"

/**
 * Anchors on WebViewActivity + onCreate(Bundle) + "FORCE_DARK" + "mal-android-app/"
 * and setWebViewClient call, independent of obfuscated member/local names.
 */
internal object WebViewActivityOnCreateFingerprint : Fingerprint(
    definingClass = WEB_VIEW_ACTIVITY,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
    strings = listOf("FORCE_DARK", "mal-android-app/"),
    custom = { method, _ ->
        method.implementation?.instructions?.any { insn ->
            insn.opcode == Opcode.INVOKE_VIRTUAL &&
                (insn as? ReferenceInstruction)?.reference?.let { ref ->
                    (ref as? MethodReference)?.let { mr ->
                        mr.definingClass == "Landroid/webkit/WebView;" &&
                            mr.name == "setWebViewClient"
                    }
                } == true
        } == true
    }
)

/**
 * Matches the WebViewClient subclass inside WebViewActivity by superclass + outer prefix + override name,
 * so R8 synthetic inner class suffixes ($2$1 vs $3$1) do not break matching.
 */
internal object WebViewClientOnPageStartedFingerprint : Fingerprint(
    name = "onPageStarted",
    returnType = "V",
    parameters = listOf("Landroid/webkit/WebView;", "Ljava/lang/String;", "Landroid/graphics/Bitmap;"),
    custom = { _, classDef ->
        classDef.superclass == "Landroid/webkit/WebViewClient;" &&
            classDef.type.startsWith("Lnet/myanimelist/presentation/activity/WebViewActivity$")
    }
)

/**
 * Matches the WebViewClient subclass's onPageFinished(WebView, String) override inside WebViewActivity.
 */
internal object WebViewClientOnPageFinishedFingerprint : Fingerprint(
    name = "onPageFinished",
    returnType = "V",
    parameters = listOf("Landroid/webkit/WebView;", "Ljava/lang/String;"),
    custom = { _, classDef ->
        classDef.superclass == "Landroid/webkit/WebViewClient;" &&
            classDef.type.startsWith("Lnet/myanimelist/presentation/activity/WebViewActivity$")
    }
)
