package app.spectre.patches.shared

import app.morphe.patcher.patch.bytecodePatch

/**
 * Shared extension bundle loader so multiple bytecode patches referencing
 * app.spectre.extension merge extension.mpe exactly once.
 */
internal val sharedExtensionPatch = bytecodePatch {
    extendWith("extensions/extension.mpe")
}
