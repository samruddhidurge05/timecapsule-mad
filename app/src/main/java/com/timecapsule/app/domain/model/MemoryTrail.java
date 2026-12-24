package com.timecapsule.app.domain.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class MemoryTrail {
    @SerializedName("trail_id")
    private String trailId;
    @SerializedName("title")
    private String title;
    @SerializedName("description")
    private String description;
    @SerializedName("creator_id")
    private String creatorId;
    @SerializedName("cover_image_path")
    private String coverImagePath;
    @SerializedName("memory_ids")
    private List<String> memoryIds;
    @SerializedName("created_at")
    private String createdAt;
    @SerializedName("is_active")
    private boolean isActive;

    public MemoryTrail() {
        this.memoryIds = new ArrayList<>();
    }

    public String getTrailId() { return trailId; }
    public void setTrailId(String trailId) { this.trailId = trailId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCreatorId() { return creatorId; }
    public void setCreatorId(String creatorId) { this.creatorId = creatorId; }

    public String getCoverImagePath() { return coverImagePath; }
    public void setCoverImagePath(String coverImagePath) { this.coverImagePath = coverImagePath; }

    public List<String> getMemoryIds() { return memoryIds; }
    public void setMemoryIds(List<String> memoryIds) { this.memoryIds = memoryIds; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public boolean getIsActive() { return isActive; }
    public void setIsActive(boolean active) { isActive = active; }
}
