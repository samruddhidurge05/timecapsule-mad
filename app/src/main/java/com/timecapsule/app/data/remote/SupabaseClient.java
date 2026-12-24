package com.timecapsule.app.data.remote;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.timecapsule.app.BuildConfig;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class SupabaseClient {
    private static final String STORAGE_BUCKET = "memory-photos";

    private final SessionManager sessionManager;
    private final OkHttpClient httpClient;
    private final Gson gson;

    public SupabaseClient(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
        this.gson = new GsonBuilder().create();
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(25, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    Request original = chain.request();
                    Request.Builder builder = original.newBuilder()
                            .header("apikey", BuildConfig.SUPABASE_ANON_KEY);
                    String token = sessionManager.getAccessToken();
                    if (token != null && !token.isEmpty()) {
                        builder.header("Authorization", "Bearer " + token);
                    } else {
                        builder.header("Authorization", "Bearer " + BuildConfig.SUPABASE_ANON_KEY);
                    }
                    return chain.proceed(builder.build());
                })
                .build();
    }

    public String getBaseUrl() {
        String url = BuildConfig.SUPABASE_URL;
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public OkHttpClient getHttpClient() {
        return httpClient;
    }

    public Gson getGson() {
        return gson;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public String getPublicPhotoUrl(String objectPath) {
        if (objectPath == null || objectPath.isEmpty()) return "";
        if (objectPath.startsWith("http")) return objectPath;
        return getBaseUrl() + "/storage/v1/object/public/" + STORAGE_BUCKET + "/" + objectPath;
    }

    public static String extractErrorMessage(Response response) {
        try {
            if (response.body() != null) {
                String raw = response.body().string();
                if (!raw.isEmpty()) {
                    return raw;
                }
            }
        } catch (IOException ignored) {
        }
        return "Request failed with HTTP " + response.code();
    }
}
