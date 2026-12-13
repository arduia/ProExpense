package com.arduia.expense.feature.logging.capture.android

import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File

/**
 * Listens through the downloaded Vosk model; audio stays in memory and the heard text is only handed
 * to [onHeard] (R2, R6). Listening ends on [stop], a final result or [SILENCE_TIMEOUT_MS].
 */
class VoskSpeechCapture(
    modelDir: File,
) {
    private val model = Model(modelDir.absolutePath)
    private var service: SpeechService? = null

    fun start(
        onPartial: (String) -> Unit,
        onHeard: (String) -> Unit,
        onError: () -> Unit,
    ) {
        stop()
        val recognizer = Recognizer(model, SAMPLE_RATE)
        val listener =
            object : RecognitionListener {
                override fun onPartialResult(hypothesis: String?) = onPartial(textOf(hypothesis, "partial"))

                override fun onResult(hypothesis: String?) {
                    val heard = textOf(hypothesis, "text")
                    if (heard.isNotBlank()) finish { onHeard(heard) }
                }

                override fun onFinalResult(hypothesis: String?) = finish { onHeard(textOf(hypothesis, "text")) }

                override fun onError(exception: Exception?) = finish(onError)

                override fun onTimeout() = finish { onHeard("") }
            }
        service = SpeechService(recognizer, SAMPLE_RATE).also { it.startListening(listener, SILENCE_TIMEOUT_MS) }
    }

    private var finished = false

    private fun finish(block: () -> Unit) {
        if (finished) return
        finished = true
        service?.stop()
        block()
    }

    fun stop() {
        finished = false
        service?.stop()
        service?.shutdown()
        service = null
    }

    fun release() {
        stop()
        model.close()
    }

    private fun textOf(
        json: String?,
        key: String,
    ): String = json?.let { runCatching { JSONObject(it).optString(key) }.getOrNull() }.orEmpty()

    private companion object {
        const val SAMPLE_RATE = 16_000f
        const val SILENCE_TIMEOUT_MS = 8_000
    }
}
