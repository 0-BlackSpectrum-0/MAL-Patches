package app.spectre.patches.links

import app.morphe.patcher.Fingerprint
import app.spectre.patches.shared.isMethodCall
import com.android.tools.smali.dexlib2.Opcode

/**
 * Matches HomeActivity's intent handler method (taking Intent -> void, calling Intent.getData(),
 * distinct from onNewIntent) rather than anchoring on obfuscated method letter names.
 */
internal object HandleIntentFingerprint : Fingerprint(
    definingClass = "Lnet/myanimelist/presentation/activity/HomeActivity;",
    returnType = "V",
    parameters = listOf("Landroid/content/Intent;"),
    custom = { method, _ ->
        method.name != "onNewIntent" &&
            method.implementation?.instructions?.any { insn ->
                insn.opcode == Opcode.INVOKE_VIRTUAL &&
                    isMethodCall(insn, "Landroid/content/Intent;", "getData")
            } == true
    }
)

/**
 * Anchors on ContinuousRequestValidator + "MultiOpen" string + ()Lkotlin/Unit; to remove
 * the 200ms post-construction rejection window that drops cold-start deep links.
 */
internal object ContinuousRequestValidatorMultiOpenFingerprint : Fingerprint(
    definingClass = "Lnet/myanimelist/presentation/ContinuousRequestValidator;",
    returnType = "Lkotlin/Unit;",
    parameters = emptyList(),
    strings = listOf("MultiOpen")
)

private const val WEB_VIEW_ACTIVITY_PREFIX = "Lnet/myanimelist/presentation/activity/WebViewActivity$"

/**
 * Anchors on the Rx/Coroutine Throwable error lambdas by stable outer prefix + (Throwable)V
 * signature, surviving R8 lambda renumbering between 2.3.15 ($1$3 / $setFab) and 2.3.16 ($1$2 / $fetch*Info).
 */
internal object WebViewFetchAnimeAndReloadFailureFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/Throwable;"),
    custom = { _, classDef ->
        classDef.type.startsWith("${WEB_VIEW_ACTIVITY_PREFIX}fetchAnimeAndReloadUrl$")
    }
)

internal object WebViewFetchMangaAndReloadFailureFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/Throwable;"),
    custom = { _, classDef ->
        classDef.type.startsWith("${WEB_VIEW_ACTIVITY_PREFIX}fetchMangaAndReloadUrl$")
    }
)

internal object WebViewLoadTokenFailureFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/Throwable;"),
    custom = { _, classDef ->
        classDef.type.startsWith("${WEB_VIEW_ACTIVITY_PREFIX}loadUrlWithOneTimeToken$")
    }
)

internal object WebViewFetchAnimeInfoFailureFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/Throwable;"),
    custom = { _, classDef ->
        classDef.type.startsWith("${WEB_VIEW_ACTIVITY_PREFIX}fetchAnimeInfo$") ||
            classDef.type.startsWith("${WEB_VIEW_ACTIVITY_PREFIX}setFab$1$")
    }
)

internal object WebViewFetchMangaInfoFailureFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/lang/Throwable;"),
    custom = { _, classDef ->
        classDef.type.startsWith("${WEB_VIEW_ACTIVITY_PREFIX}fetchMangaInfo$") ||
            classDef.type.startsWith("${WEB_VIEW_ACTIVITY_PREFIX}setFab$2$")
    }
)
