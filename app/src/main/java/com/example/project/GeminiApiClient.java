package com.example.project;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class GeminiApiClient {
    private static final String MODEL_NAME = "gemini-1.5-flash";
    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL_NAME + ":generateContent?key=";
    
    // User configured Gemini API key
    private static String apiKey = "";

    public interface GeminiCallback {
        void onSuccess(String responseText);
        void onError(String error);
    }

    public static void setApiKey(String key) {
        if (key != null && !key.trim().isEmpty()) {
            apiKey = key.trim();
        }
    }

    public static void generateResponse(String prompt, GeminiCallback callback) {
        OkHttpClient client = new OkHttpClient();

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

        RequestBody body = RequestBody.create(
                bodyObj.toString(),
                MediaType.parse("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(BASE_URL + apiKey)
                .post(body)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                new Handler(Looper.getMainLooper()).post(() -> callback.onError(e.getMessage()));
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                Handler handler = new Handler(Looper.getMainLooper());
                if (!response.isSuccessful()) {
                    String err = response.body() != null ? response.body().string() : "Unknown error";
                    handler.post(() -> callback.onError("Error (" + response.code() + "): " + err));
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
                    handler.post(() -> callback.onError("No response text found in Gemini output."));
                } catch (Exception e) {
                    handler.post(() -> callback.onError("Parsing error: " + e.getMessage()));
                }
            }
        });
    }
}
