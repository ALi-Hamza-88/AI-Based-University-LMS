package com.example.project;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GeminiApiClient {
    private static final String DEFAULT_OPENROUTER_KEY = "";

    private static final String[] OPENROUTER_FREE_MODELS = new String[]{
            "google/gemma-2-9b-it:free",
            "qwen/qwen-2.5-7b-instruct:free",
            "meta-llama/llama-3.3-70b-instruct:free",
            "mistralai/mistral-7b-instruct:free",
            "google/gemini-2.5-flash-lite"
    };

    private static final String[] GOOGLE_MODELS = new String[]{
            "gemini-1.5-flash",
            "gemini-flash-latest"
    };

    private static String apiKey = "";

    public interface GeminiCallback {
        void onSuccess(String responseText);
        void onError(String error);
    }

    public static void setApiKey(String key) {
        if (key != null && !key.trim().isEmpty() && !key.trim().equals("YOUR_GEMINI_API_KEY")) {
            apiKey = key.trim();
        } else {
            apiKey = DEFAULT_OPENROUTER_KEY;
        }
    }

    public static void generateResponse(String prompt, GeminiCallback callback) {
        String activeKey = (apiKey == null || apiKey.trim().isEmpty() || apiKey.equals("YOUR_GEMINI_API_KEY")) 
                ? DEFAULT_OPENROUTER_KEY 
                : apiKey.trim();

        if (activeKey.startsWith("sk-or-v1")) {
            generateOpenRouterResponse(prompt, activeKey, 0, callback);
        } else {
            attemptGenerateGoogle(prompt, activeKey, 0, 0, callback);
        }
    }

    private static void generateOpenRouterResponse(String prompt, String keyToUse, int modelIndex, GeminiCallback callback) {
        if (modelIndex >= OPENROUTER_FREE_MODELS.length) {
            new Handler(Looper.getMainLooper()).post(() -> callback.onError("Could not complete request with current AI models. Please check your network or try again."));
            return;
        }

        String targetModel = OPENROUTER_FREE_MODELS[modelIndex];

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();

        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", prompt);

        JsonArray messages = new JsonArray();
        messages.add(userMsg);

        JsonObject bodyObj = new JsonObject();
        bodyObj.addProperty("model", targetModel);
        bodyObj.add("messages", messages);
        bodyObj.addProperty("max_tokens", 400);

        RequestBody body = RequestBody.create(
                bodyObj.toString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url("https://openrouter.ai/api/v1/chat/completions")
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Bearer " + keyToUse)
                .addHeader("HTTP-Referer", "https://example.com")
                .addHeader("X-Title", "AI-LMS Assistant")
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (modelIndex + 1 < OPENROUTER_FREE_MODELS.length) {
                    generateOpenRouterResponse(prompt, keyToUse, modelIndex + 1, callback);
                } else {
                    new Handler(Looper.getMainLooper()).post(() -> callback.onError("Network Error: " + e.getMessage()));
                }
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                Handler handler = new Handler(Looper.getMainLooper());
                if (!response.isSuccessful()) {
                    if (modelIndex + 1 < OPENROUTER_FREE_MODELS.length) {
                        generateOpenRouterResponse(prompt, keyToUse, modelIndex + 1, callback);
                        return;
                    }
                    String err = response.body() != null ? response.body().string() : "Unknown error";
                    handler.post(() -> callback.onError("Error (" + response.code() + "): " + err));
                    return;
                }

                try {
                    String jsonStr = response.body().string();
                    JsonObject jsonObject = JsonParser.parseString(jsonStr).getAsJsonObject();
                    JsonArray choices = jsonObject.getAsJsonArray("choices");
                    if (choices != null && !choices.isEmpty()) {
                        JsonObject choice = choices.get(0).getAsJsonObject();
                        JsonObject message = choice.getAsJsonObject("message");
                        if (message != null && message.has("content")) {
                            String text = message.get("content").getAsString();
                            handler.post(() -> callback.onSuccess(text));
                            return;
                        }
                    }
                    if (modelIndex + 1 < OPENROUTER_FREE_MODELS.length) {
                        generateOpenRouterResponse(prompt, keyToUse, modelIndex + 1, callback);
                    } else {
                        handler.post(() -> callback.onError("No response choices found in AI output."));
                    }
                } catch (Exception e) {
                    if (modelIndex + 1 < OPENROUTER_FREE_MODELS.length) {
                        generateOpenRouterResponse(prompt, keyToUse, modelIndex + 1, callback);
                    } else {
                        handler.post(() -> callback.onError("Parsing error: " + e.getMessage()));
                    }
                }
            }
        });
    }

    private static void attemptGenerateGoogle(String prompt, String keyToUse, int modelIndex, int retryCount, GeminiCallback callback) {
        if (modelIndex >= GOOGLE_MODELS.length) {
            generateOpenRouterResponse(prompt, DEFAULT_OPENROUTER_KEY, 0, callback);
            return;
        }

        String modelName = GOOGLE_MODELS[modelIndex];
        String url;
        if (keyToUse.startsWith("AIzaSy")) {
            url = "https://generativelanguage.googleapis.com/v1beta/models/" + modelName + ":generateContent?key=" + keyToUse;
        } else {
            url = "https://generativelanguage.googleapis.com/v1beta/models/" + modelName + ":generateContent";
        }

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();

        JsonObject contentObj = new JsonObject();
        JsonArray partsArray = new JsonArray();
        JsonObject partObj = new JsonObject();
        partObj.addProperty("text", prompt);
        partsArray.add(partObj);
        contentObj.add("parts", partsArray);

        JsonArray contentsArray = new JsonArray();
        contentsArray.add(contentObj);

        JsonObject bodyObj = new JsonObject();
        bodyObj.add("contents", contentsArray);

        JsonObject genConfig = new JsonObject();
        genConfig.addProperty("temperature", 0.7);
        genConfig.addProperty("maxOutputTokens", 300);
        bodyObj.add("generationConfig", genConfig);

        RequestBody body = RequestBody.create(
                bodyObj.toString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(url)
                .addHeader("Content-Type", "application/json")
                .addHeader("X-goog-api-key", keyToUse)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (retryCount < 1) {
                    new Handler(Looper.getMainLooper()).postDelayed(() -> attemptGenerateGoogle(prompt, keyToUse, modelIndex, retryCount + 1, callback), 500);
                } else {
                    new Handler(Looper.getMainLooper()).postDelayed(() -> attemptGenerateGoogle(prompt, keyToUse, modelIndex + 1, 0, callback), 500);
                }
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                Handler handler = new Handler(Looper.getMainLooper());

                if ((response.code() == 404 || response.code() == 503 || response.code() == 429 || response.code() == 403) && modelIndex + 1 < GOOGLE_MODELS.length) {
                    attemptGenerateGoogle(prompt, keyToUse, modelIndex + 1, 0, callback);
                    return;
                } else if (!response.isSuccessful()) {
                    generateOpenRouterResponse(prompt, DEFAULT_OPENROUTER_KEY, 0, callback);
                    return;
                }

                try {
                    String jsonStr = response.body().string();
                    JsonObject jsonObject = JsonParser.parseString(jsonStr).getAsJsonObject();
                    JsonArray candidates = jsonObject.getAsJsonArray("candidates");
                    if (candidates != null && candidates.size() > 0) {
                        JsonObject candidate = candidates.get(0).getAsJsonObject();
                        JsonObject content = candidate.getAsJsonObject("content");
                        JsonArray parts = content.getAsJsonArray("parts");
                        if (parts != null && parts.size() > 0) {
                            String text = parts.get(0).getAsJsonObject().get("text").getAsString();
                            handler.post(() -> callback.onSuccess(text));
                            return;
                        }
                    }
                    generateOpenRouterResponse(prompt, DEFAULT_OPENROUTER_KEY, 0, callback);
                } catch (Exception e) {
                    generateOpenRouterResponse(prompt, DEFAULT_OPENROUTER_KEY, 0, callback);
                }
            }
        });
    }
}
