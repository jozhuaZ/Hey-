package com.example.floatingreminder.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.TextView
import com.example.floatingreminder.R
import kotlin.math.abs

class BubbleView(
    context: Context,
    private val onDragStart: (Float, Float) -> Unit,
    private val onDrag: (Float, Float) -> Unit,
    private val onDragEnd: (Boolean) -> Unit,
    private val onClick: () -> Unit
) : TextView(context) {
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var dragging = false

    init {
        text = context.getString(R.string.bubble_initial)
        contentDescription = context.getString(R.string.bubble_content_description)
        gravity = Gravity.CENTER
        textSize = 18f
        setTextColor(Color.WHITE)
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.rgb(103, 80, 164))
        }
        elevation = resources.displayMetrics.density * 6
        isClickable = true

        setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    dragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val deltaX = event.rawX - downX
                    val deltaY = event.rawY - downY
                    if (!dragging && (abs(deltaX) > touchSlop || abs(deltaY) > touchSlop)) {
                        dragging = true
                        onDragStart(deltaX, deltaY)
                    }
                    if (dragging) {
                        onDrag(deltaX, deltaY)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        onDrag(event.rawX - downX, event.rawY - downY)
                        onDragEnd(false)
                    } else {
                        performClick()
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        onDragEnd(true)
                    }
                    true
                }

                else -> false
            }
        }
    }

    override fun performClick(): Boolean {
        super.performClick()
        onClick()
        return true
    }
}
