package com.hamza.ai_keyboard.ime

import android.text.InputType
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import java.text.BreakIterator

class KeyboardInputBridge(private val service: AiKeyboardService) {

    fun commit(text: String) {
        service.currentInputConnection?.commitText(text, 1)
    }

    fun delete() {
        val ic = service.currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(32, 0)?.toString()
        if (before.isNullOrEmpty()) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL))
            return
        }
        val iterator = BreakIterator.getCharacterInstance()
        iterator.setText(before)
        val end = iterator.last()
        val start = iterator.previous()
        val count = if (start == BreakIterator.DONE) 1 else end - start
        ic.deleteSurroundingText(count.coerceAtLeast(1), 0)
    }

    fun enter() {
        val ic = service.currentInputConnection ?: return
        val info = service.currentInputEditorInfo
        val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val multiline = ((info?.inputType ?: 0) and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        if (multiline || action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.commitText("\n", 1)
        } else {
            ic.performEditorAction(action)
        }
    }

    fun replaceWord(current: String, replacement: String) {
        val ic = service.currentInputConnection ?: return
        if (current.isNotEmpty()) {
            ic.deleteSurroundingText(current.length, 0)
        }
        ic.commitText("$replacement ", 1)
    }

    fun textBeforeCursor(): String {
        return service.currentInputConnection
            ?.getTextBeforeCursor(1000, 0)?.toString() ?: ""
    }

    fun replaceBeforeCursor(original: String, replacement: String) {
        val ic = service.currentInputConnection ?: return
        if (original.isNotEmpty()) {
            ic.deleteSurroundingText(original.length, 0)
        }
        ic.commitText(replacement, 1)
    }

    fun moveCursor(left: Boolean) {
        val ic = service.currentInputConnection ?: return
        val code = if (left) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    fun selectAll() {
        service.currentInputConnection
            ?.performContextMenuAction(android.R.id.selectAll)
    }

    fun copy() {
        service.currentInputConnection
            ?.performContextMenuAction(android.R.id.copy)
    }

    fun cut() {
        service.currentInputConnection
            ?.performContextMenuAction(android.R.id.cut)
    }

    fun paste() {
        service.currentInputConnection
            ?.performContextMenuAction(android.R.id.paste)
    }

    fun deleteForward() {
        val ic = service.currentInputConnection ?: return
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_FORWARD_DEL))
        ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_FORWARD_DEL))
    }

    fun hide() {
        service.requestHideSelf(0)
    }
}
