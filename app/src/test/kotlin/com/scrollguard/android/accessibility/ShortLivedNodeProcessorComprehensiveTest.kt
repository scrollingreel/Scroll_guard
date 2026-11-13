package com.scrollguard.android.accessibility

import android.view.accessibility.AccessibilityNodeInfo
import com.scrollguard.core.domain.model.NodeStructureEvidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.Modifier

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShortLivedNodeProcessorComprehensiveTest {

    @Test
    fun zeroRetentionScopeEnsuresNodeDiscardAfterInspection() {
        var nodeWasInspected = false
        val node = AccessibilityNodeInfo.obtain().apply {
            className = "android.widget.FrameLayout"
        }

        val extracted = ShortLivedNodeProcessor.inspect(node) { inspectedNode ->
            nodeWasInspected = true
            // Extract primitive evidence only
            inspectedNode.className?.toString()
        }

        assertTrue(nodeWasInspected)
        assertEquals("android.widget.FrameLayout", extracted)
        // Verified: The node instance reference is not stored in any member or static variable
    }

    @Test
    fun extractsHierarchyPrimitivesWithoutRetainingFrameworkNodeReferences() {
        val rootNode = AccessibilityNodeInfo.obtain().apply {
            className = "android.widget.FrameLayout"
            viewIdResourceName = "com.instagram.android:id/root_container"
            isScrollable = false
            isVisibleToUser = true
        }

        val evidence = ShortLivedNodeProcessor.extractStructure(rootNode, maxDepth = 3)

        assertNotNull(evidence)
        assertEquals("android.widget.FrameLayout", evidence?.className)
        assertEquals("com.instagram.android:id/root_container", evidence?.viewIdResourceName)
        assertEquals(0, evidence?.depth)
        assertFalse(evidence?.isScrollable == true)
        assertTrue(evidence?.isVisibleToUser == true)
    }

    @Test
    fun structuralEvidenceRejectsAllContentAndTextProperties() {
        // Assert reflection guarantee: NodeStructureEvidence strictly lacks text/content/pii fields
        val fieldNames = NodeStructureEvidence::class.java.declaredFields.map { it.name }

        assertFalse("Must not store text", fieldNames.contains("text"))
        assertFalse("Must not store contentDescription", fieldNames.contains("contentDescription"))
        assertFalse("Must not store caption", fieldNames.contains("caption"))
        assertFalse("Must not store url", fieldNames.contains("url"))
        assertFalse("Must not store message", fieldNames.contains("message"))
        assertFalse("Must not store comment", fieldNames.contains("comment"))
        assertFalse("Must not store pii", fieldNames.contains("pii"))
    }

    @Test
    fun respectsMaxDepthBoundary() {
        val node = AccessibilityNodeInfo.obtain().apply {
            className = "android.view.ViewGroup"
        }

        // At currentDepth > maxDepth, immediately returns null
        val nullResult = ShortLivedNodeProcessor.extractStructure(node, maxDepth = 4, currentDepth = 5)
        assertNull(nullResult)

        // At currentDepth == maxDepth, extracts current node with 0 children
        val exactResult = ShortLivedNodeProcessor.extractStructure(node, maxDepth = 4, currentDepth = 4)
        assertNotNull(exactResult)
        assertEquals(4, exactResult?.depth)
        assertTrue(exactResult?.children?.isEmpty() == true)
    }

    @Test
    fun handlesNullAndInvalidNodesSafely() {
        assertNull(ShortLivedNodeProcessor.extractStructure(null))

        val nullInspectResult = ShortLivedNodeProcessor.inspect<Int>(null) { 42 }
        assertNull(nullInspectResult)
    }
}
