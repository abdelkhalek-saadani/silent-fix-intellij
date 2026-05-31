package com.example.autocorrection

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
import com.intellij.openapi.util.TextRange

fun levenshtein(a: String, b: String): Int {
    val dp = Array(a.length + 1) { IntArray(b.length + 1) }
    for (i in 0..a.length) dp[i][0] = i
    for (j in 0..b.length) dp[0][j] = j
    for (i in 1..a.length) {
        for (j in 1..b.length) {
            dp[i][j] = if (a[i-1] == b[j-1]) dp[i-1][j-1]
            else 1 + minOf(dp[i-1][j], dp[i][j-1], dp[i-1][j-1])
        }
    }
    return dp[a.length][b.length]
}
val TS_KEYWORDS = setOf(
    // declarations
    "interface", "type", "enum", "namespace", "module", "declare",
    // class related
    "class", "abstract", "implements", "extends", "constructor",
    "readonly", "override", "static", "accessor",
    // access modifiers
    "public", "private", "protected",
    // functions
    "function", "return", "async", "await",
    // variables
    "const", "let", "var",
    // control flow
    "if", "else", "for", "while", "do", "switch", "case", "break",
    "continue", "return", "throw", "try", "catch", "finally",
    // types
    "string", "number", "boolean", "never", "void", "any", "unknown",
    "null", "undefined", "object", "symbol", "bigint",
    // other
    "import", "export", "from", "default", "as", "in", "of",
    "instanceof", "typeof", "keyof", "infer", "satisfies", "is",
    "new", "this", "super", "true", "false"
)

class KeywordDocumentListener(private val editor: Editor)
    : DocumentListener {

    override fun documentChanged(event: DocumentEvent) {
        val doc = event.document
        val offset = event.offset + event.newLength

        // only act when user typed a space or {
        val triggerChars = setOf(' ', '{', '\n')
        val typedChar = event.newFragment.lastOrNull() ?: return
        if (typedChar !in triggerChars) return

        // grab the word just before the trigger
        val wordRange = getWordBefore(doc, offset - 1) ?: return
        val word = doc.getText(wordRange)

        // check and correct
        val corrected = correct(word) ?: return



        if (corrected == word) return

        // delay the write until after the current event is done
        ApplicationManager.getApplication().invokeLater {
            WriteCommandAction.runWriteCommandAction(editor.project) {
                doc.replaceString(wordRange.startOffset, wordRange.endOffset, corrected)
            }
        }
    }

    private fun correct(word: String): String? {
        if (word in TS_KEYWORDS) return null // already correct
        return TS_KEYWORDS.firstOrNull { keyword ->
            levenshtein(word, keyword) == 1 // only 1 character off
        }
    }

    private fun getWordBefore(doc: Document, offset: Int): TextRange? {
        val text = doc.charsSequence
        var end = offset
        var start = offset

        // walk backwards while characters are word characters (letters, digits, _)
        while (start > 0 && text[start - 1].isLetterOrDigit() ||
            start > 0 && text[start - 1] == '_') {
            start--
        }

        if (start == end) return null // no word found
        return TextRange(start, end)
    }
}