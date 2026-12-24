package com.timecapsule.app.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.timecapsule.app.data.remote.SessionManager;
import com.timecapsule.app.data.remote.SupabaseClient;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.domain.model.UserProfile;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class AuthRepository {
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final SupabaseClient client;
    private final SessionManager sessionManager;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public AuthRepository(SupabaseClient client) {
        this.client = client;
        this.sessionManager = client.getSessionManager();
    }

    public boolean isLoggedIn() {
        return sessionManager.isLoggedIn();
    }

    public String getCurrentUserId() {
        return sessionManager.getUserId();
    }

    public LiveData<Result<UserProfile>> login(String email, String password) {
        MutableLiveData<Result<UserProfile>> liveData = new MutableLiveData<>(Result.loading());
        executor.execute(() -> {
            try {
                JsonObject payload = new JsonObject();
                payload.addProperty("email", email.trim());
                payload.addProperty("password", password);

                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/auth/v1/token?grant_type=password")
                        .post(RequestBody.create(payload.toString(), JSON))
                        .build();

                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "";
                    if (!res.isSuccessful()) {
                        liveData.postValue(Result.error(parseError(body, "Sign-in failed.")));
                        return;
                    }
                    JsonObject json = JsonParser.parseString(body).getAsJsonObject();
                    String accessToken = json.get("access_token").getAsString();
                    String refreshToken = json.has("refresh_token") ? json.get("refresh_token").getAsString() : "";
                    JsonObject userObj = json.getAsJsonObject("user");
                    String uid = userObj.get("id").getAsString();
                    String userEmail = userObj.has("email") ? userObj.get("email").getAsString() : email.trim();

                    sessionManager.saveSession(accessToken, refreshToken, uid, userEmail);
                    UserProfile profile = fetchProfileSync(uid, userEmail);
                    liveData.postValue(Result.success(profile));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage() != null ? e.getMessage() : "Network error during sign-in."));
            }
        });
        return liveData;
    }

    public LiveData<Result<UserProfile>> register(String displayName, String email, String password, boolean anonymousDefault) {
        MutableLiveData<Result<UserProfile>> liveData = new MutableLiveData<>(Result.loading());
        executor.execute(() -> {
            try {
                JsonObject payload = new JsonObject();
                payload.addProperty("email", email.trim());
                payload.addProperty("password", password);

                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/auth/v1/signup")
                        .post(RequestBody.create(payload.toString(), JSON))
                        .build();

                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    String body = res.body() != null ? res.body().string() : "";
                    if (!res.isSuccessful()) {
                        liveData.postValue(Result.error(parseError(body, "Registration failed.")));
                        return;
                    }
                    JsonObject json = JsonParser.parseString(body).getAsJsonObject();
                    if (!json.has("access_token") || json.get("access_token").isJsonNull()) {
                        liveData.postValue(Result.error("Account created! Please check your email to confirm, then sign in."));
                        return;
                    }
                    String accessToken = json.get("access_token").getAsString();
                    String refreshToken = json.has("refresh_token") ? json.get("refresh_token").getAsString() : "";
                    JsonObject userObj = json.getAsJsonObject("user");
                    String uid = userObj.get("id").getAsString();

                    sessionManager.saveSession(accessToken, refreshToken, uid, email.trim());

                    UserProfile profile = new UserProfile(uid, displayName.trim(), email.trim(), anonymousDefault);
                    insertProfileSync(profile);
                    liveData.postValue(Result.success(profile));
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage() != null ? e.getMessage() : "Registration failed."));
            }
        });
        return liveData;
    }

    private void insertProfileSync(UserProfile profile) throws IOException {
        Request req = new Request.Builder()
                .url(client.getBaseUrl() + "/rest/v1/profiles")
                .header("Prefer", "return=minimal")
                .post(RequestBody.create(client.getGson().toJson(profile), JSON))
                .build();
        try (Response res = client.getHttpClient().newCall(req).execute()) {
            if (!res.isSuccessful()) {
                throw new IOException("Profile creation failed: " + SupabaseClient.extractErrorMessage(res));
            }
        }
    }

    public LiveData<Result<Void>> sendPasswordReset(String email) {
        MutableLiveData<Result<Void>> liveData = new MutableLiveData<>(Result.loading());
        executor.execute(() -> {
            try {
                JsonObject payload = new JsonObject();
                payload.addProperty("email", email.trim());
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/auth/v1/recover")
                        .post(RequestBody.create(payload.toString(), JSON))
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    if (res.isSuccessful()) {
                        liveData.postValue(Result.success(null));
                    } else {
                        String body = res.body() != null ? res.body().string() : "";
                        liveData.postValue(Result.error(parseError(body, "Could not send reset email.")));
                    }
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public LiveData<Result<UserProfile>> fetchCurrentUserProfile() {
        MutableLiveData<Result<UserProfile>> liveData = new MutableLiveData<>(Result.loading());
        String uid = getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        executor.execute(() -> {
            try {
                UserProfile profile = fetchProfileSync(uid, sessionManager.getEmail());
                liveData.postValue(Result.success(profile));
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage() != null ? e.getMessage() : "Failed to load profile."));
            }
        });
        return liveData;
    }

    private UserProfile fetchProfileSync(String uid, String fallbackEmail) throws IOException {
        Request req = new Request.Builder()
                .url(client.getBaseUrl() + "/rest/v1/profiles?user_id=eq." + uid + "&select=*")
                .get()
                .build();
        try (Response res = client.getHttpClient().newCall(req).execute()) {
            String body = res.body() != null ? res.body().string() : "[]";
            if (res.isSuccessful()) {
                JsonArray arr = JsonParser.parseString(body).getAsJsonArray();
                if (arr.size() > 0) {
                    return client.getGson().fromJson(arr.get(0), UserProfile.class);
                }
            }
        }
        String name = (fallbackEmail != null && fallbackEmail.contains("@"))
                ? fallbackEmail.split("@")[0] : "Explorer";
        return new UserProfile(uid, name, fallbackEmail != null ? fallbackEmail : "", false);
    }

    public LiveData<Result<Void>> updateAnonymousPreference(boolean anonymousDisplay) {
        MutableLiveData<Result<Void>> liveData = new MutableLiveData<>(Result.loading());
        String uid = getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        executor.execute(() -> {
            try {
                JsonObject payload = new JsonObject();
                payload.addProperty("anonymous_display", anonymousDisplay);
                Request req = new Request.Builder()
                        .url(client.getBaseUrl() + "/rest/v1/profiles?user_id=eq." + uid)
                        .patch(RequestBody.create(payload.toString(), JSON))
                        .build();
                try (Response res = client.getHttpClient().newCall(req).execute()) {
                    if (res.isSuccessful()) {
                        liveData.postValue(Result.success(null));
                    } else {
                        liveData.postValue(Result.error("Failed to update setting."));
                    }
                }
            } catch (Exception e) {
                liveData.postValue(Result.error(e.getMessage()));
            }
        });
        return liveData;
    }

    public void logout() {
        String token = sessionManager.getAccessToken();
        sessionManager.clear();
        if (token != null && !token.isEmpty()) {
            executor.execute(() -> {
                try {
                    Request req = new Request.Builder()
                            .url(client.getBaseUrl() + "/auth/v1/logout")
                            .post(RequestBody.create("", JSON))
                            .build();
                    client.getHttpClient().newCall(req).execute().close();
                } catch (Exception ignored) {
                }
            });
        }
    }

    private String parseError(String body, String fallback) {
        try {
            JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
            if (obj.has("msg")) return obj.get("msg").getAsString();
            if (obj.has("error_description")) return obj.get("error_description").getAsString();
            if (obj.has("message")) return obj.get("message").getAsString();
        } catch (Exception ignored) {
        }
        return fallback;
    }
}
