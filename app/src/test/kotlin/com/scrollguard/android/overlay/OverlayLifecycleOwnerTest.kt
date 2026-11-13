package com.scrollguard.android.overlay

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class TestOverlayViewModel : ViewModel() {
    var wasCleared: Boolean = false
    override fun onCleared() {
        super.onCleared()
        wasCleared = true
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OverlayLifecycleOwnerTest {

    private lateinit var context: Context
    private lateinit var owner: OverlayLifecycleOwner

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        owner = OverlayLifecycleOwner()
    }

    @Test
    fun attachTo_setsAllViewTreeOwnersOnTargetView() {
        val testView = View(context)

        owner.attachTo(testView)

        assertSame(owner, testView.findViewTreeLifecycleOwner())
        assertSame(owner, testView.findViewTreeViewModelStoreOwner())
        assertSame(owner, testView.findViewTreeSavedStateRegistryOwner())
    }

    @Test
    fun initialState_isInitialized() {
        assertEquals(Lifecycle.State.INITIALIZED, owner.lifecycle.currentState)
    }

    @Test
    fun start_progressesThroughLifecycleToResumed() {
        val observedEvents = mutableListOf<Lifecycle.Event>()
        owner.lifecycle.addObserver(
            LifecycleEventObserver { _: LifecycleOwner, event: Lifecycle.Event ->
                observedEvents.add(event)
            }
        )

        owner.start()

        assertEquals(Lifecycle.State.RESUMED, owner.lifecycle.currentState)
        assertEquals(
            listOf(Lifecycle.Event.ON_CREATE, Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME),
            observedEvents
        )
    }

    @Test
    fun stop_progressesThroughPauseAndStop() {
        val observedEvents = mutableListOf<Lifecycle.Event>()
        owner.lifecycle.addObserver(
            LifecycleEventObserver { _: LifecycleOwner, event: Lifecycle.Event ->
                observedEvents.add(event)
            }
        )
        owner.start()
        observedEvents.clear()

        owner.stop()

        assertEquals(Lifecycle.State.CREATED, owner.lifecycle.currentState)
        assertEquals(
            listOf(Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP),
            observedEvents
        )
    }

    @Test
    fun resumeAfterStop_transitionsBackToResumed() {
        val observedEvents = mutableListOf<Lifecycle.Event>()
        owner.lifecycle.addObserver(
            LifecycleEventObserver { _: LifecycleOwner, event: Lifecycle.Event ->
                observedEvents.add(event)
            }
        )
        owner.start()
        owner.stop()
        observedEvents.clear()

        owner.start()

        assertEquals(Lifecycle.State.RESUMED, owner.lifecycle.currentState)
        assertEquals(
            listOf(Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME),
            observedEvents
        )
    }

    @Test
    fun destroy_transitionsToDestroyedAndClearsViewModelStore() {
        val observedEvents = mutableListOf<Lifecycle.Event>()
        owner.lifecycle.addObserver(
            LifecycleEventObserver { _: LifecycleOwner, event: Lifecycle.Event ->
                observedEvents.add(event)
            }
        )
        owner.start()

        val provider = ViewModelProvider(owner, ViewModelProvider.NewInstanceFactory())
        val testViewModel = provider[TestOverlayViewModel::class.java]
        assertNotNull(testViewModel)

        observedEvents.clear()
        owner.destroy()

        assertEquals(Lifecycle.State.DESTROYED, owner.lifecycle.currentState)
        assertEquals(
            listOf(Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY),
            observedEvents
        )
        assertTrue("ViewModel should be cleared when owner is destroyed", testViewModel.wasCleared)
    }

    @Test
    fun destroyFromInitialized_transitionsDirectlyToDestroyed() {
        val observedEvents = mutableListOf<Lifecycle.Event>()
        owner.lifecycle.addObserver(
            LifecycleEventObserver { _: LifecycleOwner, event: Lifecycle.Event ->
                observedEvents.add(event)
            }
        )

        owner.destroy()

        assertEquals(Lifecycle.State.DESTROYED, owner.lifecycle.currentState)
        assertEquals(
            listOf(Lifecycle.Event.ON_CREATE, Lifecycle.Event.ON_DESTROY),
            observedEvents
        )
    }

    @Test
    fun savedStateRegistry_isFunctionalAfterStart() {
        owner.start()

        val savedRegistry = owner.savedStateRegistry
        assertNotNull(savedRegistry)

        val bundle = Bundle().apply { putString("key", "testValue") }
        savedRegistry.registerSavedStateProvider("test_provider") { bundle }

        val consumed = savedRegistry.consumeRestoredStateForKey("test_provider")
        // No saved state was initially passed, so null is returned, but registration succeeded without exception
        assertEquals(null, consumed)
    }
}
