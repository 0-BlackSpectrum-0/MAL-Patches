package app.spectre.patches.shared

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.Match
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.patch.PatchException
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

/**
 * Matches a fingerprint strictly against the current [BytecodePatchContext], throwing [PatchException]
 * if 0 or >1 methods match so upstream changes fail loudly during patching.
 */
internal fun BytecodePatchContext.matchSingleStrict(
    fingerprint: Fingerprint,
    label: String,
): Match {
    val matches = fingerprint.matchAllOrNull().orEmpty()
    if (matches.isEmpty()) {
        throw PatchException("Fingerprint '$label' failed to match any method.")
    }
    if (matches.size != 1) {
        throw PatchException("Fingerprint '$label' matched ${matches.size} methods; expected 1.")
    }
    return matches.single()
}

internal fun isMethodCall(insn: Instruction, definingClass: String, name: String): Boolean {
    val ref = (insn as? ReferenceInstruction)?.reference as? MethodReference ?: return false
    return ref.definingClass == definingClass && ref.name == name
}
