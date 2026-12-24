package com.timecapsule.app.domain.model;

import com.google.gson.annotations.SerializedName;

public class Memory {
    public static final String VISIBILITY_PUBLIC = "PUBLIC";
    public static final String VISIBILITY_PRIVATE = "PRIVATE";
    public static final String UNLOCK_GPS = "GPS";
    public static final String UNLOCK_QR = "QR";

    @SerializedName("memory_id")
    private String memoryId;
    @SerializedName("creator_id")
    private String creatorId;
    @SerializedName("creator_display_name")
    private String creatorDisplayName;
    @SerializedName("title")
    private String title;
    @SerializedName("category")
    private String category;
    @SerializedName("location_name")
    private String locationName;
    @SerializedName("latitude")
    private double latitude;
    @SerializedName("longitude")
    private double longitude;
    @SerializedName("visibility")
    private String visibility;
    @SerializedName("unlock_type")
    private String unlockType;
    @SerializedName("unlock_radius")
    private int unlockRadius;
    @SerializedName("cover_image_path")
    private String coverImagePath;
    @SerializedName("created_at")
    private String createdAt;
    @SerializedName("updated_at")
    private String updatedAt;
    @SerializedName("is_active")
    private boolean isActive = true;
    @SerializedName("is_demo_data")
    private boolean isDemoData = false;

    @SerializedName("distance_meters")
    private double distanceMeters = -1;
    @SerializedName("unlocked")
    private boolean unlocked = false;
    @SerializedName("saved")
    private boolean saved = false;

    public Memory() {
    }

    public String getMemoryId() { return memoryId; }
    public void setMemoryId(String memoryId) { this.memoryId = memoryId; }

    public String getCreatorId() { return creatorId; }
    public void setCreatorId(String creatorId) { this.creatorId = creatorId; }

    public String getCreatorDisplayName() { return creatorDisplayName; }
    public void setCreatorDisplayName(String creatorDisplayName) { this.creatorDisplayName = creatorDisplayName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public String getVisibility() { return visibility; }
    public void setVisibility(String visibility) { this.visibility = visibility; }

    public String getUnlockType() { return unlockType; }
    public void setUnlockType(String unlockType) { this.unlockType = unlockType; }

    public int getUnlockRadius() { return unlockRadius; }
    public void setUnlockRadius(int unlockRadius) { this.unlockRadius = unlockRadius; }

    public String getCoverImagePath() { return coverImagePath; }
    public void setCoverImagePath(String coverImagePath) { this.coverImagePath = coverImagePath; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }

    public boolean getIsActive() { return isActive; }
    public void setIsActive(boolean active) { isActive = active; }

    public boolean getIsDemoData() { return isDemoData; }
    public void setIsDemoData(boolean demoData) { isDemoData = demoData; }

    public double getDistanceMeters() { return distanceMeters; }
    public void setDistanceMeters(double distanceMeters) { this.distanceMeters = distanceMeters; }

    public boolean isUnlocked() { return unlocked; }
    public void setUnlocked(boolean unlocked) { this.unlocked = unlocked; }

    public boolean isSaved() { return saved; }
    public void setSaved(boolean saved) { this.saved = saved; }

    public boolean isPublic() {
        return VISIBILITY_PUBLIC.equalsIgnoreCase(visibility);
    }

    public boolean isQrUnlock() {
        return UNLOCK_QR.equalsIgnoreCase(unlockType);
    }
}
