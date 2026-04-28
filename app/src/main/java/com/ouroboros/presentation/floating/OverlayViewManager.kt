package com.ouroboros.presentation.floating

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.*
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.ouroboros.presentation.theme.*

class OverlayViewManager(
    private val context: Context,
    private val windowManager: WindowManager
) : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private var bubbleView: ComposeView? = null
    private var selectionView: ComposeView? = null
    private var inPlaceView: ComposeView? = null
    
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    private val isScanningState = mutableStateOf(false)
    private val translationResultState = mutableStateOf<String?>(null)
    private val inPlaceBlocksState = mutableStateOf<List<TranslatedBlock>>(emptyList())

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    init {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun showBubble(
        onTranslateClick: () -> Unit,
        onAreaSelectClick: () -> Unit,
        onCloseClick: () -> Unit,
        onLongClick: () -> Unit
    ) {
        if (bubbleView != null) return

        bubbleView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@OverlayViewManager)
            setViewTreeViewModelStoreOwner(this@OverlayViewManager)
            setViewTreeSavedStateRegistryOwner(this@OverlayViewManager)

            setContent {
                MangaTheme {
                    FloatingBubbleUI(
                        isScanning = isScanningState.value,
                        translationResult = translationResultState.value,
                        onTranslateClick = onTranslateClick,
                        onAreaSelectClick = onAreaSelectClick,
                        onCloseClick = onCloseClick,
                        onLongClick = onLongClick,
                        onDrag = { dx, dy -> updateBubblePosition(dx, dy) }
                    )
                }
            }
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or 
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or 
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 100
        }

        windowManager.addView(bubbleView, layoutParams)
    }

    private var lastX = 0
    private var lastY = 0

    private fun updateBubblePosition(dx: Float, dy: Float) {
        bubbleView?.let { view ->
            val params = view.layoutParams as WindowManager.LayoutParams
            
            val newX = params.x + dx.toInt()
            val newY = params.y + dy.toInt()
            
            // Hassasiyeti biraz daha optimize et (4 piksellik saptama)
            if (Math.abs(newX - lastX) > 4 || Math.abs(newY - lastY) > 4) {
                params.x = newX
                params.y = newY
                windowManager.updateViewLayout(view, params)
                lastX = newX
                lastY = newY
            }
        }
    }

    fun showSelectionOverlay(onAreaSelected: (androidx.compose.ui.geometry.Rect) -> Unit) {
        if (selectionView != null) return

        selectionView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@OverlayViewManager)
            setViewTreeViewModelStoreOwner(this@OverlayViewManager)
            setViewTreeSavedStateRegistryOwner(this@OverlayViewManager)

            setContent {
                MangaTheme {
                    SelectionBoxUI(
                        onSelectionComplete = { rect ->
                            hideSelectionOverlay()
                            onAreaSelected(rect)
                        }
                    )
                }
            }
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        windowManager.addView(selectionView, layoutParams)
    }

    fun showInPlaceTranslation(blocks: List<TranslatedBlock>) {
        if (inPlaceView != null) hideInPlaceTranslation()
        
        inPlaceBlocksState.value = blocks
        
        inPlaceView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(this@OverlayViewManager)
            setViewTreeViewModelStoreOwner(this@OverlayViewManager)
            setViewTreeSavedStateRegistryOwner(this@OverlayViewManager)

            setContent {
                MangaTheme {
                    TranslationOverlayUI(
                        blocks = inPlaceBlocksState.value,
                        onClose = { hideInPlaceTranslation() }
                    )
                }
            }
        }

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        windowManager.addView(inPlaceView, layoutParams)
        isScanningState.value = false
    }

    private fun hideInPlaceTranslation() {
        inPlaceView?.let {
            windowManager.removeView(it)
            inPlaceView = null
        }
    }

    fun hideSelectionOverlay() {
        selectionView?.let {
            windowManager.removeView(it)
            selectionView = null
        }
    }

    fun setScanningState(isScanning: Boolean) {
        isScanningState.value = isScanning
        if (isScanning) {
            translationResultState.value = null
            hideInPlaceTranslation()
        }
    }

    fun showTranslationResult(text: String) {
        translationResultState.value = text
        isScanningState.value = false
        
        // WRAP_CONTENT pencerenin yeni içeriğe (büyüyen çeviri kutusu) göre kendini yeniden hesaplamasını sağla
        bubbleView?.let { view ->
            val params = view.layoutParams as WindowManager.LayoutParams
            windowManager.updateViewLayout(view, params)
        }
    }

    fun clearResult() {
        translationResultState.value = null
        hideInPlaceTranslation()
    }

    fun hideOverlay() {
        bubbleView?.let { windowManager.removeView(it); bubbleView = null }
        selectionView?.let { windowManager.removeView(it); selectionView = null }
        inPlaceView?.let { windowManager.removeView(it); inPlaceView = null }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }
}