package com.timecapsule.app.utils;

import android.text.TextUtils;
import android.util.Patterns;

public final class ValidationUtils {
    public static final int MIN_UNLOCK_RADIUS = 25;
    public static final int MAX_UNLOCK_RADIUS = 2000;

    private ValidationUtils() {
    }

    public static boolean isValidEmail(String email) {
        return !TextUtils.isEmpty(email) && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    public static boolean isValidPassword(String password) {
        return !TextUtils.isEmpty(password) && password.length() >= 6;
    }

    public static boolean isValidDisplayName(String name) {
        return !TextUtils.isEmpty(name) && name.trim().length() >= 2 && name.trim().length() <= 40;
    }

    public static String validateMemoryInput(String title, String message, String placeName,
                                             double latitude, double longitude, int unlockRadius) {
        if (TextUtils.isEmpty(title) || title.trim().length() < 3 || title.trim().length() > 120) {
            return "Title must be between 3 and 120 characters.";
        }
        if (TextUtils.isEmpty(message) || message.trim().length() < 5) {
            return "Please write a memory story of at least 5 characters.";
        }
        if (TextUtils.isEmpty(placeName) || placeName.trim().length() < 2) {
            return "Please enter a place name for this memory.";
        }
        if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180
                || (latitude == 0.0 && longitude == 0.0)) {
            return "Please select or capture valid GPS coordinates.";
        }
        if (unlockRadius < MIN_UNLOCK_RADIUS || unlockRadius > MAX_UNLOCK_RADIUS) {
            return "Unlock radius must be between " + MIN_UNLOCK_RADIUS + "m and " + MAX_UNLOCK_RADIUS + "m.";
        }
        return null;
    }
}
