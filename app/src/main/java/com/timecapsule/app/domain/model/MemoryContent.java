package com.timecapsule.app.domain.model;

import com.google.gson.annotations.SerializedName;
import java.util.ArrayList;
import java.util.List;

public class MemoryContent {
    @SerializedName("memory_id")
    private String memoryId;
    @SerializedName("message")
    private String message;
    @SerializedName("image_paths")
    private List<String> imagePaths;
    @SerializedName("additional_content")
    private String additionalContent;
    @SerializedName("created_at")
    private String createdAt;

    public MemoryContent() {
        this.imagePaths = new ArrayList<>();
    }

    public MemoryContent(String memoryId, String message, List<String> imagePaths, String additionalContent) {
        this.memoryId = memoryId;
        this.message = message;
        this.imagePaths = imagePaths != null ? imagePaths : new ArrayList<>();
        this.additionalContent = additionalContent != null ? additionalContent : "";
    }

    public String getMemoryId() { return memoryId; }
    public void setMemoryId(String memoryId) { this.memoryId = memoryId; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public List<String> getImagePaths() { return imagePaths; }
    public void setImagePaths(List<String> imagePaths) { this.imagePaths = imagePaths; }

    public String getAdditionalContent() { return additionalContent; }
    public void setAdditionalContent(String additionalContent) { this.additionalContent = additionalContent; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}
