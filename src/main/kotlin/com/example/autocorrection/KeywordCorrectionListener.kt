package com.example.autocorrection

import com.intellij.openapi.editor.event.EditorFactoryEvent
import com.intellij.openapi.editor.event.EditorFactoryListener

class KeywordCorrectorListener : EditorFactoryListener {
    override fun editorCreated(event: EditorFactoryEvent) {
        val editor = event.editor
        editor.document.addDocumentListener(
            KeywordDocumentListener(editor)
        )
    }
}