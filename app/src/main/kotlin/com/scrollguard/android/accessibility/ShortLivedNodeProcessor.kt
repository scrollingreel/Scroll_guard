package com.scrollguard.android.accessibility

import android.view.accessibility.AccessibilityNodeInfo

/**
 * Normalized immutable structural snapshot of a container node hierarchy.
 *
 * PRIVACY GUARANTEE:
 * Contains strictly structural container identifiers (view ID, class name, child count).
 * Absolutely ZERO text, content descriptions, captions, user comments, messages,
 * or URLs are ever extracted or stored in this class.
 */
data class NodeStructureEvidence(
    val className: String?,
    val viewIdResourceName: String?,
    val childCount: Int,
    val isScrollable: Boolean = false,
    val isVisibleToUser: Boolean = true,
    val depth: Int = 0,
    val children: List<NodeStructureEvidence> = emptyList()
)

/**
 * Processor enforcing a zero-retention strategy for [AccessibilityNodeInfo] instances.
 *
 * LIFECYCLE & MEMORY SAFETY:
 * - On API 33+ (Android 13+), [AccessibilityNodeInfo.recycle] is deprecated and a no-op;
 *   the Android framework manages node recycling internally.
 * - On API 26-32, [AccessibilityNodeInfo.recycle] was historically used for object pooling,
 *   but modern Android architecture relies on immediate dereferencing and garbage collection.
 * - Under this zero-retention architecture, [AccessibilityNodeInfo] instances are NEVER:
 *   1. Retained across event dispatches.
 *   2. Stored in fields, static collections, or caches.
 *   3. Dispatched into background coroutines or long-lived asynchronous scopes.
 *
 * All operations extract immutable primitive data structures immediately within the call stack
 * and discard framework node references prior to return.
 */
object ShortLivedNodeProcessor {

    private const val DEFAULT_MAX_DEPTH = 5
    private const val MAX_CHILDREN_PER_NODE = 20

    /**
     * Executes [block] with the provided [root] node safely within an ephemeral scope.
     * Guarantees that the node reference is not retained beyond this method call.
     */
    inline fun <R> inspect(root: AccessibilityNodeInfo?, block: (AccessibilityNodeInfo) -> R): R? {
        if (root == null) return null
        return try {
            block(root)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Extracts an immutable [NodeStructureEvidence] tree from [root] up to [maxDepth].
     * Never accesses or copies node text, content description, or PII.
     */
    fun extractStructure(
        root: AccessibilityNodeInfo?,
        maxDepth: Int = DEFAULT_MAX_DEPTH,
        currentDepth: Int = 0
    ): NodeStructureEvidence? {
        if (root == null || currentDepth > maxDepth) {
            return null
        }

        val className = root.className?.toString()
        val viewId = try {
            root.viewIdResourceName
        } catch (_: Exception) {
            null
        }

        val rawChildCount = root.childCount
        val children = mutableListOf<NodeStructureEvidence>()

        if (currentDepth < maxDepth && rawChildCount > 0) {
            val limit = minOf(rawChildCount, MAX_CHILDREN_PER_NODE)
            for (i in 0 until limit) {
                try {
                    val child = root.getChild(i)
                    if (child != null) {
                        val childEvidence = extractStructure(child, maxDepth, currentDepth + 1)
                        if (childEvidence != null) {
                            children.add(childEvidence)
                        }
                    }
                } catch (_: Exception) {
                    // Ignore inaccessible or invalidated child nodes
                }
            }
        }

        return NodeStructureEvidence(
            className = className,
            viewIdResourceName = viewId,
            childCount = rawChildCount,
            isScrollable = root.isScrollable,
            isVisibleToUser = root.isVisibleToUser,
            depth = currentDepth,
            children = children
        )
    }
}
