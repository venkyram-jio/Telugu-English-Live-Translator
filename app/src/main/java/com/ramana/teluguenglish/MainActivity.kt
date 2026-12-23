
package com.ramana.teluguenglish

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private var recognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var source: TextView
    private lateinit var output: TextView
    private lateinit var status: TextView
    private lateinit var startButton: Button
    private lateinit var copyTeluguButton: Button
    private lateinit var copyEnglishButton: Button

    private var listening = false
    private var restarting = false
    private var finalTranscript = StringBuilder()

    private val englishPlaceholder =
        "English translation will appear here once translation is integrated."

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        buildUi()

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO), 7
            )
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition is unavailable on this phone."
            startButton.isEnabled = false
        }
    }

    private fun buildUi() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(245, 247, 251))
        }

        val scroll = ScrollView(this)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 30, 22, 24)
        }

        val heading = TextView(this).apply {
            text = "Telugu → English"
            textSize = 29f
            setTextColor(Color.rgb(24, 43, 78))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        val subtitle = TextView(this).apply {
            text = "Live Speech Translator"
            textSize = 15f
            setTextColor(Color.rgb(100, 116, 139))
            setPadding(0, 5, 0, 22)
        }

        status = TextView(this).apply {
            text = "Ready to listen"
            textSize = 14f
            setTextColor(Color.rgb(37, 99, 235))
            setPadding(0, 0, 0, 14)
        }

        startButton = Button(this).apply {
            text = "START LISTENING"
            textSize = 15f
            isAllCaps = false
            setOnClickListener {
                if (listening) stopListening() else startListening()
            }
        }

        val teluguCard = createCard()

        val teluguTitle = TextView(this).apply {
            text = "TELUGU SPEECH"
            textSize = 13f
            setTextColor(Color.rgb(37, 99, 235))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        source = TextView(this).apply {
            text = "Your Telugu speech will appear here..."
            textSize = 20f
            setTextColor(Color.rgb(30, 41, 59))
            setPadding(0, 15, 0, 12)
            setTextIsSelectable(true)
        }

        copyTeluguButton = Button(this).apply {
            text = "COPY TELUGU"
            isAllCaps = false
            isEnabled = false
            setOnClickListener {
                copyText(source.text.toString(), "Telugu text")
            }
        }

        teluguCard.addView(teluguTitle)
        teluguCard.addView(source)
        teluguCard.addView(copyTeluguButton)

        val englishCard = createCard()

        val englishTitle = TextView(this).apply {
            text = "ENGLISH TRANSLATION"
            textSize = 13f
            setTextColor(Color.rgb(16, 145, 105))
            setTypeface(null, android.graphics.Typeface.BOLD)
        }

        output = TextView(this).apply {
            text = englishPlaceholder
            textSize = 20f
            setTextColor(Color.rgb(30, 41, 59))
            setPadding(0, 15, 0, 12)
            setTextIsSelectable(true)
        }

        copyEnglishButton = Button(this).apply {
            text = "COPY ENGLISH"
            isAllCaps = false
            isEnabled = false
            setOnClickListener {
                copyText(output.text.toString(), "English text")
            }
        }

        englishCard.addView(englishTitle)
        englishCard.addView(output)
        englishCard.addView(copyEnglishButton)

        val information = TextView(this).apply {
            text = "Tip: Speak clearly and pause naturally. Listening will automatically resume after short recognition pauses."
            textSize = 13f
            setTextColor(Color.rgb(100, 116, 139))
            setPadding(4, 18, 4, 10)
        }

        val footer = TextView(this).apply {
            text = "TELUGU ENGLISH TRANSLATOR • PROTOTYPE"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(148, 163, 184))
            setPadding(0, 24, 0, 10)
        }

        content.addView(heading)
        content.addView(subtitle)
        content.addView(status)
        content.addView(startButton)
        content.addView(teluguCard)
        content.addView(englishCard)
        content.addView(information)
        content.addView(footer)

        scroll.addView(content)
        root.addView(scroll)

        setContentView(root)
    }

    private fun createCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 20, 20, 16)
            setBackgroundColor(Color.WHITE)

            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )

            params.setMargins(0, 20, 0, 0)
            layoutParams = params
            elevation = 3f
        }
    }

    private fun copyText(text: String, label: String) {
        if (text.isBlank()) return

        val clipboard =
            getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        clipboard.setPrimaryClip(
            ClipData.newPlainText(label, text)
        )

        Toast.makeText(
            this,
            "$label copied!",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun startListening() {

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.RECORD_AUDIO), 7
            )
            return
        }

        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition service unavailable."
            return
        }

        finalTranscript.clear()
        source.text = "Listening for Telugu speech..."
        copyTeluguButton.isEnabled = false

        listening = true
        startButton.text = "STOP LISTENING"
        status.text = "Listening..."

        createRecognizer()
        beginRecognition()
    }

    private fun createRecognizer() {

        recognizer?.destroy()

        recognizer = SpeechRecognizer.createSpeechRecognizer(this)

        recognizer?.setRecognitionListener(
            object : RecognitionListener {

                override fun onReadyForSpeech(params: Bundle?) {
                    status.text = "Listening... Speak in Telugu"
                    restarting = false
                }

                override fun onBeginningOfSpeech() {
                    status.text = "Recognizing your speech..."
                }

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    status.text = "Processing speech..."
                }

                override fun onError(error: Int) {

                    if (!listening) return

                    // Error 6 = speech timeout
                    // Error 7 = no matching speech detected
                    if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                    ) {
                        status.text = "Waiting for your next sentence..."
                        scheduleRestart(600)
                    } else {
                        listening = false
                        startButton.text = "START LISTENING"

                        status.text = when (error) {
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Microphone permission is required."
                            SpeechRecognizer.ERROR_AUDIO ->
                                "Audio error. Please try again."
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "Network recognition error. Check your connection."
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                                "Recognizer busy. Please start again."
                            else ->
                                "Recognition error ($error). Tap Start to retry."
                        }
                    }
                }

                override fun onResults(results: Bundle?) {
                    val words = results
                        ?.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        )
                        ?.firstOrNull()

                    if (!words.isNullOrBlank()) {
                        if (finalTranscript.isNotEmpty()) {
                            finalTranscript.append(" ")
                        }

                        finalTranscript.append(words)
                        source.text = finalTranscript.toString()
                        copyTeluguButton.isEnabled = true
                    }

                    if (listening) {
                        scheduleRestart(500)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val words = partialResults
                        ?.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        )
                        ?.firstOrNull()

                    if (!words.isNullOrBlank()) {
                        val previous = finalTranscript.toString()

                        source.text = if (previous.isBlank()) {
                            words
                        } else {
                            "$previous $words"
                        }
                    }
                }

                override fun onEvent(
                    eventType: Int,
                    params: Bundle?
                ) {}
            }
        )
    }

    private fun beginRecognition() {

        if (!listening) return

        val intent = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                "te-IN"
            )

            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                "te-IN"
            )

            putExtra(
                RecognizerIntent.EXTRA_PARTIAL_RESULTS,
                true
            )

            putExtra(
                RecognizerIntent.EXTRA_MAX_RESULTS,
                1
            )
        }

        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            listening = false
            startButton.text = "START LISTENING"
            status.text = "Could not start listening. Please retry."
        }
    }

    private fun scheduleRestart(delay: Long) {

        if (!listening || restarting) return

        restarting = true

        handler.postDelayed({

            restarting = false

            if (listening) {
                beginRecognition()
            }

        }, delay)
    }

    private fun stopListening() {

        listening = false
        restarting = false

        handler.removeCallbacksAndMessages(null)

        try {
            recognizer?.cancel()
        } catch (_: Exception) {}

        startButton.text = "START LISTENING"
        status.text = "Recording stopped"

        if (finalTranscript.isNotEmpty()) {
            source.text = finalTranscript.toString()
            copyTeluguButton.isEnabled = true
        }
    }

    override fun onDestroy() {

        listening = false
        handler.removeCallbacksAndMessages(null)

        recognizer?.destroy()
        recognizer = null

        super.onDestroy()
    }
}
