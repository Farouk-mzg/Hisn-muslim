package com.hisndhikr.app.overlay.manager

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.hisndhikr.app.core.preferences.UserSettings
import com.hisndhikr.app.data.models.Dhikr
import com.hisndhikr.app.overlay.lifecycle.OverlayLifecycleOwner
import com.hisndhikr.app.overlay.ui.FloatingDhikrCard
import com.hisndhikr.app.permissions.PermissionHelper

/**
 * Manages the single floating dhikr overlay window on the RIGHT edge of the screen.
 * Each overlay instance holds its own isolated visibility state and auto-dismiss handler
 * so rapid dismiss/re-show cycles never collide.
 */
enum class CardDismissReason { TAP, TIMEOUT }

class DhikrOverlayManager(private val context: Context) {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activeOverlay: ActiveOverlay? = null

    private class ActiveOverlay(
        val view: ComposeView,
        val owner: OverlayLifecycleOwner,
        val visibleState: MutableState<Boolean>,
        val autoDismissRunnable: Runnable,
        val onDismissed: ((CardDismissReason) -> Unit)?
    )

    val isShowing: Boolean
        get() = activeOverlay != null

    @SuppressLint("RtlHardcoded")
    fun show(
        dhikr: Dhikr,
        settings: UserSettings,
        onDismissed: ((CardDismissReason) -> Unit)? = null
    ): Boolean {
        if (activeOverlay != null) {
            return false // Prevent duplicate overlay cards
        }
        if (!PermissionHelper.canDrawOverlays(context)) {
            Log.w(TAG, "Cannot show overlay: SYSTEM_ALERT_WINDOW not granted")
            return false
        }
        if (!powerManager.isInteractive) {
            return false // Screen is off
        }
        if (keyguardManager.isKeyguardLocked) {
            return false // Privacy: never show over the lock screen
        }

        val metrics = readScreenMetrics()
        val density = context.resources.displayMetrics.density
        val marginRightPx = (6f * density).toInt()
        val usableHeight = (metrics.heightPx - metrics.topInsetPx - metrics.bottomInsetPx).coerceAtLeast(300)
        val cardHeightPx = (52f * density).toInt()
        val rawY = metrics.topInsetPx +
            ((usableHeight * settings.verticalPositionPercent) / 100f).toInt() -
            (cardHeightPx / 2)
        val maxY = (metrics.heightPx - metrics.bottomInsetPx - cardHeightPx).coerceAtLeast(metrics.topInsetPx)
        val clampedY = rawY.coerceIn(metrics.topInsetPx + (8f * density).toInt(), maxY)

        // IMPORTANT: Use Gravity.RIGHT explicitly (not Gravity.END),
        // because Arabic RTL locales flip Gravity.END to the LEFT edge.
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.RIGHT
            x = marginRightPx
            y = clampedY
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        val owner = OverlayLifecycleOwner()
        val visibleState = mutableStateOf(false)
        lateinit var instance: ActiveOverlay

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                LaunchedEffect(Unit) {
                    visibleState.value = true
                }
                AnimatedVisibility(
                    visible = visibleState.value,
                    enter = fadeIn(tween(240)) + slideInHorizontally(tween(300)) { fullWidth -> fullWidth },
                    exit = fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { fullWidth -> fullWidth }
                ) {
                    FloatingDhikrCard(
                        dhikr = dhikr,
                        colorTheme = settings.colorTheme,
                        fontSizeSp = settings.cardFontSizeSp,
                        widthPercent = settings.cardWidthPercent,
                        paddingDp = settings.cardPaddingDp,
                        opacityPercent = settings.cardOpacityPercent,
                        dhikrFont = settings.dhikrFont,
                        cardShape = settings.cardShape,
                        onDismiss = { dismissInstance(instance, CardDismissReason.TAP) }
                    )
                }
            }
        }

        val autoDismissRunnable = Runnable {
            dismissInstance(instance, CardDismissReason.TIMEOUT)
        }
        instance = ActiveOverlay(
            view = composeView,
            owner = owner,
            visibleState = visibleState,
            autoDismissRunnable = autoDismissRunnable,
            onDismissed = onDismissed
        )

        return try {
            owner.attach()
            windowManager.addView(composeView, layoutParams)
            activeOverlay = instance
            mainHandler.postDelayed(
                autoDismissRunnable,
                settings.displayDurationSeconds.coerceIn(3, 45) * 1000L
            )
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "Overlay permission revoked during addView", e)
            owner.detach()
            false
        } catch (e: WindowManager.BadTokenException) {
            Log.e(TAG, "Bad token while adding overlay view", e)
            owner.detach()
            false
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Invalid layout params for overlay view", e)
            owner.detach()
            false
        }
    }

    private fun dismissInstance(instance: ActiveOverlay, reason: CardDismissReason) {
        if (activeOverlay !== instance) return
        mainHandler.removeCallbacks(instance.autoDismissRunnable)
        activeOverlay = null
        instance.visibleState.value = false

        mainHandler.postDelayed({
            runCatching { windowManager.removeView(instance.view) }
            instance.owner.detach()
            instance.onDismissed?.invoke(reason)
        }, 230L)
    }

    fun release() {
        val current = activeOverlay ?: return
        mainHandler.removeCallbacks(current.autoDismissRunnable)
        activeOverlay = null
        runCatching { windowManager.removeViewImmediate(current.view) }
        current.owner.detach()
    }

    private data class ScreenMetrics(
        val widthPx: Int,
        val heightPx: Int,
        val topInsetPx: Int,
        val bottomInsetPx: Int
    )

    private fun readScreenMetrics(): ScreenMetrics {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val metrics = windowManager.currentWindowMetrics
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            ScreenMetrics(
                widthPx = metrics.bounds.width(),
                heightPx = metrics.bounds.height(),
                topInsetPx = insets.top,
                bottomInsetPx = insets.bottom
            )
        } else {
            @Suppress("DEPRECATION")
            val dm = DisplayMetrics().also { windowManager.defaultDisplay.getMetrics(it) }
            val statusBarResId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
            val statusBarHeight = if (statusBarResId > 0) context.resources.getDimensionPixelSize(statusBarResId) else 0
            ScreenMetrics(
                widthPx = dm.widthPixels,
                heightPx = dm.heightPixels,
                topInsetPx = statusBarHeight,
                bottomInsetPx = statusBarHeight
            )
        }
    }

    companion object {
        private const val TAG = "DhikrOverlayManager"
    }
}
