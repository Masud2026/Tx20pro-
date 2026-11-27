package com.example.receiver

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.protocol.RemoteAction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

data class ActionExecutionResult(
    val supported: Boolean,
    val detail: String = ""
)

class Tx20AccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var cursorView: AirMouseCursorView? = null
    private var cursorLayoutParams: WindowManager.LayoutParams? = null

    private var screenWidth = 1280
    private var screenHeight = 720
    private var cursorX = 640f
    private var cursorY = 360f

    private val hideCursorRunnable = Runnable {
        cursorView?.visibility = View.INVISIBLE
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isServiceEnabled.value = true
        updateScreenBounds()
        setupCursorOverlay()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        super.onDestroy()
        mainHandler.removeCallbacks(hideCursorRunnable)
        removeCursorOverlay()
        if (instance === this) {
            instance = null
        }
        _isServiceEnabled.value = false
    }

    private fun updateScreenBounds() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            screenWidth = bounds.width().coerceAtLeast(320)
            screenHeight = bounds.height().coerceAtLeast(240)
        } else {
            @Suppress("DEPRECATION")
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay?.getRealMetrics(metrics)
            screenWidth = metrics.widthPixels.coerceAtLeast(320)
            screenHeight = metrics.heightPixels.coerceAtLeast(240)
        }
        cursorX = screenWidth / 2f
        cursorY = screenHeight / 2f
    }

    private fun setupCursorOverlay() {
        mainHandler.post {
            val wm = windowManager ?: return@post
            if (cursorView != null) return@post

            val view = AirMouseCursorView(this).apply {
                visibility = View.INVISIBLE
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = cursorX.toInt()
                y = cursorY.toInt()
            }

            runCatching {
                wm.addView(view, params)
                cursorView = view
                cursorLayoutParams = params
            }
        }
    }

    private fun removeCursorOverlay() {
        val view = cursorView ?: return
        runCatching { windowManager?.removeView(view) }
        cursorView = null
        cursorLayoutParams = null
    }

    private fun showAndScheduleHideCursor() {
        cursorView?.let { view ->
            if (view.visibility != View.VISIBLE) {
                view.visibility = View.VISIBLE
            }
        }
        mainHandler.removeCallbacks(hideCursorRunnable)
        mainHandler.postDelayed(hideCursorRunnable, 8_000L)
    }

    fun moveCursor(dx: Float, dy: Float) {
        mainHandler.post {
            if (cursorView == null) {
                updateScreenBounds()
                setupCursorOverlay()
            }
            cursorX = (cursorX + dx).coerceIn(4f, (screenWidth - 8).toFloat())
            cursorY = (cursorY + dy).coerceIn(4f, (screenHeight - 8).toFloat())

            cursorLayoutParams?.let { params ->
                params.x = cursorX.toInt()
                params.y = cursorY.toInt()
                cursorView?.let { view ->
                    runCatching { windowManager?.updateViewLayout(view, params) }
                }
            }
            showAndScheduleHideCursor()
        }
    }

    fun clickAtCursor(): ActionExecutionResult {
        mainHandler.post {
            showAndScheduleHideCursor()
            dispatchTap(cursorX, cursorY)
        }
        return ActionExecutionResult(supported = true)
    }

    fun doubleClickAtCursor(): ActionExecutionResult {
        mainHandler.post {
            showAndScheduleHideCursor()
            val x = cursorX
            val y = cursorY
            val path1 = Path().apply { moveTo(x, y) }
            val stroke1 = GestureDescription.StrokeDescription(path1, 0L, 35L)
            val gesture1 = GestureDescription.Builder().addStroke(stroke1).build()
            dispatchGesture(gesture1, object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) {
                    mainHandler.postDelayed({
                        dispatchTap(x, y)
                    }, 55L)
                }
            }, mainHandler)
        }
        return ActionExecutionResult(supported = true)
    }

    fun scrollAtCursor(dx: Float, dy: Float): ActionExecutionResult {
        mainHandler.post {
            showAndScheduleHideCursor()
            val startX = cursorX.coerceIn(40f, (screenWidth - 40).toFloat())
            val startY = cursorY.coerceIn(100f, (screenHeight - 100).toFloat())
            val swipeDy = (-dy).coerceIn(-360f, 360f)
            val swipeDx = (-dx).coerceIn(-280f, 280f)
            val endX = (startX + swipeDx).coerceIn(20f, (screenWidth - 20).toFloat())
            val endY = (startY + swipeDy).coerceIn(20f, (screenHeight - 20).toFloat())

            val path = Path().apply {
                moveTo(startX, startY)
                lineTo(endX, endY)
            }
            val stroke = GestureDescription.StrokeDescription(path, 0L, 220L)
            val gesture = GestureDescription.Builder().addStroke(stroke).build()
            dispatchGesture(gesture, null, mainHandler)
        }
        return ActionExecutionResult(supported = true)
    }

    private fun dispatchTap(x: Float, y: Float) {
        val safeX = x.coerceIn(1f, (screenWidth - 1).toFloat())
        val safeY = y.coerceIn(1f, (screenHeight - 1).toFloat())
        val path = Path().apply { moveTo(safeX, safeY) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 40L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, mainHandler)
    }

    fun performRemoteAction(action: RemoteAction): ActionExecutionResult {
        return when (action) {
            RemoteAction.HOME -> {
                val ok = performGlobalAction(GLOBAL_ACTION_HOME)
                ActionExecutionResult(ok, if (ok) "" else "Home action failed")
            }
            RemoteAction.BACK -> {
                val ok = performGlobalAction(GLOBAL_ACTION_BACK)
                ActionExecutionResult(ok, if (ok) "" else "Back action failed")
            }
            RemoteAction.POWER -> {
                val ok = performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
                ActionExecutionResult(
                    supported = ok,
                    detail = if (ok) {
                        "Opened Android 7 Power Menu (Direct hardware off/sleep requires ADB or Root)"
                    } else {
                        "Power dialog unavailable on this TV ROM"
                    }
                )
            }
            RemoteAction.MENU -> performMenuOrRecentsFallback()
            RemoteAction.UP, RemoteAction.DOWN, RemoteAction.LEFT, RemoteAction.RIGHT -> navigateDirection(action.code)
            RemoteAction.OK -> clickFocusedOrCursor()
            RemoteAction.ENTER -> performEnterOnFocused()
            RemoteAction.BACKSPACE -> backspaceOnFocused()
            RemoteAction.VOL_UP, RemoteAction.VOL_DOWN, RemoteAction.MUTE -> ActionExecutionResult(true)
        }
    }

    private fun performMenuOrRecentsFallback(): ActionExecutionResult {
        val root = rootInActiveWindow
        if (root != null) {
            val menuNode = findMenuNode(root)
            if (menuNode != null && menuNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return ActionExecutionResult(true)
            }
        }
        return ActionExecutionResult(
            supported = false,
            detail = "Android 7 Accessibility has no global MENU key; click the menu icon with Air Mouse or use ADB input keyevent 82."
        )
    }

    private fun findMenuNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
            val txt = node.text?.toString()?.lowercase().orEmpty()
            if (node.isClickable && node.isVisibleToUser &&
                (desc.contains("menu") || desc.contains("more options") || txt == "menu")
            ) {
                return node
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    fun inputText(text: String, append: Boolean): ActionExecutionResult {
        val root = rootInActiveWindow
            ?: return ActionExecutionResult(false, "No active window found")
        val target = findEditableNode(root)
            ?: return ActionExecutionResult(
                false,
                "Click a text input field first. Custom apps/games may require ADB input."
            )

        val currentText = target.text?.toString().orEmpty()
        val newText = if (append && currentText.isNotEmpty() && target.isFocused) {
            currentText + text
        } else {
            text
        }
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, newText)
        }
        val ok = target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        return ActionExecutionResult(
            supported = ok,
            detail = if (ok) "" else "This app blocked Accessibility text input (ADB needed)"
        )
    }

    private fun backspaceOnFocused(): ActionExecutionResult {
        val root = rootInActiveWindow ?: return ActionExecutionResult(false, "No active window")
        val target = findEditableNode(root)
            ?: return ActionExecutionResult(false, "No editable field focused")
        val current = target.text?.toString().orEmpty()
        if (current.isEmpty()) return ActionExecutionResult(true)
        val args = Bundle().apply {
            putCharSequence(
                AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                current.dropLast(1)
            )
        }
        val ok = target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        return ActionExecutionResult(ok, if (ok) "" else "Backspace unsupported in this app")
    }

    private fun performEnterOnFocused(): ActionExecutionResult {
        val root = rootInActiveWindow ?: return ActionExecutionResult(false, "No active window")
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (focused != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (focused.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)) {
                return ActionExecutionResult(true)
            }
        }
        return ActionExecutionResult(
            supported = false,
            detail = "Android 7 Accessibility cannot send hardware ENTER; tap Search/Enter with Air Mouse."
        )
    }

    private fun clickFocusedOrCursor(): ActionExecutionResult {
        val root = rootInActiveWindow
        val focused = root?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: root?.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY)
        if (focused != null && focused.isClickable) {
            if (focused.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return ActionExecutionResult(true)
            }
        }
        clickAtCursor()
        return ActionExecutionResult(true)
    }

    private fun navigateDirection(direction: String): ActionExecutionResult {
        val root = rootInActiveWindow
            ?: return ActionExecutionResult(false, "No active screen to navigate")

        val allNodes = mutableListOf<AccessibilityNodeInfo>()
        collectInteractiveNodes(root, allNodes)
        if (allNodes.isEmpty()) {
            return ActionExecutionResult(
                false,
                "App has no focusable nodes; use Air Mouse touchpad instead."
            )
        }

        val current = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: root.findFocus(AccessibilityNodeInfo.FOCUS_ACCESSIBILITY)

        if (current == null) {
            val first = allNodes.firstOrNull()
            val focused = first?.let {
                it.performAction(AccessibilityNodeInfo.ACTION_FOCUS) ||
                    it.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS)
            } ?: false
            return ActionExecutionResult(
                focused,
                if (focused) "" else "Use Air Mouse for this app (Android 7 D-pad restriction)"
            )
        }

        val currentRect = Rect()
        current.getBoundsInScreen(currentRect)
        val cx = currentRect.centerX()
        val cy = currentRect.centerY()

        var bestNode: AccessibilityNodeInfo? = null
        var bestScore = Double.MAX_VALUE

        for (candidate in allNodes) {
            if (candidate == current) continue
            val r = Rect()
            candidate.getBoundsInScreen(r)
            val tx = r.centerX()
            val ty = r.centerY()
            val dx = tx - cx
            val dy = ty - cy

            val matchesDirection = when (direction) {
                "UP" -> dy < -10
                "DOWN" -> dy > 10
                "LEFT" -> dx < -10
                "RIGHT" -> dx > 10
                else -> false
            }
            if (!matchesDirection) continue

            val primary = when (direction) {
                "UP", "DOWN" -> abs(dy).toDouble()
                else -> abs(dx).toDouble()
            }
            val secondary = when (direction) {
                "UP", "DOWN" -> abs(dx).toDouble() * 1.6
                else -> abs(dy).toDouble() * 1.6
            }
            val score = primary + secondary
            if (score < bestScore) {
                bestScore = score
                bestNode = candidate
            }
        }

        val target = bestNode ?: return ActionExecutionResult(
            false,
            "Reached edge or app requires Air Mouse / ADB for raw D-pad KeyEvent"
        )
        val ok = target.performAction(AccessibilityNodeInfo.ACTION_FOCUS) ||
            target.performAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS)
        return ActionExecutionResult(
            ok,
            if (ok) "" else "Focus move blocked by app; use Air Mouse."
        )
    }

    private fun collectInteractiveNodes(node: AccessibilityNodeInfo?, out: MutableList<AccessibilityNodeInfo>) {
        if (node == null) return
        if (node.isVisibleToUser && (node.isFocusable || node.isClickable)) {
            out.add(node)
        }
        for (i in 0 until node.childCount) {
            collectInteractiveNodes(node.getChild(i), out)
        }
    }

    private fun findEditableNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val inputFocused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (inputFocused != null && inputFocused.isEditable) return inputFocused

        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isEditable && node.isVisibleToUser) return node
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    companion object {
        @Volatile
        var instance: Tx20AccessibilityService? = null
            private set

        private val _isServiceEnabled = MutableStateFlow(false)
        val isServiceEnabled: StateFlow<Boolean> = _isServiceEnabled.asStateFlow()
    }
}
