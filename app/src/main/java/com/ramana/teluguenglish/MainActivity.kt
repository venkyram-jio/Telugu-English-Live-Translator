package com.ramana.teluguenglish

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions

class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var translator: Translator? = null

    private lateinit var statusText: TextView
    private lateinit var teluguEditor: EditText
    private lateinit var englishEditor: EditText
    private lateinit var listenButton: Button
    private lateinit var translateButton: Button

    private var listening = false
    private var restartPending = false
    private var translating = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        buildScreen()

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_MICROPHONE)
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.text = "Speech recognition is not available on this phone."
            listenButton.isEnabled = false
        }
    }

    private fun buildScreen() {
        val rootScroll = ScrollView(this).apply {
            setFillViewport(true)
            setBackgroundColor(Color.rgb(245, 247, 251))
        }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(26), dp(20), dp(28))
        }

        val title = TextView(this).apply {
            text = "Telugu  →  English"
            textSize = 29f
            setTextColor(Color.rgb(22, 42, 76))
            setTypeface(null, Typeface.BOLD)
        }
        val subtitle = TextView(this).apply {
            text = "Speak, edit, translate and copy your text"
            textSize = 14f
            setTextColor(Color.rgb(100, 116, 139))
            setPadding(0, dp(5), 0, dp(18))
        }

        statusText = TextView(this).apply {
            text = "Ready"
            textSize = 14f
            setTextColor(Color.rgb(37, 99, 235))
            setPadding(0, 0, 0, dp(10))
        }

        listenButton = actionButton("🎙  START LISTENING") {
            if (listening) stopListening() else startListening()
        }
        page.addView(title)
        page.addView(subtitle)
        page.addView(statusText)
        page.addView(listenButton, matchWidth())

        val teluguCard = card()
        teluguCard.addView(sectionHeading("TELUGU TEXT  ·  EDITABLE", Color.rgb(37, 99, 235)))
        teluguEditor = documentEditor("Your Telugu speech or typed text will appear here…")
        teluguCard.addView(teluguEditor, matchWidth())

        val teluguActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        teluguActions.addView(actionButton("NEW PARAGRAPH") { insertParagraph() }, weightedButtonParams())
        teluguActions.addView(actionButton("COPY TELUGU") { copyText(teluguEditor.text.toString(), "Telugu text") }, weightedButtonParams())
        teluguActions.addView(actionButton("CLEAR") { teluguEditor.text.clear() }, weightedButtonParams())
        teluguCard.addView(teluguActions)
        page.addView(teluguCard)

        translateButton = actionButton("TRANSLATE TO ENGLISH") { translateDocument() }
        val translateNote = TextView(this).apply {
            text = "First use downloads the Telugu–English model over Wi‑Fi. After it is downloaded, text translation runs on this phone without internet."
            textSize = 12f
            setTextColor(Color.rgb(100, 116, 139))
            setPadding(dp(3), dp(7), dp(3), dp(2))
        }
        page.addView(translateButton, matchWidth().apply { topMargin = dp(14) })
        page.addView(translateNote)

        val englishCard = card()
        englishCard.addView(sectionHeading("ENGLISH TRANSLATION  ·  EDITABLE", Color.rgb(5, 135, 100)))
        englishEditor = documentEditor("Your English translation will appear here…")
        englishCard.addView(englishEditor, matchWidth())

        val englishActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        englishActions.addView(actionButton("COPY ENGLISH") { copyText(englishEditor.text.toString(), "English text") }, weightedButtonParams())
        englishActions.addView(actionButton("SHARE ENGLISH") { shareText(englishEditor.text.toString()) }, weightedButtonParams())
        englishActions.addView(actionButton("CLEAR") { englishEditor.text.clear() }, weightedButtonParams())
        englishCard.addView(englishActions)
        page.addView(englishCard)

        val note = TextView(this).apply {
            text = "You can tap inside either text box to correct words, add paragraphs, or rewrite sentences. Speech recognition uses the Android speech service; its offline availability depends on the speech service installed on your phone."
            textSize = 12f
            setTextColor(Color.rgb(100, 116, 139))
            setPadding(dp(3), dp(17), dp(3), dp(5))
        }
        page.addView(note)

        rootScroll.addView(page)
        setContentView(rootScroll)
    }

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(14))
        background = rounded(Color.WHITE, 16, Color.rgb(226, 232, 240))
        elevation = dp(2).toFloat()
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(18) }
    }

    private fun sectionHeading(label: String, color: Int): TextView = TextView(this).apply {
        text = label
        textSize = 12f
        setTypeface(null, Typeface.BOLD)
        setTextColor(color)
        setPadding(0, 0, 0, dp(10))
    }

    private fun documentEditor(hintText: String): EditText = EditText(this).apply {
        hint = hintText
        textSize = 18f
        setTextColor(Color.rgb(30, 41, 59))
        setHintTextColor(Color.rgb(148, 163, 184))
        inputType = InputType.TYPE_CLASS_TEXT or
            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        gravity = Gravity.TOP or Gravity.START
        minLines = 7
        setPadding(dp(12), dp(12), dp(12), dp(12))
        background = rounded(Color.rgb(250, 251, 253), 10, Color.rgb(226, 232, 240))
        isVerticalScrollBarEnabled = true
        overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
    }

    private fun actionButton(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 12f
        setOnClickListener { action() }
    }

    private fun matchWidth(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun weightedButtonParams(): LinearLayout.LayoutParams = LinearLayout.LayoutParams(
        0,
        LinearLayout.LayoutParams.WRAP_CONTENT,
        1f
    ).apply {
        marginEnd = dp(4)
        topMargin = dp(8)
    }

    private fun rounded(fill: Int, radiusDp: Int, stroke: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(fill)
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(dp(1), stroke)
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun insertParagraph() {
        val current = teluguEditor.text
        if (current.isNotEmpty() && !current.endsWith("\n\n")) {
            current.append(if (current.endsWith("\n")) "\n" else "\n\n")
        }
        teluguEditor.requestFocus()
        teluguEditor.setSelection(teluguEditor.text.length)
    }

    private fun copyText(text: String, label: String) {
        if (text.isBlank()) {
            Toast.makeText(this, "There is no text to copy.", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(this, "$label copied", Toast.LENGTH_SHORT).show()
    }

    private fun shareText(text: String) {
        if (text.isBlank()) {
            Toast.makeText(this, "There is no English text to share.", Toast.LENGTH_SHORT).show()
            return
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(sendIntent, "Share English text"))
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_MICROPHONE)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText.text = "Speech recognition is unavailable."
            return
        }

        listening = true
        restartPending = false
        listenButton.text = "STOP LISTENING"
        statusText.text = "Starting microphone…"
        createRecognizer()
        beginRecognition()
    }

    private fun createRecognizer() {
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                statusText.text = "Listening… Speak in Telugu"
                restartPending = false
            }

            override fun onBeginningOfSpeech() {
                statusText.text = "Hearing your speech…"
            }

            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                statusText.text = "Processing this sentence…"
            }

            override fun onError(error: Int) {
                if (!listening) return
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                        statusText.text = "No speech detected. Listening again…"
                        scheduleRecognitionRestart(700)
                    }
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        statusText.text = "Restarting speech service…"
                        scheduleRecognitionRestart(1200)
                    }
                    else -> {
                        listening = false
                        listenButton.text = "🎙  START LISTENING"
                        statusText.text = when (error) {
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required."
                            SpeechRecognizer.ERROR_AUDIO -> "Microphone audio error. Please try again."
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Speech service network error. Check your connection."
                            else -> "Speech recognition stopped (code $error). Tap Start to retry."
                        }
                    }
                }
            }

            override fun onResults(results: Bundle?) {
                val words = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!words.isNullOrBlank()) appendRecognizedText(words)
                if (listening) scheduleRecognitionRestart(450)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val preview = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                statusText.text = if (preview.isNullOrBlank()) {
                    "Listening…"
                } else {
                    "Hearing: $preview"
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
    }

    private fun appendRecognizedText(words: String) {
        val current = teluguEditor.text.toString()
        val last = current.trimEnd().lastOrNull()
        val separator = when {
            current.isBlank() -> ""
            current.endsWith("\n") -> ""
            last == '.' || last == '!' || last == '?' || last == '।' -> "\n\n"
            else -> " "
        }
        teluguEditor.append(separator + words.trim())
        teluguEditor.setSelection(teluguEditor.text.length)
    }

    private fun beginRecognition() {
        if (!listening) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "te-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "te-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            recognizer?.startListening(intent)
        } catch (_: Exception) {
            statusText.text = "Could not restart microphone. Trying again…"
            scheduleRecognitionRestart(1000)
        }
    }

    private fun scheduleRecognitionRestart(delayMs: Long) {
        if (!listening || restartPending) return
        restartPending = true
        handler.postDelayed({
            restartPending = false
            if (listening) {
                try { recognizer?.cancel() } catch (_: Exception) {}
                beginRecognition()
            }
        }, delayMs)
    }

    private fun stopListening() {
        listening = false
        restartPending = false
        handler.removeCallbacksAndMessages(null)
        try { recognizer?.cancel() } catch (_: Exception) {}
        listenButton.text = "🎙  START LISTENING"
        statusText.text = "Recording stopped. Your Telugu document is editable."
    }

    private fun translateDocument() {
        val fullText = teluguEditor.text.toString().trim()
        if (fullText.isBlank()) {
            Toast.makeText(this, "Enter or record Telugu text first.", Toast.LENGTH_SHORT).show()
            return
        }
        if (translating) return

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.TELUGU)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
        val activeTranslator = translator ?: Translation.getClient(options).also { translator = it }

        translating = true
        translateButton.isEnabled = false
        statusText.text = "Checking Telugu–English model. First download needs Wi‑Fi…"

        val conditions = DownloadConditions.Builder().requireWifi().build()
        activeTranslator.downloadModelIfNeeded(conditions)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                statusText.text = "Translating your document on this phone…"
                val paragraphs = fullText
                    .split(Regex("\\n\\s*\\n"))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                translateParagraphAt(activeTranslator, paragraphs, 0, mutableListOf())
            }
            .addOnFailureListener { error ->
                finishTranslationWithError(
                    "Could not download the translation model. Connect to Wi‑Fi and try again. (${error.localizedMessage ?: "download error"})"
                )
            }
    }

    private fun translateParagraphAt(
        activeTranslator: Translator,
        paragraphs: List<String>,
        index: Int,
        translated: MutableList<String>
    ) {
        if (isFinishing || isDestroyed) return
        if (index >= paragraphs.size) {
            englishEditor.setText(translated.joinToString("\n\n"))
            englishEditor.setSelection(englishEditor.text.length)
            translating = false
            translateButton.isEnabled = true
            statusText.text = "Translation complete. You can edit or copy the English text."
            return
        }

        activeTranslator.translate(paragraphs[index])
            .addOnSuccessListener { result ->
                translated.add(result)
                translateParagraphAt(activeTranslator, paragraphs, index + 1, translated)
            }
            .addOnFailureListener { error ->
                finishTranslationWithError(
                    "Translation failed: ${error.localizedMessage ?: "unknown error"}"
                )
            }
    }

    private fun finishTranslationWithError(message: String) {
        translating = false
        translateButton.isEnabled = true
        statusText.text = message
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_MICROPHONE &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            statusText.text = "Microphone permission granted. Tap Start Listening."
        }
    }

    override fun onDestroy() {
        listening = false
        handler.removeCallbacksAndMessages(null)
        try { recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
        try { translator?.close() } catch (_: Exception) {}
        translator = null
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_MICROPHONE = 7
    }
}
