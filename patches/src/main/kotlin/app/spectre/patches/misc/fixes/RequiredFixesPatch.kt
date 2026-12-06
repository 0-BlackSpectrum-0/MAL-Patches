package app.spectre.patches.misc.fixes

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.resourcePatch
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.util.logging.Logger

private val SPLIT_META_DATA_NAMES = setOf(
    "com.android.vending.splits.required",
    "com.android.vending.splits",
    "com.android.vending.derived.apk.id",
)

private val COMPONENT_TAGS = listOf("activity", "service", "receiver", "provider")

/**
 * Internal always-on dependency patch for MyAnimeList 2.3.16+ (XAPK) and 2.3.15:
 * 1. Strips Play Store split metadata/attributes so merged bundles install cleanly.
 * 2. Removes PairIP license-check components/permission (unused by app bytecode).
 *
 * Unnamed [resourcePatch] so Morphe Manager treats it as a hidden dependency rather
 * than a user-facing toggle. Idempotent on monolithic 2.3.15 APKs.
 */
internal val requiredFixesPatch = resourcePatch {
    execute {
        val logger = Logger.getLogger("app.spectre.patches.RequiredFixesPatch")

        var removedSplitAttrs = 0
        var removedSplitMeta = 0
        var removedPairIpComponents = 0
        var removedCheckLicensePerm = 0

        document("AndroidManifest.xml").use { doc ->
            val manifest = doc.documentElement
            if (manifest == null || manifest.tagName != "manifest") {
                throw PatchException("AndroidManifest.xml missing root <manifest> element.")
            }
            if (doc.getElementsByTagName("application").length == 0) {
                throw PatchException("AndroidManifest.xml missing <application> element.")
            }

            if (removeAndroidAttr(manifest, "requiredSplitTypes")) removedSplitAttrs++
            if (removeAndroidAttr(manifest, "splitTypes")) removedSplitAttrs++

            for (el in elementsByTag(doc, "meta-data")) {
                val name = getAndroidName(el)
                if (name in SPLIT_META_DATA_NAMES || (name != null && name.startsWith("com.pairip."))) {
                    el.parentNode?.removeChild(el)
                    if (name in SPLIT_META_DATA_NAMES) {
                        removedSplitMeta++
                    } else {
                        removedPairIpComponents++
                    }
                }
            }

            for (tag in COMPONENT_TAGS) {
                for (el in elementsByTag(doc, tag)) {
                    val name = getAndroidName(el)
                    if (name != null && name.startsWith("com.pairip.")) {
                        el.parentNode?.removeChild(el)
                        removedPairIpComponents++
                    }
                }
            }

            for (el in elementsByTag(doc, "uses-permission")) {
                if (getAndroidName(el) == "com.android.vending.CHECK_LICENSE") {
                    el.parentNode?.removeChild(el)
                    removedCheckLicensePerm++
                }
            }
        }

        logger.info(
            "RequiredFixesPatch: stripped splitAttrs=$removedSplitAttrs, " +
                "splitMeta=$removedSplitMeta, pairIpComponents=$removedPairIpComponents, " +
                "checkLicensePerm=$removedCheckLicensePerm"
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

private fun getAndroidName(el: Element): String? {
    val prefixed = el.getAttribute("android:name")
    if (prefixed.isNotEmpty()) return prefixed
    val ns = el.getAttributeNS("http://schemas.android.com/apk/res/android", "name")
    return ns.ifEmpty { null }
}

private fun removeAndroidAttr(el: Element, localName: String): Boolean {
    var removed = false
    val prefixed = "android:$localName"
    if (el.hasAttribute(prefixed)) {
        el.removeAttribute(prefixed)
        removed = true
    }
    val ns = "http://schemas.android.com/apk/res/android"
    if (el.hasAttributeNS(ns, localName)) {
        el.removeAttributeNS(ns, localName)
        removed = true
    }
    return removed
}
