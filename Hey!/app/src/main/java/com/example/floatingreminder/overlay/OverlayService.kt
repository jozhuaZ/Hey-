package com.example.floatingreminder.overlay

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
import android.view.WindowManager
import android.widget.Toast
import com.example.floatingreminder.MainActivity
import com.example.floatingreminder.R
import kotlin.math.roundToInt

class OverlayService : Service() {
    private lateinit var windowManager: WindowManager
    private var bubbleView: BubbleView? = null
    private var dragStartX = 0
    private var dragStartY = 0
    private var screenWidth = 0
    private var screenHeight = 0
    private var bubbleSize = 0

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
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialPosition.x
            y = initialPosition.y
        }
        val view = BubbleView(
            context = this,
            onDragStart = {
                dragStartX = params.x
                dragStartY = params.y
            },
            onDrag = { deltaX, deltaY ->
                val position = BubblePosition.clamp(
                    x = dragStartX + deltaX.roundToInt(),
                    y = dragStartY + deltaY.roundToInt(),
                    screenWidth = screenWidth,
                    screenHeight = screenHeight,
                    bubbleSize = bubbleSize
                )
                params.x = position.x
                params.y = position.y
                bubbleView?.let { windowManager.updateViewLayout(it, params) }
            },
            onDragEnd = {
                val position = BubblePosition.snapToEdge(
                    x = params.x,
                    y = params.y,
                    screenWidth = screenWidth,
                    screenHeight = screenHeight,
                    bubbleSize = bubbleSize
                )
                params.x = position.x
                params.y = position.y
                bubbleView?.let { windowManager.updateViewLayout(it, params) }
            }
        )
        bubbleView = view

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
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopBubble() {
        bubbleView?.let { view ->
            if (view.isAttachedToWindow) {
                windowManager.removeView(view)
            }
        }
        bubbleView = null
    }

    companion object {
        const val ACTION_SHOW_BUBBLE = "com.example.floatingreminder.action.SHOW_BUBBLE"
        private const val ACTION_STOP = "com.example.floatingreminder.action.STOP_BUBBLE"
        private const val NOTIFICATION_CHANNEL_ID = "floating_bubble"
        private const val NOTIFICATION_ID = 1001
        private const val OPEN_REQUEST_CODE = 1002
        private const val STOP_REQUEST_CODE = 1003
        private const val BUBBLE_SIZE_DP = 56
        private const val TAG = "OverlayService"
    }
}
