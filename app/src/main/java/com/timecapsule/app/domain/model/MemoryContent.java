package com.timecapsule.app.domain.model;

import com.google.firebase.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class MemoryContent {
    private String message;
    private List<String> imagePaths;
    private String additionalContent;
    private Timestamp createdAt;

    public MemoryContent() {
        this.imagePaths = new ArrayList<>();
    }

    public MemoryContent(String message, List<String> imagePaths, String additionalContent) {
        this.message = message;
        this.imagePaths = imagePaths != null ? imagePaths : new ArrayList<>();
        this.additionalContent = additionalContent != null ? additionalContent : "";
        this.createdAt = Timestamp.now();
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public List<String> getImagePaths() { return imagePaths; }
    public void setImagePaths(List<String> imagePaths) { this.imagePaths = imagePaths; }

    public String getAdditionalContent() { return additionalContent; }
    public void setAdditionalContent(String additionalContent) { this.additionalContent = additionalContent; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
