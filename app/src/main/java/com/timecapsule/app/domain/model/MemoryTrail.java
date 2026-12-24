package com.timecapsule.app.domain.model;

import com.google.firebase.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class MemoryTrail {
    private String trailId;
    private String title;
    private String description;
    private String creatorId;
    private String coverImagePath;
    private List<String> memoryIds;
    private Timestamp createdAt;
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

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public boolean getIsActive() { return isActive; }
    public void setIsActive(boolean active) { isActive = active; }
}
