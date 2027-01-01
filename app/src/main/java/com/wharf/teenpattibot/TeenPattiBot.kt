package com.wharf.teenpattibot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.random.Random

class TeenPattiBot : AccessibilityService() {
private val pkg = "com.teenpatti.hd.gold"
    private val engine = TeenPattiEngine()
    private var lastAction = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceInfo = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED or
                         AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            packageNames = arrayOf(pkg)
            notificationTimeout = 100
        }
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        val root = rootInActiveWindow ?: return
        if (System.currentTimeMillis() - lastAction < 1200) return

        val cards = readCards(root)
        val seen = cards != null
        val action = if (cards != null) {
            engine.decide(cards, true, potSize = 100, chaalAmt = 10)
        } else {
            TeenPattiEngine.Action.BLIND
        }

        Thread.sleep(Random.nextLong(700, 1800))
        when (action) {
            TeenPattiEngine.Action.BLIND -> tap(root, "Blind")
            TeenPattiEngine.Action.CHAAL -> tap(root, "Chaal")
            TeenPattiEngine.Action.PACK  -> tap(root, "Pack")
            TeenPattiEngine.Action.SHOW  -> tap(root, "Show")
        }
        lastAction = System.currentTimeMillis()
    }

    private fun readCards(root: AccessibilityNodeInfo): List<String>? {
        val nodes = root.findAccessibilityNodeInfosByViewId("$pkg:id/card_container")
            ?: return null
        val cards = mutableListOf<String>()
        for (node in nodes) {
            for (i in 0 until node.childCount) {
                val desc = node.getChild(i)?.contentDescription?.toString() ?: continue
                parseCard(desc)?.let { cards.add(it) }
            }
        }
        return if (cards.size == 3) cards else null
    }

    private fun parseCard(desc: String): String? {
        val suit = when {
            desc.contains("Spade", true) -> "S"
            desc.contains("Heart", true) -> "H"
            desc.contains("Diamond", true) -> "D"
            desc.contains("Club", true) -> "C"
            else -> return null
        }
        val rank = Regex("""(\d+|Jack|Queen|King|Ace)""").find(desc)?.value?.let {
            when (it) { "Jack"->"J"; "Queen"->"Q"; "King"->"K"; "Ace"->"A"; else->it }
        } ?: return null
        return "$suit$rank"
    }

    private fun tap(root: AccessibilityNodeInfo, label: String) {
        root.findAccessibilityNodeInfosByText(label).firstOrNull()
            ?.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    override fun onInterrupt() {}
}
