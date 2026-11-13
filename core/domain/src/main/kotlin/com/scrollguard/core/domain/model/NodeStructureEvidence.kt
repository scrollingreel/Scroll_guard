package com.scrollguard.core.domain.model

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
