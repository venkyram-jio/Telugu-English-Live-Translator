package com.ramana.teluguenglish

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Locale

class MainActivity : Activity() {
    private var recognizer: SpeechRecognizer? = null
    private lateinit var source: TextView
    private lateinit var output: TextView
    private lateinit var status: TextView
    private lateinit var start: Button
    private var listening = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 7)
        }
        buildUi()
        status.text = "Ready • Telugu → English"
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status.text = "Speech recognition service is not available on this phone."
            start.isEnabled = false
        }
    }

    private fun buildUi() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 32, 24, 24)
        }
        val heading = TextView(this).apply {
            text = "Telugu → English"
            textSize = 26f
            setTextColor(0xff172554.toInt())
        }
        status = TextView(this).apply { textSize = 14f; setPadding(0, 12, 0, 20) }
        start = Button(this).apply {
            text = "Start listening"
            setOnClickListener { if (listening) stopListening() else startListening() }
        }
        val sourceTitle = TextView(this).apply { text = "TELUGU SPEECH"; textSize = 12f; setPadding(0, 24, 0, 8) }
        source = TextView(this).apply { text = "Your recognized Telugu speech will appear here."; textSize = 18f; setTextColor(0xff334155.toInt()) }
        val outTitle = TextView(this).apply { text = "ENGLISH OUTPUT"; textSize = 12f; setPadding(0, 24, 0, 8) }
        output = TextView(this).apply { text = "English translation will appear here."; textSize = 20f; setTextColor(0xff0f172a.toInt()) }
        val note = TextView(this).apply {
            text = "Prototype note: this build uses the Android speech-recognition service. Offline Telugu recognition and professional grammar refinement are not yet integrated."
            textSize = 12f; setPadding(0, 28, 0, 0); setTextColor(0xff64748b.toInt())
        }
        page.addView(heading); page.addView(status); page.addView(start)
        page.addView(sourceTitle); page.addView(source); page.addView(outTitle); page.addView(output); page.addView(note)
        setContentView(ScrollView(this).apply { addView(page) })
    }

    private fun startListening() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 7); return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "No speech recognition service found.", Toast.LENGTH_LONG).show(); return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this).also { sr ->
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { status.text = "Listening…"; listening = true; start.text = "Stop listening" }
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { status.text = "Processing…" }
                override fun onError(error: Int) {
                    listening = false; start.text = "Start listening"
                    status.text = "Recognition stopped (code $error). Tap Start to try again."
                }
                override fun onResults(results: Bundle?) { showResult(results); restartIfListening() }
                override fun onPartialResults(partialResults: Bundle?) { showResult(partialResults) }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "te-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "te-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        listening = true
        start.text = "Stop listening"
        recognizer?.startListening(intent)
    }

    private fun showResult(bundle: Bundle?) {
        val text = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull() ?: return
        source.text = text
        output.text = "Translation is not connected in this prototype yet."
    }

    private fun restartIfListening() {
        if (!listening) return
        status.text = "Listening again…"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "te-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try { recognizer?.startListening(intent) } catch (_: Exception) { listening = false; start.text = "Start listening" }
    }

    private fun stopListening() {
        listening = false
        recognizer?.stopListening()
        status.text = "Stopped"
        start.text = "Start listening"
    }

    override fun onDestroy() {
        recognizer?.destroy()
        super.onDestroy()
    }
}
