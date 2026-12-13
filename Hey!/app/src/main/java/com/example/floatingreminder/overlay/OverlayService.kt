package com.example.floatingreminder.overlay

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.Toast
import com.example.floatingreminder.MainActivity
import com.example.floatingreminder.R
import kotlin.math.roundToInt
import kotlin.math.hypot

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var bubbleView: BubbleView? = null
    private var bubbleLayoutParams: WindowManager.LayoutParams? = null
    private var expandedCardView: View? = null
    private var deleteTargetView: DeleteTargetView? = null
    private var snapAnimator: ValueAnimator? = null
    private var dragStartX = 0
    private var dragStartY = 0
    private var screenWidth = 0
    private var screenHeight = 0
    private var bubbleSize = 0
    private var deleteTargetLeft = 0
    private var deleteTargetTop = 0
    private var deleteTargetSize = 0
    private var isOverDeleteTarget = false

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopBubble()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        if (intent?.action != ACTION_SHOW_BUBBLE) {
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        startInForeground()
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, R.string.overlay_permission_required, Toast.LENGTH_LONG).show()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelfResult(startId)
            return START_NOT_STICKY
        }

        showBubble()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopBubble()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startInForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            getString(R.string.overlay_notification_channel),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.overlay_notification_channel_description)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, OverlayService::class.java).setAction(ACTION_STOP)
        val stopPendingIntent = PendingIntent.getService(
            this,
            STOP_REQUEST_CODE,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openIntent = Intent(this, MainActivity::class.java)
        val openPendingIntent = PendingIntent.getActivity(
            this,
            OPEN_REQUEST_CODE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopAction = Notification.Action.Builder(
            Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
            getString(R.string.stop_bubble),
            stopPendingIntent
        ).build()

        return Notification.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.overlay_notification_text))
            .setContentIntent(openPendingIntent)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(stopAction)
            .build()
    }

    @Suppress("DEPRECATION")
    private fun showBubble() {
        if (bubbleView != null) return

        val metrics = DisplayMetrics()
        windowManager.defaultDisplay.getRealMetrics(metrics)
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        bubbleSize = (BUBBLE_SIZE_DP * metrics.density).roundToInt()

        val initialPosition = BubblePosition.snapToEdge(
            x = 0,
            y = screenHeight / 3,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            bubbleSize = bubbleSize
        )
        val params = WindowManager.LayoutParams(
            bubbleSize,
            bubbleSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialPosition.x
            y = initialPosition.y
        }
        val view = BubbleView(
            context = this,
            onDragStart = { deltaX, deltaY ->
                snapAnimator?.cancel()
                snapAnimator = null
                hideReminderCard()
                dragStartX = params.x - deltaX.roundToInt()
                dragStartY = params.y - deltaY.roundToInt()
                showDeleteTarget()
            },
            onDrag = { deltaX, deltaY ->
                val position = BubblePosition.clamp(
                    x = dragStartX + deltaX.roundToInt(),
                    y = dragStartY + deltaY.roundToInt(),
                    screenWidth = screenWidth,
                    screenHeight = screenHeight,
                    bubbleSize = bubbleSize
                )
                applyGravity(params, position.x, position.y)
                bubbleView?.let { windowManager.updateViewLayout(it, params) }
            },
            onDragEnd = { cancelled ->
                val shouldDelete = !cancelled && isOverDeleteTarget
                hideDeleteTarget()
                if (shouldDelete) {
                    deleteBubble()
                } else {
                    animateSnapToEdge(params)
                }
            },
            onClick = ::toggleReminderCard
        )
        bubbleView = view
        bubbleLayoutParams = params

        try {
            windowManager.addView(view, params)
        } catch (exception: SecurityException) {
            handleOverlayFailure(exception)
        } catch (exception: WindowManager.BadTokenException) {
            handleOverlayFailure(exception)
        }
    }

    private fun handleOverlayFailure(exception: RuntimeException) {
        Log.e(TAG, "Unable to display the floating bubble", exception)
        Toast.makeText(this, R.string.overlay_unavailable, Toast.LENGTH_LONG).show()
        bubbleView = null
        bubbleLayoutParams = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun toggleReminderCard() {
        if (expandedCardView == null) {
            showReminderCard()
        } else {
            hideReminderCard()
        }
    }

    private fun showReminderCard() {
        val bubbleParams = bubbleLayoutParams ?: return
        val margin = dpToPx(CARD_MARGIN_DP)
        val placeOnRight = bubbleParams.x + bubbleSize / 2 < screenWidth / 2
        val availableWidth = if (placeOnRight) {
            screenWidth - bubbleParams.x - bubbleSize - margin * 2
        } else {
            bubbleParams.x - margin * 2
        }
        val cardWidth = minOf(dpToPx(CARD_WIDTH_DP), availableWidth.coerceAtLeast(1))
        val cardHeight = dpToPx(CARD_ESTIMATED_HEIGHT_DP)
        val position = BubblePosition.expandedCard(
            bubbleX = bubbleParams.x,
            bubbleY = bubbleParams.y,
            bubbleSize = bubbleSize,
            cardWidth = cardWidth,
            cardHeight = cardHeight,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            margin = margin,
            placeOnRight = placeOnRight
        )
        val card = createExpandedReminderCardView(this, ::handleReminderCardOutsideTouch)
        val params = WindowManager.LayoutParams(
            cardWidth,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = position.x
            y = position.y
        }

        expandedCardView = card
        try {
            windowManager.addView(card, params)
        } catch (exception: SecurityException) {
            handleReminderCardFailure(exception)
        } catch (exception: WindowManager.BadTokenException) {
            handleReminderCardFailure(exception)
        }
    }

    private fun handleReminderCardOutsideTouch(rawX: Float, rawY: Float) {
        val bubbleParams = bubbleLayoutParams
        if (
            bubbleParams != null &&
            rawX >= bubbleParams.x &&
            rawX < bubbleParams.x + bubbleSize &&
            rawY >= bubbleParams.y &&
            rawY < bubbleParams.y + bubbleSize
        ) {
            return
        }
        hideReminderCard()
    }

    private fun hideReminderCard() {
        expandedCardView?.let { card ->
            expandedCardView = null
            if (card.isAttachedToWindow) {
                windowManager.removeView(card)
            }
        }
    }

    private fun handleReminderCardFailure(exception: RuntimeException) {
        Log.e(TAG, "Unable to display the expanded reminder card", exception)
        Toast.makeText(this, R.string.expanded_card_unavailable, Toast.LENGTH_LONG).show()
        expandedCardView = null
    }

    private fun showDeleteTarget() {
        if (deleteTargetView != null) return

        deleteTargetSize = dpToPx(DELETE_TARGET_SIZE_DP)
        val bottomMargin = dpToPx(DELETE_TARGET_BOTTOM_MARGIN_DP)
        deleteTargetLeft = ((screenWidth - deleteTargetSize) / 2).coerceAtLeast(0)
        deleteTargetTop =
            (screenHeight - bottomMargin - deleteTargetSize).coerceAtLeast(0)
        isOverDeleteTarget = false

        val target = DeleteTargetView(this).apply {
            alpha = 0f
            scaleX = TARGET_INITIAL_SCALE
            scaleY = TARGET_INITIAL_SCALE
        }
        val params = WindowManager.LayoutParams(
            deleteTargetSize,
            deleteTargetSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = deleteTargetLeft
            y = deleteTargetTop
        }

        try {
            windowManager.addView(target, params)
            deleteTargetView = target
            target.animate()
                .alpha(1f)
                .scaleX(DeleteTargetView.IDLE_SCALE)
                .scaleY(DeleteTargetView.IDLE_SCALE)
                .setDuration(TARGET_APPEAR_ANIMATION_MS)
                .start()
        } catch (exception: SecurityException) {
            handleDeleteTargetFailure(exception)
        } catch (exception: WindowManager.BadTokenException) {
            handleDeleteTargetFailure(exception)
        }
    }

    private fun applyGravity(params: WindowManager.LayoutParams, rawX: Int, rawY: Int) {
        val target = deleteTargetView
        if (target == null) {
            params.x = rawX
            params.y = rawY
            return
        }

        val half = bubbleSize / 2f
        val targetCx = deleteTargetLeft + deleteTargetSize / 2f
        val targetCy = deleteTargetTop + deleteTargetSize / 2f
        val dx = targetCx - (rawX + half)
        val dy = targetCy - (rawY + half)
        val distance = hypot(dx, dy)

        val captureRadius = dpToPx(if (isOverDeleteTarget) RELEASE_RADIUS_DP else CAPTURE_RADIUS_DP)
        val magnetRadius = dpToPx(MAGNET_RADIUS_DP)
        val captured = distance <= captureRadius

        if (captured) {
            params.x = (targetCx - half).roundToInt()
            params.y = (targetCy - half).roundToInt()
        } else if (distance < magnetRadius) {
            val t = 1f - (distance - captureRadius) / (magnetRadius - captureRadius)
            val pull = t * t * MAX_PULL
            params.x = (rawX + dx * pull).roundToInt()
            params.y = (rawY + dy * pull).roundToInt()
        } else {
            params.x = rawX
            params.y = rawY
        }

        if (isOverDeleteTarget != captured) {
            isOverDeleteTarget = captured
            target.setHighlighted(captured)
        }
    }

    private fun hideDeleteTarget() {
        deleteTargetView?.let { target ->
            target.animate().cancel()
            if (target.isAttachedToWindow) {
                windowManager.removeView(target)
            }
        }
        deleteTargetView = null
        isOverDeleteTarget = false
    }

    private fun animateSnapToEdge(params: WindowManager.LayoutParams) {
        val view = bubbleView ?: return
        val destination = BubblePosition.snapToEdge(
            x = params.x,
            y = params.y,
            screenWidth = screenWidth,
            screenHeight = screenHeight,
            bubbleSize = bubbleSize
        )
        snapAnimator?.cancel()

        val startX = params.x
        val startY = params.y
        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = SNAP_ANIMATION_MS
            interpolator = DecelerateInterpolator(SNAP_DECELERATION)
            addUpdateListener { animation ->
                if (bubbleView !== view || !view.isAttachedToWindow) return@addUpdateListener
                val progress = animation.animatedValue as Float
                params.x = (startX + (destination.x - startX) * progress).roundToInt()
                params.y = (startY + (destination.y - startY) * progress).roundToInt()
                windowManager.updateViewLayout(view, params)
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (snapAnimator === this@apply) {
                        snapAnimator = null
                    }
                }
            })
        }
        snapAnimator = animator
        animator.start()
    }

    private fun deleteBubble() {
        val view = bubbleView ?: return
        view.animate()
            .alpha(0f)
            .scaleX(DELETE_ANIMATION_SCALE)
            .scaleY(DELETE_ANIMATION_SCALE)
            .setDuration(DELETE_ANIMATION_MS)
            .withEndAction {
                if (bubbleView === view) {
                    stopBubble()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
            .start()
    }

    private fun handleDeleteTargetFailure(exception: RuntimeException) {
        Log.e(TAG, "Unable to display the delete target", exception)
        Toast.makeText(this, R.string.delete_target_unavailable, Toast.LENGTH_LONG).show()
    }

    private fun dpToPx(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    private fun stopBubble() {
        snapAnimator?.cancel()
        snapAnimator = null
        hideReminderCard()
        hideDeleteTarget()
        bubbleView?.let { view ->
            view.animate().cancel()
            if (view.isAttachedToWindow) {
                windowManager.removeView(view)
            }
        }
        bubbleView = null
        bubbleLayoutParams = null
    }

    companion object {
        const val ACTION_SHOW_BUBBLE = "com.example.floatingreminder.action.SHOW_BUBBLE"
        private const val ACTION_STOP = "com.example.floatingreminder.action.STOP_BUBBLE"
        private const val NOTIFICATION_CHANNEL_ID = "floating_bubble"
        private const val NOTIFICATION_ID = 1001
        private const val OPEN_REQUEST_CODE = 1002
        private const val STOP_REQUEST_CODE = 1003
        private const val BUBBLE_SIZE_DP = 56
        private const val CARD_WIDTH_DP = 280
        private const val CARD_ESTIMATED_HEIGHT_DP = 140
        private const val CARD_MARGIN_DP = 12
        private const val DELETE_TARGET_SIZE_DP = 72
        private const val DELETE_TARGET_BOTTOM_MARGIN_DP = 32
        private const val CAPTURE_RADIUS_DP = 40
        private const val RELEASE_RADIUS_DP = 56
        private const val MAGNET_RADIUS_DP = 120
        private const val MAX_PULL = 0.6f
        private const val TARGET_INITIAL_SCALE = 0.82f
        private const val TARGET_APPEAR_ANIMATION_MS = 140L
        private const val SNAP_ANIMATION_MS = 240L
        private const val SNAP_DECELERATION = 1.8f
        private const val DELETE_ANIMATION_MS = 140L
        private const val DELETE_ANIMATION_SCALE = 0.65f
        private const val TAG = "OverlayService"
    }
}
