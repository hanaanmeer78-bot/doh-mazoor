package com.dohmazoor.app.media

import android.content.Intent
import android.speech.RecognizerIntent

/**
 * Pure helper for Android's built-in system speech recognizer intent.
 * Supports English (India) and Hindi without requiring runtime RECORD_AUDIO permission.
 */
object VoiceInputHelper {

    fun languageTag(hindiPreferred: Boolean): String = if (hindiPreferred) "hi-IN" else "en-IN"

    fun buildSpeechIntent(
        hindiPreferred: Boolean,
        promptText: String
    ): Intent {
        val tag = languageTag(hindiPreferred)
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, tag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, tag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, promptText)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
    }

    fun extractTopTranscript(data: Intent?): String? {
        val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        return results?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    }
}
