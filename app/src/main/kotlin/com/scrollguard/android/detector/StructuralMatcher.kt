package com.scrollguard.android.detector

import com.scrollguard.core.domain.model.NodeStructureEvidence

/**
 * Structural matcher utilities for inspecting [NodeStructureEvidence] trees.
 *
 * PRIVACY GUARANTEE:
 * Inspects strictly container attributes (view ID, class name, child count, depth).
 * Zero text, captions, or content descriptions are ever examined.
 */
object StructuralMatcher {

    /**
     * Checks if any node in the hierarchy has a [NodeStructureEvidence.viewIdResourceName]
     * that contains any of the target [substrings].
     */
    fun hasAnyViewIdSubstring(root: NodeStructureEvidence?, vararg substrings: String): Boolean {
        if (root == null) return false
        val viewId = root.viewIdResourceName
        if (viewId != null) {
            for (sub in substrings) {
                if (viewId.contains(sub, ignoreCase = true)) return true
            }
        }
        for (child in root.children) {
            if (hasAnyViewIdSubstring(child, *substrings)) return true
        }
        return false
    }

    /**
     * Checks if any node in the hierarchy has a [NodeStructureEvidence.className]
     * that matches any of the target [classNames].
     */
    fun hasAnyClassName(root: NodeStructureEvidence?, vararg classNames: String): Boolean {
        if (root == null) return false
        val className = root.className
        if (className != null) {
            for (target in classNames) {
                if (className.equals(target, ignoreCase = true) || className.endsWith(target, ignoreCase = true)) {
                    return true
                }
            }
        }
        for (child in root.children) {
            if (hasAnyClassName(child, *classNames)) return true
        }
        return false
    }

    /**
     * Computes a deterministic structural fingerprint for the active item.
     * Combines container ID, child count, and structural hash of immediate children.
     */
    fun computeStructuralFingerprint(root: NodeStructureEvidence?): String {
        if (root == null) return "empty"
        val sb = StringBuilder()
        sb.append(root.viewIdResourceName ?: "no_id").append(':')
        sb.append(root.className ?: "no_class").append(':')
        sb.append(root.childCount).append(':')
        for (child in root.children.take(5)) {
            sb.append(child.viewIdResourceName ?: "c_id").append(';')
            sb.append(child.childCount).append(';')
        }
        return sb.toString().hashCode().toString(16)
    }
}
