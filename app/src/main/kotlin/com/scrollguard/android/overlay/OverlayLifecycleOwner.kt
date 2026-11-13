package com.scrollguard.android.overlay

import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/**
 * Custom [LifecycleOwner], [ViewModelStoreOwner], and [SavedStateRegistryOwner] enabling
 * Jetpack Compose hosting directly inside a WindowManager overlay hierarchy without requiring an Activity.
 *
 * In Android, standard Service contexts do not implement ViewTree lifecycle contracts.
 * Attaching this owner to the root ComposeView via [attachTo] ensures:
 * 1. Compositions can safely remember states and launch coroutines scoped to composition lifecycles.
 * 2. ViewModels resolved within composition are scoped to this owner and properly cleared upon dismissal.
 * 3. SavedStateRegistry is available for state restoration.
 */
class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry: LifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController: SavedStateRegistryController = SavedStateRegistryController.create(this)
    private val store: ViewModelStore = ViewModelStore()

    private var isRestored: Boolean = false

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    /**
     * Attaches this owner as the LifecycleOwner, ViewModelStoreOwner, and SavedStateRegistryOwner
     * to the given root [view].
     */
    fun attachTo(view: View) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
    }

    /**
     * Moves the lifecycle to the [Lifecycle.State.RESUMED] state.
     * Restores saved state registry on first startup if not already restored.
     */
    fun start() {
        if (!isRestored) {
            savedStateRegistryController.performRestore(null)
            isRestored = true
        }

        when (lifecycleRegistry.currentState) {
            Lifecycle.State.INITIALIZED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            }
            Lifecycle.State.CREATED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            }
            Lifecycle.State.STARTED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            }
            Lifecycle.State.RESUMED, Lifecycle.State.DESTROYED -> {
                // Already resumed or cannot transition from destroyed
            }
        }
    }

    /**
     * Moves the lifecycle to the [Lifecycle.State.CREATED] state (paused/stopped).
     */
    fun stop() {
        when (lifecycleRegistry.currentState) {
            Lifecycle.State.RESUMED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            }
            Lifecycle.State.STARTED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            }
            else -> {
                // Already stopped, initialized, or destroyed
            }
        }
    }

    /**
     * Transitions lifecycle to [Lifecycle.State.DESTROYED] and clears all retained ViewModels.
     */
    fun destroy() {
        when (lifecycleRegistry.currentState) {
            Lifecycle.State.RESUMED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
            Lifecycle.State.STARTED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
            Lifecycle.State.CREATED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
            Lifecycle.State.INITIALIZED -> {
                if (!isRestored) {
                    savedStateRegistryController.performRestore(null)
                    isRestored = true
                }
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
            }
            Lifecycle.State.DESTROYED -> {
                // Already destroyed
            }
        }
        store.clear()
    }
}
