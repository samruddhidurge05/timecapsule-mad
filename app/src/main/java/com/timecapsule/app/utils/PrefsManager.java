package com.timecapsule.app.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class PrefsManager {
    private static final String PREFS_NAME = "timecapsule_prefs";
    private static final String KEY_ONBOARDING_DONE = "onboarding_done";
    private static final String KEY_ANONYMOUS_DEFAULT = "anonymous_default";

    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isOnboardingDone() {
        return prefs.getBoolean(KEY_ONBOARDING_DONE, false);
    }

    public void setOnboardingDone(boolean done) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply();
    }

    public boolean isAnonymousDefault() {
        return prefs.getBoolean(KEY_ANONYMOUS_DEFAULT, false);
    }

    public void setAnonymousDefault(boolean anonymous) {
        prefs.edit().putBoolean(KEY_ANONYMOUS_DEFAULT, anonymous).apply();
    }
}
