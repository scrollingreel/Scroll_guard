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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ShortLivedNodeProcessorTest {

    @Test
    fun inspectExecutesBlockOnNonNullNode() {
        val node = AccessibilityNodeInfo.obtain().apply {
            className = "android.widget.FrameLayout"
        }

        var executed = false
        val result = ShortLivedNodeProcessor.inspect(node) { inspected ->
            assertEquals("android.widget.FrameLayout", inspected.className.toString())
            executed = true
            "success"
        }

        assertTrue(executed)
        assertEquals("success", result)
    }

    @Test
    fun inspectSafelyReturnsNullForNullNode() {
        var executed = false
        val result = ShortLivedNodeProcessor.inspect<String>(null) {
            executed = true
            "should-not-run"
        }

        assertFalse(executed)
        assertNull(result)
    }

    @Test
    fun inspectSafelyHandlesBlockException() {
        val node = AccessibilityNodeInfo.obtain()
        val result = ShortLivedNodeProcessor.inspect<String>(node) {
            throw RuntimeException("Simulated error in inspection block")
        }

        assertNull(result)
    }

    @Test
    fun extractStructureCapturesPurelyStructuralMetadata() {
        val node = AccessibilityNodeInfo.obtain().apply {
            className = "androidx.recyclerview.widget.RecyclerView"
            viewIdResourceName = "com.instagram.android:id/reels_viewer_recycler_view"
            isScrollable = true
        }

        val evidence = ShortLivedNodeProcessor.extractStructure(node)

        assertNotNull(evidence)
        evidence?.let {
            assertEquals("androidx.recyclerview.widget.RecyclerView", it.className)
            assertEquals("com.instagram.android:id/reels_viewer_recycler_view", it.viewIdResourceName)
            assertEquals(0, it.childCount)
            assertTrue(it.isScrollable)
            assertEquals(0, it.depth)
            assertTrue(it.children.isEmpty())
        }
    }

    @Test
    fun extractStructureReturnsNullForNullNode() {
        val evidence = ShortLivedNodeProcessor.extractStructure(null)
        assertNull(evidence)
    }

    @Test
    fun extractStructureEnforcesMaxDepth() {
        val node = AccessibilityNodeInfo.obtain().apply {
            className = "android.widget.FrameLayout"
        }

        // When currentDepth exceeds maxDepth, should return null immediately
        val evidence = ShortLivedNodeProcessor.extractStructure(node, maxDepth = 2, currentDepth = 3)
        assertNull(evidence)
    }

    @Test
    fun nodeStructureEvidenceDoesNotExposeContentOrText() {
        // Verify via reflection / data class contract that NodeStructureEvidence
        // has no field or method named "text", "contentDescription", "url", or "caption"
        val fields = NodeStructureEvidence::class.java.declaredFields.map { it.name }
        assertFalse(fields.contains("text"))
        assertFalse(fields.contains("contentDescription"))
        assertFalse(fields.contains("caption"))
        assertFalse(fields.contains("url"))
    }
}
