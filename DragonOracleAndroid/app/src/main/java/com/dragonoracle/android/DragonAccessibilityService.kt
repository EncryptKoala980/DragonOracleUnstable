package com.dragonoracle.android

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class DragonAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onServiceConnected() { instance=this }
    fun tap(x:Float,y:Float):Boolean {
        val path=Path().apply{moveTo(x,y)}
        val gesture=GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,55)).build()
        return dispatchGesture(gesture,null,null)
    }
    companion object { @Volatile var instance:DragonAccessibilityService?=null }
}
