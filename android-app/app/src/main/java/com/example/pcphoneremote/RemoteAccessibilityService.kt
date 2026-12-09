package com.example.pcphoneremote

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityEvent
import org.json.JSONObject

class RemoteAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    companion object {
        @Volatile private var instance: RemoteAccessibilityService? = null
        private var downX = 0f
        private var downY = 0f
        private var gestureInProgress = false

        fun handleRemoteMessage(msg: JSONObject) {
            val service = instance ?: return
            when (msg.optString("type")) {
                "touch" -> service.handleTouch(msg)
                "key" -> service.handleKey(msg.optString("key"))
                "text" -> service.handleText(msg.optString("text"))
            }
        }
    }

    override fun onServiceConnected() { instance = this }
    override fun onDestroy() { if (instance === this) instance = null; super.onDestroy() }

    private fun handleTouch(msg: JSONObject) {
        val metrics = resources.displayMetrics
        val x = msg.optDouble("x", 0.0).toFloat().coerceIn(0f, 1f) * metrics.widthPixels
        val y = msg.optDouble("y", 0.0).toFloat().coerceIn(0f, 1f) * metrics.heightPixels
        when (msg.optString("action")) {
            "down" -> { downX = x; downY = y; gestureInProgress = true }
            "move" -> if (gestureInProgress) dispatchPath(downX, downY, x, y, 80)
            "up" -> if (gestureInProgress) { dispatchPath(downX, downY, x, y, 100); gestureInProgress = false }
        }
    }

    private fun dispatchPath(x1: Float, y1: Float, x2: Float, y2: Float, duration: Long) {
        val path = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path, 0, duration)).build()
        dispatchGesture(gesture, null, null)
    }

    private fun handleKey(key: String) {
        when (key) {
            "BACK" -> performGlobalAction(GLOBAL_ACTION_BACK)
            "HOME" -> performGlobalAction(GLOBAL_ACTION_HOME)
            "RECENTS" -> performGlobalAction(GLOBAL_ACTION_RECENTS)
            "BACKSPACE" -> {
                val node = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                if (node != null) {
                    val current = node.text?.toString().orEmpty()
                    val updated = current.dropLast(1)
                    val args = android.os.Bundle().apply {
                        putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, updated)
                    }
                    node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                }
            }
        }
    }

    private fun handleText(text: String) {
        val node = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) ?: return
        val current = node.text?.toString().orEmpty()
        val args = android.os.Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, current + text)
        }
        node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }
}
