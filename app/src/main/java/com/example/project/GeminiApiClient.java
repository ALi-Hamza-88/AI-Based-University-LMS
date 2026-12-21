package com.example.project;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Chat client for an OpenAI-compatible endpoint (OpenRouter).
 * Sends: one system message + the recent conversation, so replies stay in context.
 *
 * The API key is NOT in the source. Put  AI_API_KEY=...  in local.properties
 * (see build.gradle.kts). For a production app, move this call to a backend
 * (e.g. Cloud Function) because any key inside an APK can be extracted.
 */
public class GeminiApiClient {

    private static final String ENDPOINT = "https://openrouter.ai/api/v1/chat/completions";

    /** Tried in order; the next one is used if a model is unavailable / rate-limited. */
    private static final String[] MODELS = new String[]{
            "meta-llama/llama-3.3-70b-instruct:free",
            "google/gemini-2.5-flash-lite",
            "qwen/qwen-2.5-72b-instruct:free",
            "google/gemma-2-9b-it:free"
    };

    private static final int MAX_TOKENS = 1024;
    private static final double TEMPERATURE = 0.6;

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build();

    private static String apiKeyOverride = null;

    public interface GeminiCallback {
        void onSuccess(String responseText);
        void onError(String error);
    }

    /** One turn of the conversation. role is "user" or "assistant". */
    public static class Turn {
        public final String role;
        public final String content;

        public Turn(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    /** Optional: set a key at runtime (e.g. from a settings screen). */
    public static void setApiKey(String key) {
        apiKeyOverride = (key == null || key.trim().isEmpty()) ? null : key.trim();
    }

    private static String activeKey() {
        if (apiKeyOverride != null) return apiKeyOverride;
        return BuildConfig.AI_API_KEY;
    }

    /** Main entry point: system prompt + conversation history. */
    public static void chat(String systemPrompt, List<Turn> history, GeminiCallback callback) {
        String key = activeKey();
        if (key == null || key.trim().isEmpty()) {
            postError(callback, "AI key is not configured. Add AI_API_KEY to local.properties and rebuild.");
            return;
        }

        JsonArray messages = new JsonArray();
        JsonObject sys = new JsonObject();
        sys.addProperty("role", "system");
        sys.addProperty("content", systemPrompt);
        messages.add(sys);
        for (Turn t : history) {
            JsonObject m = new JsonObject();
            m.addProperty("role", t.role);
            m.addProperty("content", t.content);
            messages.add(m);
        }
        attempt(messages, key.trim(), 0, callback);
    }

    /** Backwards-compatible single-prompt call. */
    public static void generateResponse(String prompt, GeminiCallback callback) {
        chat("You are a helpful university assistant.",
                Collections.singletonList(new Turn("user", prompt)), callback);
    }

    private static void attempt(JsonArray messages, String key, int modelIndex, GeminiCallback callback) {
        if (modelIndex >= MODELS.length) {
            postError(callback, "The AI service is busy or unavailable right now. Please try again in a moment.");
            return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("model", MODELS[modelIndex]);
        body.add("messages", messages);
        body.addProperty("max_tokens", MAX_TOKENS);
        body.addProperty("temperature", TEMPERATURE);

        Request request = new Request.Builder()
                .url(ENDPOINT)
                .addHeader("Authorization", "Bearer " + key)
                .addHeader("Content-Type", "application/json")
                .addHeader("X-Title", "AI-LMS Assistant")
                .post(RequestBody.create(body.toString(), JSON))
                .build();

        CLIENT.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                attempt(messages, key, modelIndex + 1, callback);
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try (Response r = response) {
                    String raw = r.body() != null ? r.body().string() : "";

                    if (r.code() == 401) {
                        postError(callback, "The AI key was rejected (401). Check AI_API_KEY.");
                        return;
                    }
                    if (!r.isSuccessful()) {
                        attempt(messages, key, modelIndex + 1, callback);
                        return;
                    }

                    String text = extractText(raw);
                    if (text == null || text.trim().isEmpty()) {
                        attempt(messages, key, modelIndex + 1, callback);
                        return;
                    }
                    String finalText = text.trim();
                    new Handler(Looper.getMainLooper()).post(() -> callback.onSuccess(finalText));
                } catch (Exception e) {
                    attempt(messages, key, modelIndex + 1, callback);
                }
            }
        });
    }

    private static String extractText(String raw) {
        JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
        JsonArray choices = root.getAsJsonArray("choices");
        if (choices == null || choices.size() == 0) return null;
        JsonObject message = choices.get(0).getAsJsonObject().getAsJsonObject("message");
        if (message == null) return null;
        JsonElement content = message.get("content");
        if (content == null || content.isJsonNull()) return null;
        return content.getAsString();
    }

    private static void postError(GeminiCallback callback, String msg) {
        new Handler(Looper.getMainLooper()).post(() -> callback.onError(msg));
    }
}
