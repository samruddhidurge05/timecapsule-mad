package com.timecapsule.app.domain.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

public class Memory {
    public static final String VISIBILITY_PUBLIC = "PUBLIC";
    public static final String VISIBILITY_PRIVATE = "PRIVATE";
    public static final String UNLOCK_GPS = "GPS";
    public static final String UNLOCK_QR = "QR";

    private String memoryId;
    private String creatorId;
    private String creatorDisplayName;
    private String title;
    private String category;
    private String locationName;
    private double latitude;
    private double longitude;
    private String geohash;
    private String visibility;
    private String unlockType;
    private int unlockRadius;
    private String coverImagePath;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private boolean isActive;
    private boolean isDemoData;

    @Exclude
    private double distanceMeters = -1;
    @Exclude
    private boolean unlocked = false;
    @Exclude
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

    public String getGeohash() { return geohash; }
    public void setGeohash(String geohash) { this.geohash = geohash; }

    public String getVisibility() { return visibility; }
    public void setVisibility(String visibility) { this.visibility = visibility; }

    public String getUnlockType() { return unlockType; }
    public void setUnlockType(String unlockType) { this.unlockType = unlockType; }

    public int getUnlockRadius() { return unlockRadius; }
    public void setUnlockRadius(int unlockRadius) { this.unlockRadius = unlockRadius; }

    public String getCoverImagePath() { return coverImagePath; }
    public void setCoverImagePath(String coverImagePath) { this.coverImagePath = coverImagePath; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }

    public boolean getIsActive() { return isActive; }
    public void setIsActive(boolean active) { isActive = active; }

    public boolean getIsDemoData() { return isDemoData; }
    public void setIsDemoData(boolean demoData) { isDemoData = demoData; }

    @Exclude
    public double getDistanceMeters() { return distanceMeters; }
    @Exclude
    public void setDistanceMeters(double distanceMeters) { this.distanceMeters = distanceMeters; }

    @Exclude
    public boolean isUnlocked() { return unlocked; }
    @Exclude
    public void setUnlocked(boolean unlocked) { this.unlocked = unlocked; }

    @Exclude
    public boolean isSaved() { return saved; }
    @Exclude
    public void setSaved(boolean saved) { this.saved = saved; }

    @Exclude
    public boolean isPublic() {
        return VISIBILITY_PUBLIC.equalsIgnoreCase(visibility);
    }

    @Exclude
    public boolean isQrUnlock() {
        return UNLOCK_QR.equalsIgnoreCase(unlockType);
    }
}
