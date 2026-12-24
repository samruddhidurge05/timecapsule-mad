package com.timecapsule.app.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.timecapsule.app.data.remote.FirebaseDataSource;
import com.timecapsule.app.domain.model.Result;
import com.timecapsule.app.domain.model.UserProfile;
import java.util.HashMap;
import java.util.Map;

public class AuthRepository {
    private static final String COLLECTION_USERS = "users";
    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    public AuthRepository(FirebaseDataSource dataSource) {
        this.auth = dataSource.getAuth();
        this.db = dataSource.getFirestore();
    }

    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public String getCurrentUserId() {
        FirebaseUser user = auth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public LiveData<Result<UserProfile>> login(String email, String password) {
        MutableLiveData<Result<UserProfile>> liveData = new MutableLiveData<>(Result.loading());
        auth.signInWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user != null) {
                        fetchProfileInto(user.getUid(), liveData);
                    } else {
                        liveData.setValue(Result.error("Authentication succeeded but user is null."));
                    }
                })
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error(e.getMessage() != null ? e.getMessage() : "Sign-in failed.")
                ));
        return liveData;
    }

    public LiveData<Result<UserProfile>> register(String displayName, String email, String password, boolean anonymousDefault) {
        MutableLiveData<Result<UserProfile>> liveData = new MutableLiveData<>(Result.loading());
        auth.createUserWithEmailAndPassword(email.trim(), password)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user == null) {
                        liveData.setValue(Result.error("Registration failed."));
                        return;
                    }
                    UserProfile profile = new UserProfile(user.getUid(), displayName.trim(), email.trim(), anonymousDefault);
                    db.collection(COLLECTION_USERS).document(user.getUid()).set(profile)
                            .addOnSuccessListener(unused -> liveData.setValue(Result.success(profile)))
                            .addOnFailureListener(e -> liveData.setValue(
                                    Result.error("Account created, but profile setup failed: " + e.getMessage())
                            ));
                })
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error(e.getMessage() != null ? e.getMessage() : "Registration failed.")
                ));
        return liveData;
    }

    public LiveData<Result<Void>> sendPasswordReset(String email) {
        MutableLiveData<Result<Void>> liveData = new MutableLiveData<>(Result.loading());
        auth.sendPasswordResetEmail(email.trim())
                .addOnSuccessListener(unused -> liveData.setValue(Result.success(null)))
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error(e.getMessage() != null ? e.getMessage() : "Could not send reset email.")
                ));
        return liveData;
    }

    public LiveData<Result<UserProfile>> fetchCurrentUserProfile() {
        MutableLiveData<Result<UserProfile>> liveData = new MutableLiveData<>(Result.loading());
        String uid = getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        fetchProfileInto(uid, liveData);
        return liveData;
    }

    private void fetchProfileInto(String uid, MutableLiveData<Result<UserProfile>> liveData) {
        db.collection(COLLECTION_USERS).document(uid).get()
                .addOnSuccessListener(snap -> {
                    if (snap.exists()) {
                        UserProfile profile = snap.toObject(UserProfile.class);
                        liveData.setValue(Result.success(profile));
                    } else {
                        FirebaseUser user = auth.getCurrentUser();
                        UserProfile fallback = new UserProfile(
                                uid,
                                user != null && user.getEmail() != null ? user.getEmail().split("@")[0] : "Explorer",
                                user != null && user.getEmail() != null ? user.getEmail() : "",
                                false
                        );
                        liveData.setValue(Result.success(fallback));
                    }
                })
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error(e.getMessage() != null ? e.getMessage() : "Failed to load profile.")
                ));
    }

    public LiveData<Result<Void>> updateAnonymousPreference(boolean anonymousDisplay) {
        MutableLiveData<Result<Void>> liveData = new MutableLiveData<>(Result.loading());
        String uid = getCurrentUserId();
        if (uid == null) {
            liveData.setValue(Result.error("Not signed in."));
            return liveData;
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("anonymousDisplay", anonymousDisplay);
        db.collection(COLLECTION_USERS).document(uid).update(updates)
                .addOnSuccessListener(unused -> liveData.setValue(Result.success(null)))
                .addOnFailureListener(e -> liveData.setValue(
                        Result.error(e.getMessage() != null ? e.getMessage() : "Failed to update setting.")
                ));
        return liveData;
    }

    public void logout() {
        auth.signOut();
    }
}
