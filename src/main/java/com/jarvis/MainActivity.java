package com.jarvis;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private TextToSpeech tts;
    private SpeechRecognizer ear;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                tts.setLanguage(Locale.UK);
                tts.setPitch(0.85f);
                say("Yes sir. I'm Jarvis, at your service.");
            }
        });

        WebView web = new WebView(this);
        web.getSettings().setJavaScriptEnabled(true);
        web.addJavascriptInterface(this, "Android");
        web.loadUrl("file:///android_asset/index.html");

        FrameLayout root = new FrameLayout(this);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(0xFF020A12);
        root.addView(web);
        setContentView(root);

        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
    }

    // Runs when you tap the circle
    @JavascriptInterface
    public void speak() {
        runOnUiThread(this::listen);
    }

    private void listen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
            return;
        }
        tts.stop();
        if (ear != null) ear.destroy();
        ear = SpeechRecognizer.createSpeechRecognizer(this);
        ear.setRecognitionListener(new RecognitionListener() {
            public void onReadyForSpeech(Bundle b) { show("Listening..."); }
            public void onResults(Bundle b) {
                ArrayList<String> words = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (words != null && !words.isEmpty()) handle(words.get(0));
            }
            public void onError(int er
