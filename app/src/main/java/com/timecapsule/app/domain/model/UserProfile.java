package com.timecapsule.app.domain.model;

import com.google.gson.annotations.SerializedName;

public class UserProfile {
    @SerializedName("user_id")
    private String userId;
    @SerializedName("display_name")
    private String displayName;
    @SerializedName("email")
    private String email;
    @SerializedName("profile_image_path")
    private String profileImagePath;
    @SerializedName("anonymous_display")
    private boolean anonymousDisplay;
    @SerializedName("created_at")
    private String createdAt;
    @SerializedName("account_status")
    private String accountStatus;

    public UserProfile() {
    }

    public UserProfile(String userId, String displayName, String email, boolean anonymousDisplay) {
        this.userId = userId;
        this.displayName = displayName;
        this.email = email;
        this.profileImagePath = "";
        this.anonymousDisplay = anonymousDisplay;
        this.accountStatus = "ACTIVE";
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getProfileImagePath() { return profileImagePath; }
    public void setProfileImagePath(String profileImagePath) { this.profileImagePath = profileImagePath; }

    public boolean isAnonymousDisplay() { return anonymousDisplay; }
    public void setAnonymousDisplay(boolean anonymousDisplay) { this.anonymousDisplay = anonymousDisplay; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }
}
