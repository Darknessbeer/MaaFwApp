package com.aliothmoon.maafw.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.aliothmoon.maafw.constant.TextInputResult
import timber.log.Timber

/** ACTION_SET_TEXT 只对标准可编辑控件有效，自绘输入框写不进去 */
internal object AccessibilityTextWriter {

    /** 输入框刚点开时节点可能还没就绪，或者焦点落在别的窗口上：重试几次再放弃 */
    private const val MAX_ATTEMPTS = 3
    private const val RETRY_DELAY_MS = 250L
    /** 兜底扫描窗口树的上限，防止异常树结构把线程拖死 */
    private const val MAX_SCAN_NODES = 600

    fun write(service: AccessibilityService, displayId: Int, targetPackage: String, text: String): Int {
        var lastResult = TextInputResult.NO_FOCUSED_INPUT
        for (attempt in 0 until MAX_ATTEMPTS) {
            val result = writeOnce(service, displayId, targetPackage, text)
            if (result == TextInputResult.OK) return result
            lastResult = result
            // 这几类的结论重试没意义：不支持该屏
            if (result == TextInputResult.UNSUPPORTED_DISPLAY) return result
            if (attempt != MAX_ATTEMPTS - 1) Thread.sleep(RETRY_DELAY_MS)
        }
        return lastResult
    }

    private fun writeOnce(service: AccessibilityService, displayId: Int, targetPackage: String, text: String): Int {
        val windows = windowsOn(service, displayId) ?: return TextInputResult.UNSUPPORTED_DISPLAY
        val ordered = windows.sortedByDescending { it.isFocused }

        // 1) 焦点节点优先
        val focused = ordered.flatMap { window ->
            val root = window.root ?: return@flatMap emptyList()
            listOfNotNull(root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.takeIf { it.isEditable })
        }
        var lastResult = TextInputResult.NO_FOCUSED_INPUT
        var foreignSeen = false
        for (node in focused) {
            val pkg = node.packageName?.toString().orEmpty()
            if (targetPackage.isNotEmpty() && pkg != targetPackage) {
                foreignSeen = true
                continue
            }
            val result = trySetText(node, text)
            Timber.i(
                "AccessibilityTextWriter: focused pkg=%s cls=%s visible=%s hint=%s result=%d",
                pkg, node.className, node.isVisibleToUser, node.isShowingHintText, result,
            )
            if (result == TextInputResult.OK) return result
            lastResult = result
        }

        // 2) 焦点可能还挂在旧弹窗的输入框上：扫一遍窗口树里其它可见可编辑节点
        var scanned = 0
        for (window in ordered) {
            val root = window.root ?: continue
            val stack = ArrayDeque<AccessibilityNodeInfo>()
            stack.add(root)
            while (stack.isNotEmpty() && scanned < MAX_SCAN_NODES) {
                val node = stack.removeLast()
                scanned++
                if (node.isEditable && node.isVisibleToUser) {
                    val pkg = node.packageName?.toString().orEmpty()
                    if (targetPackage.isEmpty() || pkg == targetPackage) {
                        val result = trySetText(node, text)
                        Timber.i(
                            "AccessibilityTextWriter: scanned pkg=%s cls=%s focused=%s result=%d",
                            pkg, node.className, node.isFocused, result,
                        )
                        if (result == TextInputResult.OK) return result
                        lastResult = result
                    }
                }
                for (i in 0 until node.childCount) node.getChild(i)?.let { stack.add(it) }
            }
        }

        if (lastResult == TextInputResult.NO_FOCUSED_INPUT && foreignSeen) return TextInputResult.FOREIGN_PACKAGE
        return lastResult
    }

    private fun trySetText(node: AccessibilityNodeInfo, text: String): Int {
        // 密码框读不到原文，显示提示文字时 text 是那段提示，两种都当空框处理
        val current = if (node.isPassword || node.isShowingHintText) "" else node.text?.toString().orEmpty()
        val (merged, cursor) = mergeAtSelection(current, node.textSelectionStart, node.textSelectionEnd, text)
        val setText = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, merged)
        }
        if (!node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, setText)) {
            return TextInputResult.ACTION_FAILED
        }
        val selection = Bundle().apply {
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, cursor)
            putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, cursor)
        }
        node.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selection)
        return TextInputResult.OK
    }

    /** Android 11 以下只能看到主屏的窗口 */
    private fun windowsOn(service: AccessibilityService, displayId: Int): List<AccessibilityWindowInfo>? = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> service.windowsOnAllDisplays.get(displayId).orEmpty()
        displayId == Display.DEFAULT_DISPLAY -> service.windows
        else -> null
    }
}

/** ACTION_SET_TEXT 是整段替换，InputText 是在光标处输入，所以先拼好全文；选区未知（-1）时接在末尾 */
internal fun mergeAtSelection(current: String, selectionStart: Int, selectionEnd: Int, insert: String): Pair<String, Int> {
    if (selectionStart < 0 || selectionEnd < 0) {
        return current + insert to current.length + insert.length
    }
    val start = minOf(selectionStart, selectionEnd).coerceIn(0, current.length)
    val end = maxOf(selectionStart, selectionEnd).coerceIn(0, current.length)
    return current.substring(0, start) + insert + current.substring(end) to start + insert.length
}
