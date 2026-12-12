package com.rajiya.ai.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class RajiyaAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Used for global navigation actions & in-app message automation
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        super.onDestroy()
    }

    fun performHome(): Boolean = performGlobalAction(GLOBAL_ACTION_HOME)

    fun performBack(): Boolean = performGlobalAction(GLOBAL_ACTION_BACK)

    fun performRecents(): Boolean = performGlobalAction(GLOBAL_ACTION_RECENTS)

    fun performLockScreen(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        } else {
            false
        }
    }

    fun getActivePackageName(): String? = rootInActiveWindow?.packageName?.toString()

    fun performSwipeUp(): Boolean {
        val dm = resources.displayMetrics
        val x = dm.widthPixels * 0.5f
        val startY = dm.heightPixels * 0.76f
        val endY = dm.heightPixels * 0.24f
        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 260L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun performSwipeDown(): Boolean {
        val dm = resources.displayMetrics
        val x = dm.widthPixels * 0.5f
        val startY = dm.heightPixels * 0.26f
        val endY = dm.heightPixels * 0.78f
        val path = Path().apply {
            moveTo(x, startY)
            lineTo(x, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 260L))
            .build()
        return dispatchGesture(gesture, null, null)
    }

    fun automateAppMessage(
        recipientQueries: List<String>,
        messageText: String,
        autoSend: Boolean = true
    ) {
        val queries = recipientQueries.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (queries.isEmpty() || messageText.isBlank()) return

        mainHandler.postDelayed({
            val root = rootInActiveWindow ?: return@postDelayed
            // 1. Check if contact is already visible on the main chat list
            val directMatch = findContactNode(root, queries, excludeEditable = true)
            if (directMatch != null && clickNodeOrParent(directMatch)) {
                scheduleTypeAndSend(messageText, autoSend, delayMs = 950L)
                return@postDelayed
            }

            // 2. Otherwise tap search icon or search bar
            val searchNode = findSearchNode(root)
            if (searchNode != null) {
                if (searchNode.isEditable) {
                    setNodeText(searchNode, queries.first())
                    schedulePickContactAndSend(queries, messageText, autoSend, delayMs = 1100L)
                } else {
                    clickNodeOrParent(searchNode)
                    mainHandler.postDelayed({
                        val r2 = rootInActiveWindow ?: return@postDelayed
                        val editSearch = findFirstEditableNode(r2)
                        if (editSearch != null) {
                            setNodeText(editSearch, queries.first())
                            schedulePickContactAndSend(queries, messageText, autoSend, delayMs = 1100L)
                        }
                    }, 750L)
                }
            }
        }, 1250L)
    }

    fun automateYouTubeSearchAndPlay(query: String) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return

        mainHandler.postDelayed({
            val root = rootInActiveWindow ?: return@postDelayed
            // 1. Tap search icon or already-open search box
            val searchNode = findSearchNode(root)
            if (searchNode != null) {
                if (searchNode.isEditable) {
                    submitYouTubeQuery(searchNode, cleanQuery)
                } else {
                    clickNodeOrParent(searchNode)
                    mainHandler.postDelayed({
                        val r2 = rootInActiveWindow ?: return@postDelayed
                        val editBox = findFirstEditableNode(r2)
                        if (editBox != null) {
                            submitYouTubeQuery(editBox, cleanQuery)
                        }
                    }, 750L)
                }
            } else {
                val editBox = findFirstEditableNode(root)
                if (editBox != null) {
                    submitYouTubeQuery(editBox, cleanQuery)
                }
            }
        }, 1250L)
    }

    private fun submitYouTubeQuery(editBox: AccessibilityNodeInfo, query: String) {
        setNodeText(editBox, query)
        var submitted = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            submitted = editBox.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
        }
        mainHandler.postDelayed({
            if (!submitted) {
                val rSug = rootInActiveWindow
                if (rSug != null) {
                    val editRect = Rect()
                    editBox.getBoundsInScreen(editRect)
                    val sugNodes = mutableListOf<AccessibilityNodeInfo>()
                    collectNodes(rSug, sugNodes)
                    val firstSug = sugNodes.firstOrNull { n ->
                        if (n.isEditable) return@firstOrNull false
                        val txt = n.text?.toString()?.trim().orEmpty()
                        val rect = Rect()
                        n.getBoundsInScreen(rect)
                        txt.isNotEmpty() && rect.top > editRect.bottom && rect.top < editRect.bottom + 420
                    }
                    if (firstSug != null) {
                        clickNodeOrParent(firstSug)
                    }
                }
            }
            // Wait for results and tap the first video item
            mainHandler.postDelayed({
                val rRes = rootInActiveWindow ?: return@postDelayed
                val nodes = mutableListOf<AccessibilityNodeInfo>()
                collectNodes(rRes, nodes)
                val dm = resources.displayMetrics
                val minTop = (dm.heightPixels * 0.18f).toInt()
                val minWidth = (dm.widthPixels * 0.45f).toInt()
                val videoCard = nodes.firstOrNull { n ->
                    if (!n.isClickable || n.isEditable) return@firstOrNull false
                    val rect = Rect()
                    n.getBoundsInScreen(rect)
                    val desc = n.contentDescription?.toString()?.lowercase().orEmpty()
                    val hasVideoHint = desc.contains("minutes") || desc.contains("seconds") ||
                        desc.contains("views") || desc.contains("ago") || desc.contains("মিনিট") || desc.contains("ভিউ")
                    rect.top >= minTop && rect.width() >= minWidth && rect.height() >= 140 && (hasVideoHint || rect.height() >= 220)
                }
                if (videoCard != null) {
                    videoCard.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                }
            }, 1500L)
        }, 650L)
    }

    private fun schedulePickContactAndSend(
        queries: List<String>,
        messageText: String,
        autoSend: Boolean,
        delayMs: Long
    ) {
        mainHandler.postDelayed({
            val r3 = rootInActiveWindow ?: return@postDelayed
            val contact = findContactNode(r3, queries, excludeEditable = true)
            if (contact != null && clickNodeOrParent(contact)) {
                scheduleTypeAndSend(messageText, autoSend, delayMs = 950L)
            }
        }, delayMs)
    }

    private fun scheduleTypeAndSend(
        messageText: String,
        autoSend: Boolean,
        delayMs: Long
    ) {
        mainHandler.postDelayed({
            val r4 = rootInActiveWindow ?: return@postDelayed
            val msgBox = findBottomEditableNode(r4) ?: findFirstEditableNode(r4)
            if (msgBox != null) {
                setNodeText(msgBox, messageText)
                if (autoSend) {
                    mainHandler.postDelayed({
                        val r5 = rootInActiveWindow ?: return@postDelayed
                        val sendBtn = findSendButtonNode(r5)
                        if (sendBtn != null) {
                            clickNodeOrParent(sendBtn)
                        }
                    }, 550L)
                }
            }
        }, delayMs)
    }

    private fun collectNodes(node: AccessibilityNodeInfo?, out: MutableList<AccessibilityNodeInfo>) {
        if (node == null) return
        out.add(node)
        for (i in 0 until node.childCount) {
            collectNodes(node.getChild(i), out)
        }
    }

    private fun findSearchNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root, nodes)
        val keywords = listOf("search", "খুঁজুন", "সার্চ", "অনুসন্ধান", "find")
        return nodes.firstOrNull { n ->
            val id = n.viewIdResourceName?.lowercase().orEmpty()
            val txt = n.text?.toString()?.lowercase().orEmpty()
            val desc = n.contentDescription?.toString()?.lowercase().orEmpty()
            (n.isClickable || n.isEditable) && keywords.any { kw ->
                id.contains(kw) || txt.contains(kw) || desc.contains(kw)
            }
        }
    }

    private fun findContactNode(
        root: AccessibilityNodeInfo,
        queries: List<String>,
        excludeEditable: Boolean
    ): AccessibilityNodeInfo? {
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root, nodes)
        return nodes.firstOrNull { n ->
            if (excludeEditable && n.isEditable) return@firstOrNull false
            val txt = n.text?.toString()?.trim().orEmpty()
            val desc = n.contentDescription?.toString()?.trim().orEmpty()
            queries.any { q ->
                txt.contains(q, ignoreCase = true) || desc.contains(q, ignoreCase = true)
            }
        }
    }

    private fun findFirstEditableNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root, nodes)
        return nodes.firstOrNull { it.isEditable && it.isEnabled }
    }

    private fun findBottomEditableNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root, nodes)
        val editables = nodes.filter { it.isEditable && it.isEnabled }
        if (editables.isEmpty()) return null
        val rect = Rect()
        return editables.maxByOrNull {
            it.getBoundsInScreen(rect)
            rect.bottom
        }
    }

    private fun findSendButtonNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val nodes = mutableListOf<AccessibilityNodeInfo>()
        collectNodes(root, nodes)
        val keywords = listOf("send", "পাঠান", "submit")
        return nodes.firstOrNull { n ->
            if (n.isEditable) return@firstOrNull false
            val id = n.viewIdResourceName?.lowercase().orEmpty()
            val txt = n.text?.toString()?.lowercase().orEmpty()
            val desc = n.contentDescription?.toString()?.lowercase().orEmpty()
            (n.isClickable || n.parent?.isClickable == true) && keywords.any { kw ->
                id.contains(kw) || txt == kw || desc.contains(kw)
            }
        }
    }

    private fun setNodeText(node: AccessibilityNodeInfo, text: String): Boolean {
        node.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var cur: AccessibilityNodeInfo? = node
        while (cur != null) {
            if (cur.isClickable) {
                return cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            cur = cur.parent
        }
        return false
    }

    companion object {
        @Volatile
        var instance: RajiyaAccessibilityService? = null
            private set

        fun isEnabled(): Boolean = instance != null
    }
}
