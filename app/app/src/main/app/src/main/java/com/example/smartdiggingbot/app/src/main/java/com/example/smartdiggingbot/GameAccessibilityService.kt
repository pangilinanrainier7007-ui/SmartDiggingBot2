package com.example.smartdiggingbot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class GameAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Receives accessibility events.
    }

    override fun onInterrupt() {
        // Called when the service is interrupted.
    }

    fun performTap(
        x: Float,
        y: Float,
        durationMs: Long = 70L
    ) {
        val path = Path().apply {
            moveTo(x, y)
        }

        val stroke = GestureDescription.StrokeDescription(
            path,
            0,
            durationMs
        )

        val gesture = GestureDescription.Builder()
            .addStroke(stroke)
            .build()

        dispatchGesture(gesture, null, null)
    }

    fun releaseAllControls() {
        // Safety hook for future emergency-stop implementation.
    }
}
