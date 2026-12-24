package com.jarvis;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.widget.EditText;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;
import org.json.JSONArray;
import org.json.JSONObject;

class Brain {
    interface Reply { void got(String text); }
    private static boolean busy = false;

    static void askForKey(Activity a) {
        SharedPreferences p = a.getSharedPreferences("jarvis", 0);
        if (!p.getString("key", "").isEmpty()) return;
        EditText box = new EditText(a);
        box.setHint("Paste Gemini API key");
        new AlertDialog.Builder(a).setTitle("Connect Jarvis brain").setView(box)
                .setPositiveButton("Save", (d, w) ->
                        p.edit().putString("key", box.getText().toString().trim()).apply())
                .show();
    }

    static void ask(Activity a, String question, Reply reply) {
        if (busy) return;
        String key = a.getSharedPreferences("jarvis", 0).getString("key", "");
        if (key.isEmpty()) {
            askForKey(a);
            reply.got("Sir, please add the key first.");
            return;
        }
        busy = true;
        new Thread(() -> {
            String answer;
            try {
                JSONObject rules = new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text",
                        "You are Jarvis, a personal assistant. Call the user sir. Reply in at most three short spoken sentences, without symbols.")));
                JSONObject message = new JSONObject().put("parts",
                        new JSONArray().put(new JSONObject().put("text", question)));
                JSONObject body = new JSONObject()
                        .put("system_instruction", rules)
                        .put("contents", new JSONArray().put(message));

                HttpURLConnection c = (HttpURLConnection) new URL(
                        "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent").openConnection();
                c.setRequestMethod("POST");
                c.setRequestProperty("Content-Type", "application/json");
                c.setRequestProperty("x-goog-api-key", key);
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                c.setDoOutput(true);
                try (OutputStream o = c.getOutputStream()) {
                    o.write(body.toString().getBytes("UTF-8"));
                }

                int code = c.getResponseCode();
                if (code != 200) {
                    answer = "Sorry sir, my brain returned error " + code;
                } else {
                    String json = new Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A").next();
                    JSONArray parts = new JSONObject(json).getJSONArray("candidates")
                            .getJSONObject(0).getJSONObject("content").getJSONArray("parts");
                    StringBuilder s = new StringBuilder();
                    for (int i = 0; i < parts.length(); i++) {
                        JSONObject part = parts.getJSONObject(i);
                        if (!part.optBoolean("thought")) s.append(part.optString("text"));
                    }
                    answer = s.toString();
                }
            } catch (Exception e) {
                answer = "Sorry sir, I could not reach my brain.";
            }
            String result = answer;
            a.runOnUiThread(() -> {
                busy = false;
                reply.got(result);
            });
        }).start();
    }
}
