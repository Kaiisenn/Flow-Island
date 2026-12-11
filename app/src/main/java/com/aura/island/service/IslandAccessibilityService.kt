package com.aura.island.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class IslandAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val app = event.packageName?.toString()?.substringAfterLast('.') ?: return
            if (app.isNotBlank()) IslandEventHub.post("App changed", app, 0xFF00E5FF)
        }
    }

    override fun onInterrupt() = Unit
}
