package com.timecapsule.app.domain.model;

public enum MemoryCategory {
    TRAVEL("Travel"),
    FRIENDSHIP("Friendship"),
    NOSTALGIA("Nostalgia"),
    NATURE("Nature"),
    INSPIRATION("Inspiration"),
    COLLEGE_LIFE("College Life"),
    PERSONAL_REFLECTIONS("Personal Reflections"),
    HERITAGE("Heritage"),
    OTHER("Other");

    private final String displayName;

    MemoryCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static String[] displayNames() {
        MemoryCategory[] values = values();
        String[] names = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            names[i] = values[i].displayName;
        }
        return names;
    }
}
