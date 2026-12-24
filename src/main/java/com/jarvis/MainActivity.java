package com.jarvis;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.AlarmClock;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private TextToSpeech tts;
    private SpeechRecognizer ear;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Reminder.scheduleAll(this);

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

        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO,
                "android.permission.POST_NOTIFICATIONS"}, 1);
    }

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
            public void onError(int error) { say("Sorry sir, I didn't catch that."); show("Error " + error); }
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float v) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() {}
            public void onPartialResults(Bundle b) {}
            public void onEvent(int i, Bundle b) {}
        });
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN");
        ear.startListening(i);
    }

    private void handle(String heard) {
        String cmd = heard.toLowerCase(Locale.ROOT).trim();
        show(cmd);
        if (cmd.startsWith("open ")) {
            openApp(cmd.substring(5).trim());
        } else if (cmd.contains("alarm")) {
            setAlarm(cmd);
        } else if (cmd.contains("schedule")) {
            readSchedule();
        } else if (cmd.contains("finished") || cmd.contains("completed") || cmd.contains("done")) {
            say("Yes sir. Great job! I am proud of you.");
        } else if (cmd.contains("goodbye") || cmd.contains("good bye")) {
            say("Goodbye sir.");
            moveTaskToBack(true);
        } else if (cmd.contains("time")) {
            say("Sir, it is " + new SimpleDateFormat("h:mm a", Locale.UK).format(new Date()));
        } else {
            say("Sorry sir, I can't do that yet.");
        }
    }

    private void readSchedule() {
        StringBuilder s = new StringBuilder("Yes sir. Your schedule today. ");
        for (String[] item : Reminder.PLAN) {
            if (item[1].startsWith("Drink")) continue;
            int h = Integer.parseInt(item[0].substring(0, 2));
            s.append("At ").append(h > 12 ? h - 12 : h).append(":").append(item[0].substring(3))
             .append(h < 12 ? " AM. " : " PM. ").append(item[1]).append(" ");
        }
        say(s.toString());
    }

    private void setAlarm(String cmd) {
        Matcher m = Pattern.compile("(\\d{1,2}?)(?::?(\\d{2}))?(?!\\d)\\s*(a\\.?m|p\\.?m)?").matcher(cmd);
        if (!m.find()) {
            say("Sir, please say, set alarm for 8 AM.");
            return;
        }
        int hour = Integer.parseInt(m.group(1));
        int minute = m.group(2) == null ? 0 : Integer.parseInt(m.group(2));
        String half = m.group(3);
        if (half != null && half.startsWith("p") && hour < 12) hour += 12;
        if (half != null && half.startsWith("a") && hour == 12) hour = 0;
        if (hour > 23 || minute > 59) {
            say("Sorry sir, that time is not valid.");
            return;
        }
        startActivity(new Intent(AlarmClock.ACTION_SET_ALARM)
                .putExtra(AlarmClock.EXTRA_HOUR, hour)
                .putExtra(AlarmClock.EXTRA_MINUTES, minute)
                .putExtra(AlarmClock.EXTRA_SKIP_UI, true));
        say("Yes sir, alarm is set.");
    }

    private void openApp(String name) {
        if (name.contains("mail")) name = "gmail";
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        String wanted = name.replace(" ", "");
        String best = null;
        for (ResolveInfo r : pm.queryIntentActivities(main, 0)) {
            String label = r.loadLabel(pm).toString().toLowerCase(Locale.ROOT).replace(" ", "");
            if (label.equals(wanted)) { best = r.activityInfo.packageName; break; }
            if (best == null && label.contains(wanted)) best = r.activityInfo.packageName;
        }
        if (best == null) {
            say("Sorry sir, I couldn't find " + name);
            return;
        }
        say("Yes sir, opening " + name);
        startActivity(pm.getLaunchIntentForPackage(best));
    }

    private void say(String text) {
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis");
    }

    private void show(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        if (ear != null) ear.destroy();
        tts.shutdown();
        super.onDestroy();
    }
}
